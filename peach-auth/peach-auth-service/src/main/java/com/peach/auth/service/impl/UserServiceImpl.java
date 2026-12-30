package com.peach.auth.service.impl;

import com.peach.auth.dto.ChangePasswordDTO;
import com.peach.auth.common.AuthPermissionConst;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.ObjectUtil;
import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.auth.LoginInfo;
import com.peach.auth.common.RsaPasswordUtil;
import com.peach.auth.dao.UserDao;
import com.peach.auth.dao.UserOrgDao;
import com.peach.auth.dto.LoginDTO;
import com.peach.auth.dto.RegisterDTO;
import com.peach.auth.dto.SwitchContextDTO;
import com.peach.auth.dto.UserDTO;
import com.peach.auth.entity.UserDO;
import com.peach.auth.entity.UserOrgDO;
import com.peach.auth.qo.RoleQO;
import com.peach.auth.qo.UserQO;
import com.peach.auth.service.IRoleService;
import com.peach.auth.service.IUserService;
import com.peach.auth.service.LoginLockService;
import com.peach.auth.service.assembler.LoginPermissionAssembler;
import com.peach.auth.service.support.AdminScope;
import com.peach.auth.service.support.LoginAuditContext;
import com.peach.auth.service.support.LoginInitConfigSupport;
import com.peach.auth.service.support.LoginPermissionCacheRefresher;
import com.peach.auth.service.support.LoginSessionCoordinator;
import com.peach.auth.service.support.RoleDefaultRouteSupport;
import com.peach.auth.service.support.UserSensitiveFieldSupport;
import com.peach.auth.vo.LoginInitVO;
import com.peach.auth.vo.LoginLockStatusVO;
import com.peach.auth.vo.LoginPermissionSnapshotVO;
import com.peach.auth.vo.RoleVO;
import com.peach.auth.vo.UserOrgVO;
import com.peach.auth.vo.UserVO;
import com.peach.captcha.model.CaptchaVO;
import com.peach.captcha.service.CaptchaService;
import com.peach.common.constant.PubCommonConst;
import com.peach.common.constant.SaTokenConstant;
import com.peach.common.exception.BusinessException;
import com.peach.common.response.Response;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.Base64Util;
import com.peach.common.util.StringUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.redission.repeat.annoation.RepeatLimit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.validation.annotation.Validated;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

/**
 * 维护用户基础信息，并在登录或切换上下文时组装用户机构与权限快照。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/8 14:10
 */
@Slf4j
@Service
@Validated
@RequiredArgsConstructor
public class UserServiceImpl implements IUserService {

    private final UserDao userDao;

    private final UserOrgDao userOrgDao;

    private final IRoleService iRoleService;

    private final CaptchaService captchaService;

    private final LoginLockService loginLockService;

    private final LoginInitConfigSupport loginInitConfigSupport;

    private final LoginPermissionAssembler loginPermissionAssembler;

    private final LoginPermissionCacheRefresher loginPermissionCacheRefresher;
    private final LoginSessionCoordinator sessions;


    @Override
    public PageInfo<UserVO> pageList(UserQO userQO) {
        userQO.setOrgId(AdminScope.actor().getOrgId());
        PageInfo<UserVO> pageInfo = PageMethod.startPage(userQO.getPageNum(), userQO.getPageSize())
                .doSelectPageInfo(() -> userDao.selectByQO(userQO));
        Optional.ofNullable(pageInfo).ifPresent(
                page -> page
                        .getList()
                        .forEach(UserSensitiveFieldSupport::decryptAndMaskUserFields)
        );
        return pageInfo;
    }

    @Override
    public Response login(LoginDTO loginDTO) {
        String proof = null;
        if (loginDTO.getConfirmationId() == null) {
            Response captchaResponse = verifyLoginCaptcha(loginDTO.getCaptchaVerification(), loginDTO.getClientUid());
            if (!captchaResponse.isSuccess()) {
                LoginAuditContext.reason("CAPTCHA_FAILED");
                return captchaResponse;
            }
        } else {
            proof = sessions.consumeConfirmation(loginDTO);
            if (proof == null) {
                return LoginSessionCoordinator.expiredConfirmation();
            }
        }

        String username = loginDTO.getUsername().trim();
        LoginLockStatusVO lockStatus = loginLockService.checkLock(username);
        if (lockStatus.isLocked()) {
            LoginAuditContext.reason("ACCOUNT_LOCKED");
            return Response.fail(formatLockMessage(lockStatus));
        }

        String password = loginDTO.getPassword();
        String decryptPassword;
        try {
            decryptPassword = RsaPasswordUtil.decrypt(password);
        } catch (Exception e) {
            log.warn("Password decryption failed, errorType={}", e.getClass().getSimpleName());
            LoginAuditContext.reason("CREDENTIAL_DECRYPT_FAILED");
            return Response.fail("Password decryption failed");
        }
        if (StringUtil.isBlank(decryptPassword)) {
            LoginAuditContext.reason("CREDENTIAL_DECRYPT_FAILED");
            return Response.fail("Password decryption failed");
        }

        String base64Password = Base64Util.encodeToString(decryptPassword.getBytes(StandardCharsets.UTF_8));
        UserVO userVO = userDao.login(username, base64Password);
        // 数据库排序规则可能忽略大小写，存储的 Base64 凭证须精确匹配。
        if (userVO == null || !base64Password.equals(userVO.getPassword())) {
            LoginAuditContext.reason("BAD_CREDENTIALS");
            log.warn("Login credentials rejected");
            LoginLockStatusVO failureStatus = loginLockService.recordFailure(username);
            if (failureStatus.isLocked()) {
                LoginAuditContext.reason("ACCOUNT_LOCKED");
                return Response.fail(formatLockMessage(failureStatus));
            }
            return Response.fail("Username or password is incorrect");
        }
        loginLockService.clearOnSuccess(username);
        UserSensitiveFieldSupport.decryptUserFields(userVO);

        String userId = userVO.getUserId();
        List<UserOrgVO> userOrgList = userOrgDao.selectByUserId(userId);
        if (CollectionUtils.isEmpty(userOrgList)) {
            LoginAuditContext.reason("NO_MEMBERSHIP");
            return Response.fail("The current user is not bound to an organization");
        }

        UserOrgVO currentUserOrg = resolveUserOrg(loginDTO, userVO, userOrgList);
        if (currentUserOrg == null) {
            LoginAuditContext.reason("CONTEXT_UNAVAILABLE");
            return Response.fail("No matching organization was found");
        }

        RoleQO roleQO = new RoleQO();
        roleQO.setUserCode(userVO.getUserCode());
        roleQO.setOrgId(currentUserOrg.getOrgId());
        List<RoleVO> roleList = iRoleService.selectByUserCode(roleQO);
        LoginPermissionSnapshotVO snapshot = loginPermissionAssembler.assemble(
                currentUserOrg, roleList);
        LoginInfo info = buildLoginInfo(userVO, currentUserOrg, null, userOrgList, snapshot);
        return sessions.replace(loginDTO, proof, info,
                () -> refreshLoginPermissionCache(userVO, currentUserOrg, snapshot));
    }

    @Override
    public Response switchContext(SwitchContextDTO switchContextDTO) {
        String userId = StpUtil.getLoginIdAsString();
        return sessions.switchContext(userId, () -> switchCurrentOrganization(userId, switchContextDTO));
    }

    private Response switchCurrentOrganization(String userId, SwitchContextDTO switchContextDTO) {
        UserVO userVO = userDao.selectById(userId);
        if (ObjectUtil.isNull(userVO)) {
            return Response.fail("The current user does not exist");
        }
        UserSensitiveFieldSupport.decryptUserFields(userVO);
        List<UserOrgVO> userOrgList = userOrgDao.selectByUserId(userId);
        if (CollectionUtils.isEmpty(userOrgList)) {
            return Response.fail("The current user is not bound to any organization");
        }
        UserOrgVO currentUserOrg = null;
        for (UserOrgVO userOrgVO : userOrgList) {
            if (userOrgVO != null && switchContextDTO.getOrgId().equals(userOrgVO.getOrgId())) {
                currentUserOrg = userOrgVO;
                break;
            }
        }
        if (currentUserOrg == null) {
            return Response.fail("The current user is not bound to the target organization");
        }

        RoleQO roleQO = new RoleQO();
        roleQO.setUserCode(userVO.getUserCode());
        roleQO.setOrgId(currentUserOrg.getOrgId());
        List<RoleVO> roleList = iRoleService.selectByUserCode(roleQO);
        LoginPermissionSnapshotVO snapshot = loginPermissionAssembler.assemble(
                currentUserOrg, roleList);
        refreshLoginPermissionCache(userVO, currentUserOrg, snapshot);
        refreshTokenSessionContext(currentUserOrg);

        log.info("User context switched, userId={}, orgId={}", userId, currentUserOrg.getOrgId());

        LoginInfo loginInfo = buildLoginInfo(userVO, currentUserOrg,
                StpUtil.getTokenValue(), userOrgDao.selectByUserId(userId), snapshot);
        return Response.success(loginInfo);
    }

    @Override
    public LoginInitVO initLogin() {
        return loginInitConfigSupport.buildLoginInit(RsaPasswordUtil.getPublicKeyBase64());
    }

    /**
     * 按登录配置验证验证码回执，开启校验时拒绝缺失或无效的回执。
     *
     * @param captchaVerification 前端取得的验证码回执
     * @param clientUid 验证回执关联的客户端标识
     * @return 可继续登录时返回成功，否则返回验证失败原因
     */
    private Response verifyLoginCaptcha(String captchaVerification, String clientUid) {
        String type = loginInitConfigSupport.requiredCaptchaType();
        if (type == null) {
            return Response.success();
        }
        if (StringUtil.isBlank(captchaVerification)) {
            return Response.fail("Complete the captcha verification first");
        }
        CaptchaVO captchaVO = new CaptchaVO();
        captchaVO.setCaptchaType(type);
        captchaVO.setCaptchaVerification(StringUtil.trim(captchaVerification));
        if (StringUtil.isNotBlank(clientUid)) {
            captchaVO.setClientUid(StringUtil.trim(clientUid));
        }
        Response response = captchaService.verification(captchaVO);
        if (response == null || !response.isSuccess()) {
            return Response.fail("Captcha verification failed or expired, verify again");
        }
        return response;
    }

    /**
     * 根据锁定状态生成提示，临时锁定的等待时间向上取整至分钟。
     *
     * @param lockStatus 已锁定账户的状态
     * @return 登录失败时返回给用户的锁定提示
     */
    private String formatLockMessage(LoginLockStatusVO lockStatus) {
        if (lockStatus.isPermanent()) {
            return "The account is permanently locked after too many failed passwords, contact an administrator";
        }
        long minutes = Math.max(1L, (lockStatus.getRemainingLockSeconds() + 59) / 60);
        return "The account is locked, try again in " + minutes + " minute(s)";
    }

    private void refreshLoginPermissionCache(UserVO userVO, UserOrgVO currentUserOrg,
                                             LoginPermissionSnapshotVO snapshot) {
        loginPermissionCacheRefresher.writeCache(userVO, currentUserOrg, snapshot);
    }

    /**
     * 将当前机构写入当前 Token 专属 Session。
     *
     * <p>Token Session 按登录凭证隔离，避免同一用户在不同设备切换机构时相互覆盖。</p>
     *
     * @param currentUserOrg 当前机构
     */
    private void refreshTokenSessionContext(UserOrgVO currentUserOrg) {
        var tokenSession = StpUtil.getTokenSession();
        tokenSession.set(SaTokenConstant.TOKEN_SESSION_ORG_ID, currentUserOrg.getOrgId());
        tokenSession.set(SaTokenConstant.TOKEN_SESSION_CONTEXT_VERSION, System.currentTimeMillis());
    }

    /**
     * 用同一机构、令牌和权限快照组装登录及切换上下文的响应。
     *
     * @param userVO 已通过校验的用户
     * @param currentUserOrg 当前令牌选择的机构
     * @param token 当前会话令牌
     * @param userOrgList 用户可选择的机构绑定
     * @param snapshot 当前机构的权限快照
     * @return 当前会话的登录信息
     */
    private LoginInfo buildLoginInfo(UserVO userVO,
                                     UserOrgVO currentUserOrg,
                                     String token,
                                     List<UserOrgVO> userOrgList,
                                     LoginPermissionSnapshotVO snapshot) {
        LoginInfo loginInfo = new LoginInfo();
        loginInfo.setUserId(userVO.getUserId());
        loginInfo.setUserName(userVO.getUserName());
        loginInfo.setOrgId(currentUserOrg.getOrgId());
        loginInfo.setOrgCode(currentUserOrg.getOrgCode());
        loginInfo.setOrgName(currentUserOrg.getOrgName());
        loginInfo.setIsDefaultPwd(resolveIsDefaultPwd(userVO.getIsModify()));
        loginInfo.setUserOrgList(userOrgList);
        loginInfo.setRoleList(snapshot.getRoleList());
        loginInfo.setMenuList(snapshot.getMenuList());
        loginInfo.setRouterList(snapshot.getRouterList());
        loginInfo.setResourceList(snapshot.getResourceList());
        loginInfo.setPermissionList(snapshot.getPermissionList());
        loginInfo.setPermissionSnapshot(snapshot);
        loginInfo.setToken(token);
        loginInfo.setDefaultRoute(RoleDefaultRouteSupport.resolve(snapshot));
        return loginInfo;
    }

    /**
     * 将数据库密码修改状态转换为登录响应中的默认密码标志。
     *
     * @param isModify 数据库存储的密码修改标志
     * @return 未修改时返回 1，已修改时返回 0，未知状态返回 null
     */
    private Integer resolveIsDefaultPwd(Integer isModify) {
        if (isModify == null) {
            return null;
        }
        return isModify == 0 ? 1 : 0;
    }

    /**
     * 依次使用请求选择、用户默认机构、默认绑定和首个可用绑定确定登录上下文。
     *
     * @param loginDTO 客户端请求选择的机构
     * @param userVO 包含默认机构的用户
     * @param userOrgList 非空的可用机构绑定
     * @return 用于建立会话的机构绑定
     */
    private UserOrgVO resolveUserOrg(LoginDTO loginDTO, UserVO userVO, List<UserOrgVO> userOrgList) {
        UserOrgVO matched = matchUserOrgByLoginSelection(loginDTO, userOrgList);
        if (matched != null) {
            return matched;
        }
        matched = matchUserOrgByDefaultOrgId(userVO, userOrgList);
        if (matched != null) {
            return matched;
        }
        matched = matchDefaultUserOrg(userOrgList);
        if (matched != null) {
            return matched;
        }
        return userOrgList.get(0);
    }

    /**
     * 在可用绑定中查找符合请求指定机构的绑定。
     *
     * @param loginDTO 登录请求，缺省的机构字段不参与匹配
     * @param userOrgList 数据库返回的可用机构绑定
     * @return 匹配的机构绑定，未指定范围或无匹配时返回 null
     */
    private UserOrgVO matchUserOrgByLoginSelection(LoginDTO loginDTO, List<UserOrgVO> userOrgList) {
        if (StringUtil.isBlank(loginDTO.getOrgId())) {
            return null;
        }
        for (UserOrgVO userOrgVO : userOrgList) {
            if (loginDTO.getOrgId().equals(userOrgVO.getOrgId())) {
                return userOrgVO;
            }
        }
        return null;
    }

    /**
     * 仅在当前可用绑定中查找用户配置的默认机构。
     *
     * @param userVO 包含默认机构标识的用户
     * @param userOrgList 数据库返回的可用机构绑定
     * @return 匹配的机构绑定，无匹配时返回 null
     */
    private UserOrgVO matchUserOrgByDefaultOrgId(UserVO userVO, List<UserOrgVO> userOrgList) {
        if (StringUtil.isBlank(userVO.getDefaultOrgId())) {
            return null;
        }
        for (UserOrgVO userOrgVO : userOrgList) {
            if (userVO.getDefaultOrgId().equals(userOrgVO.getOrgId())) {
                return userOrgVO;
            }
        }
        return null;
    }

    /**
     * 查找用户机构关系中仍可用且标为默认的绑定。
     *
     * @param userOrgList 数据库返回的可用机构绑定
     * @return 首个默认绑定，无默认绑定时返回 null
     */
    private UserOrgVO matchDefaultUserOrg(List<UserOrgVO> userOrgList) {
        for (UserOrgVO userOrgVO : userOrgList) {
            if (userOrgVO.getIsDefault() != null && userOrgVO.getIsDefault() == 1) {
                return userOrgVO;
            }
        }
        return null;
    }

    @Override
    public Response register(RegisterDTO registerDTO) {
        return Response.fail("Self-registration is not available");
    }

    @Override
    public UserVO selectUserById(String id) {
        UserVO userVO = scopedUser(id);
        UserSensitiveFieldSupport.decryptUserFields(userVO);
        return userVO;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    @RepeatLimit(name = "user-create", keys = "#p0?.userCode?.trim()",
            scoped = true, durationTime = RepeatLimit.INTERACTIVE_SECONDS)
    public void add(UserDTO userDTO) {
        UserDO userDO = new UserDO();
        BeanUtils.copyProperties(userDTO, userDO);
        userDO.setUserId(UniqueIdFacade.generateUuid());
        userDO.setUserCode(userDTO.getUserCode().trim());
        userDO.setDefaultOrgId(AdminScope.actor().getOrgId());
        userDO.setPassword(Base64Util.encodeToString(userDTO.getPassword().getBytes(StandardCharsets.UTF_8)));
        userDO.setStatus(StringUtil.nvl(userDO.getStatus(), AuthPermissionConst.ENABLED));
        UserSensitiveFieldSupport.encryptUserFields(userDO);
        userDO.fillCreateTime(AdminScope.actor().getUserId());
        userDO.setIsDelete(PubCommonConst.LOGIC_FLASE);
        try {
            userDao.insert(userDO);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("User account already exists");
        }
        UserOrgDO membership = new UserOrgDO();
        membership.setId(UniqueIdFacade.generateUuid());
        membership.setUserId(userDO.getUserId());
        membership.setOrgId(userDO.getDefaultOrgId());
        membership.setIsDefault(1);
        membership.setStatus(AuthPermissionConst.ENABLED);
        membership.setIsDelete(0);
        membership.fillCreateTime(AdminScope.actor().getUserId());
        userOrgDao.insert(membership);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void delById(String id) {
        scopedUser(id);
        ThrowUtil.throwIf(id.equals(AdminScope.actor().getUserId()),
                () -> new BusinessException("Cannot delete the current account"));
        loginPermissionCacheRefresher.clearAfterCommit(id, () -> StpUtil.logout(id));
        userDao.delById(id);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(UserDTO userDTO) {
        UserVO existing = scopedUser(userDTO.getUserId());
        ThrowUtil.throwIf(userDTO.getUserId().equals(AdminScope.actor().getUserId())
                        && userDTO.getStatus() != null
                        && !AuthPermissionConst.isEnabled(userDTO.getStatus()),
                () -> new BusinessException("Cannot disable the current account"));
        ThrowUtil.throwIf(userDTO.getUserCode() != null && !userDTO.getUserCode().equals(existing.getUserCode()),
                () -> new BusinessException("User account cannot be changed after creation"));
        UserDO userDO = new UserDO();
        BeanUtils.copyProperties(userDTO, userDO);
        userDO.setUserCode(existing.getUserCode());
        userDO.setDefaultOrgId(existing.getDefaultOrgId());
        userDO.setIsDelete(existing.getIsDelete());
        if (userDTO.getPassword() != null) {
            userDO.setPassword(Base64Util.encodeToString(userDTO.getPassword().getBytes(StandardCharsets.UTF_8)));
        }
        UserSensitiveFieldSupport.encryptUserFields(userDO);
        userDO.fillModifyTime(AdminScope.actor().getUserId());
        if (userDTO.getPassword() != null || (userDTO.getStatus() != null
                && !AuthPermissionConst.isEnabled(userDTO.getStatus()))) {
            loginPermissionCacheRefresher.clearAfterCommit(existing.getUserId(), () -> StpUtil.logout(existing.getUserId()));
        } else if (userDTO.getUserName() != null) {
            loginPermissionCacheRefresher.renameAfterCommit(existing.getUserId(), userDTO.getUserName());
        }
        userDao.updateById(userDO);
    }

    /**
     * 验证目标用户属于当前机构，不以创建人或请求中的默认机构判断范围。
     *
     * @param id 目标用户 ID
     * @return 当前机构内的用户
     */
    private UserVO scopedUser(String id) {
        UserVO row = userDao.selectById(id);
        ThrowUtil.throwIf(row == null || userOrgDao.selectByUserId(id).stream()
                        .noneMatch(item -> AdminScope.actor().getOrgId().equals(item.getOrgId())),
                () -> new BusinessException("User does not exist or is not accessible"));
        return row;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Response changePassword(ChangePasswordDTO request) {
        var actor = AdminScope.actor();
        String current;
        String next;
        try {
            current = RsaPasswordUtil.decrypt(request.getCurrentPassword());
            next = RsaPasswordUtil.decrypt(request.getNewPassword());
        } catch (Exception ex) {
            return Response.fail("Password decryption failed");
        }
        if (StringUtil.isBlank(current) || StringUtil.isBlank(next) || next.length() < 6 || next.length() > 64) {
            return Response.fail("New password must contain 6 to 64 characters");
        }
        if (current.equals(next)) {
            return Response.fail("New password must differ from the current password");
        }
        String userId = actor.getUserId();
        int changed = userDao.changeOwnPassword(userId, actor.getOrgId(),
                Base64Util.encodeToString(current.getBytes(StandardCharsets.UTF_8)),
                Base64Util.encodeToString(next.getBytes(StandardCharsets.UTF_8)));
        if (changed != 1) {
            return Response.fail("Current password is incorrect");
        }
        loginPermissionCacheRefresher.clearAfterCommit(userId, () -> StpUtil.logout(userId));
        return Response.success();
    }
}
