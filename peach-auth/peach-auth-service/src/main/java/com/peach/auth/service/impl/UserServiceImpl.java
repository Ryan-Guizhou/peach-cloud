package com.peach.auth.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import com.github.pagehelper.PageInfo;
import com.peach.auth.LoginInfo;
import com.peach.auth.service.support.LoginAuditContext;
import com.peach.auth.service.support.AdminScope;
import com.peach.auth.service.support.LoginTicketService;
import com.peach.auth.common.RsaPasswordUtil;
import com.peach.auth.common.PasswordCredentialSupport;
import com.peach.auth.dao.UserDao;
import com.peach.auth.dao.UserOrgDao;
import com.peach.auth.dto.LoginDTO;
import com.peach.auth.dto.ChangePasswordDTO;
import com.peach.auth.dto.SelectContextDTO;
import com.peach.auth.dto.RegisterDTO;
import com.peach.auth.dto.SwitchContextDTO;
import com.peach.auth.dto.UserDTO;
import com.peach.auth.qo.RoleQO;
import com.peach.auth.qo.UserQO;
import com.peach.auth.service.IRoleService;
import com.peach.auth.service.IUserService;
import com.peach.auth.service.LoginLockService;
import com.peach.auth.service.assembler.LoginPermissionAssembler;
import com.peach.auth.service.support.LoginPermissionCacheRefresher;
import com.peach.auth.service.support.LoginInitConfigSupport;
import com.peach.auth.service.support.TenantLoginAvailability;
import com.peach.auth.service.support.RoleDefaultRouteSupport;
import com.peach.auth.vo.LoginInitVO;
import com.peach.auth.vo.LoginContextSelectionVO;
import com.peach.auth.vo.OwnerInvitationAcceptedVO;
import com.peach.auth.vo.LoginLockStatusVO;
import com.peach.auth.vo.LoginPermissionSnapshotVO;
import com.peach.auth.vo.RoleVO;
import com.peach.auth.vo.UserOrgVO;
import com.peach.auth.vo.UserVO;
import com.peach.auth.vo.UserCredentialVO;
import com.peach.captcha.model.CaptchaVO;
import com.peach.captcha.service.CaptchaService;
import com.peach.common.constant.SaTokenConstant;
import com.peach.common.response.Response;
import com.peach.common.util.DateUtil;
import com.peach.common.exception.BusinessException;
import com.peach.common.util.ThrowUtil;
import com.peach.common.util.StringUtil;
import com.peach.redission.distrbutedlock.support.DistributedLockTemplate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import com.peach.auth.service.support.AuthorizationChangeService;
import com.peach.satoken.context.SecurityContextHolder;

import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;

/**
 * 维护用户基础信息，并在登录或切换上下文时组装用户机构与权限快照。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/8 14:10
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements IUserService {

    /** 同一账号的登录签发、上下文切换和凭证变更必须串行，沿用已有锁命名空间。 */
    private static final String ACCOUNT_SESSION_LOCK = "AUTH_CONTEXT_SWITCH";

    private final TenantLoginAvailability tenantLoginAvailability;

    private final UserDao userDao;

    private final UserOrgDao userOrgDao;

    private final IRoleService iRoleService;

    private final CaptchaService captchaService;

    private final LoginLockService loginLockService;

    private final LoginInitConfigSupport loginInitConfigSupport;

    private final LoginPermissionAssembler loginPermissionAssembler;

    private final LoginPermissionCacheRefresher loginPermissionCacheRefresher;

    private final DistributedLockTemplate distributedLockTemplate;

    private final Environment environment;

    private final LoginTicketService loginTicketService;

    private final TenantOwnerInvitationService ownerInvitationService;

    private final PlatformMemberService platformMemberService;

    private final AccountSecurityService accountSecurityService;

    private final PlatformTransactionManager transactionManager;

    private final AuthorizationChangeService authorizationChanges;

    private final MemberService memberService;


    @Override
    public PageInfo<UserVO> pageList(UserQO userQO) {
        ThrowUtil.throwIf(StringUtil.isNotBlank(userQO.getPhone()),
                () -> new BusinessException("Phone search requires verified identity lookup"));
        return memberService.legacyUserPage(userQO);
    }

    @Override
    public Response context() {
        SaSession session = currentSnapshot();
        var actor = SecurityContextHolder.get();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("authDomain", actor.getAuthDomain());
        result.put("domainKey", "PLATFORM".equals(actor.getAuthDomain()) ? "PLATFORM" : "TENANT:" + actor.getTenantId());
        result.put("userId", actor.getUserId());
        result.put("memberId", session.getString(SaTokenConstant.TOKEN_SESSION_MEMBER_ID));
        result.put("tenantId", actor.getTenantId());
        result.put("orgId", actor.getOrgId());
        result.put("contextVersion", session.getString(SaTokenConstant.TOKEN_SESSION_CONTEXT_VERSION));
        result.put("userOrgList", userOrgDao.selectByUserId(actor.getUserId()));
        result.put("platformAvailable", platformMemberService.activePlatformIdentity(actor.getUserId()) != null);
        return Response.success(result);
    }

    @Override
    public Response permissions() {
        SaSession session = currentSnapshot();
        Object navigation = session.get("peach:snapshot:navigation");
        ThrowUtil.throwIf(navigation == null, () -> new BusinessException("Permission snapshot is unavailable; sign in again"));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("navigation", navigation);
        result.put("apiResourceCodes", session.get(SaTokenConstant.TOKEN_SESSION_API_PERMISSIONS));
        result.put("buttonResourceCodes", session.get(SaTokenConstant.TOKEN_SESSION_BUTTON_PERMISSIONS));
        result.put("contextVersion", session.getString(SaTokenConstant.TOKEN_SESSION_CONTEXT_VERSION));
        result.put("validUntil", session.getString(SaTokenConstant.TOKEN_SESSION_AUTH_VALID_UNTIL));
        return Response.success(result);
    }

    /** 仅允许读取与当前已验证身份相同且尚未到期的已就绪会话。 */
    private SaSession currentSnapshot() {
        var actor = SecurityContextHolder.get();
        ThrowUtil.throwIf(actor == null || actor.getUserId() == null
                        || !actor.getUserId().equals(StpUtil.getLoginIdDefaultNull()),
                () -> new BusinessException("Login context is unavailable"));
        SaSession session = StpUtil.getTokenSession();
        ThrowUtil.throwIf(!"READY".equals(session.getString(SaTokenConstant.TOKEN_SESSION_SNAPSHOT_READY))
                        || !Objects.equals(actor.getAuthDomain(), session.getString(SaTokenConstant.TOKEN_SESSION_AUTH_DOMAIN))
                        || !Objects.equals(actor.getTenantId(), session.getString(SaTokenConstant.TOKEN_SESSION_TENANT_ID)),
                () -> new BusinessException("Permission context changed; sign in again"));
        try {
            ThrowUtil.throwIf(Long.parseLong(session.getString(SaTokenConstant.TOKEN_SESSION_AUTH_VALID_UNTIL)) <= System.currentTimeMillis(),
                    () -> new BusinessException("Permission snapshot expired; sign in again"));
        } catch (NumberFormatException exception) {
            throw new BusinessException("Permission snapshot is unavailable; sign in again");
        }
        return session;
    }

    @Override
    @Transactional(propagation = Propagation.NEVER)
    public Response login(LoginDTO loginDTO) {
        Response captchaResponse = verifyLoginCaptcha(loginDTO.getCaptchaVerification(), loginDTO.getClientUid());
        if (!captchaResponse.isSuccess()) {
            LoginAuditContext.reason("CAPTCHA_FAILED");
            return captchaResponse;
        }

        String username = loginDTO.getLoginType() == null || "USER_CODE".equals(loginDTO.getLoginType())
                ? loginDTO.getUsername().trim() : accountSecurityService.resolveLoginCode(loginDTO.getLoginType(), loginDTO.getUsername());
        username = StringUtil.isBlank(username) ? "__unavailable_identity__" : username;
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

        String now = DateUtil.nowTime();
        UserCredentialVO credential = userDao.selectLoginCredential(username, now);
        String stored = credential == null ? null : credential.getPassword();
        boolean legacyAllowed = PasswordCredentialSupport.isLegacyUpgradeAllowed(
                environment.getProperty("peach.auth.legacy-password-upgrade-until"), Instant.now());
        if (!PasswordCredentialSupport.matches(decryptPassword, stored, legacyAllowed)) {
            LoginAuditContext.reason("BAD_CREDENTIALS");
            log.warn("Username or password validation failed");
            LoginLockStatusVO failureStatus = loginLockService.recordFailure(username);
            if (failureStatus.isLocked()) {
                LoginAuditContext.reason("ACCOUNT_LOCKED");
                return Response.fail(formatLockMessage(failureStatus));
            }
            return Response.fail("Username or password is incorrect");
        }
        String userId = credential.getUserId();
        Long authVersion = credential.getAuthVersion();
        if (authVersion == null || authVersion < 0) {
            LoginAuditContext.reason("CREDENTIAL_VERSION_UNAVAILABLE");
            return Response.fail("Authentication service unavailable");
        }

        if (!PasswordCredentialSupport.isHashed(stored)) {
            String upgraded = PasswordCredentialSupport.encode(decryptPassword);
            if (userDao.upgradeCredential(userId, stored, upgraded, now) != 1) {
                LoginAuditContext.reason("CREDENTIAL_CHANGED");
                return Response.fail("Credentials changed, sign in again");
            }
            stored = upgraded;
        }

        UserVO userVO = userDao.selectById(userId);
        if (userVO == null) {
            LoginAuditContext.reason("BAD_CREDENTIALS");
            return Response.fail("Username or password is incorrect");
        }

        loginLockService.clearOnSuccess(username);
        List<UserOrgVO> userOrgList = userOrgDao.selectByUserId(userId);
        List<LoginContextSelectionVO.Choice> invitations = new ArrayList<>(ownerInvitationService.pendingChoices(userId));
        if (memberService != null) {
            invitations.addAll(memberService.pendingChoices(userId));
        }
        var platform = platformMemberService.activePlatformIdentity(userId);
        if (CollectionUtils.isEmpty(userOrgList) && CollectionUtils.isEmpty(invitations) && platform == null) {
            LoginAuditContext.reason("NO_MEMBERSHIP");
            return Response.fail("The current user is not bound to a tenant or organization");
        }

        UserOrgVO currentUserOrg = CollectionUtils.isEmpty(userOrgList)
                ? null : resolveUserOrg(loginDTO, userVO, userOrgList);
        if (!CollectionUtils.isEmpty(userOrgList) && currentUserOrg == null) {
            LoginAuditContext.reason("CONTEXT_UNAVAILABLE");
            return Response.fail("No matching tenant or organization was found");
        }

        // 邀请不能作为已激活业务空间进入；即使只有一条邀请也必须由账号本人明确确认。
        if (platform != null || !CollectionUtils.isEmpty(invitations)
                || (!CollectionUtils.isEmpty(userOrgList) && userOrgList.size() > 1)) {
            List<LoginContextSelectionVO.Choice> choices = new ArrayList<>();
            if (platform != null) {
                choices.add(LoginContextSelectionVO.Choice.platform(platform.getId(), platform.getVersion()));
            }
            if (!CollectionUtils.isEmpty(userOrgList)) {
                choices.addAll(userOrgList.stream()
                        .map(binding -> new LoginContextSelectionVO.Choice(binding.getTenantId(),
                                binding.getTenantName(), binding.getOrgId(), binding.getOrgName()))
                        .distinct().toList());
            }

            if (!CollectionUtils.isEmpty(invitations)) {
                choices.addAll(invitations);
            }

            String ticket = loginTicketService.issue(userId, stored, authVersion, choices);
            LoginAuditContext.identity(userId, null, null);
            LoginAuditContext.reason("CONTEXT_REQUIRED");
            return Response.success(new LoginContextSelectionVO(ticket, LoginTicketService.TTL_SECONDS, choices));
        }

        LoginInfo info = establishAuthenticatedSession(userVO, currentUserOrg, userOrgList, stored, authVersion, null);
        if (info == null) {
            LoginAuditContext.reason("TENANT_UNAVAILABLE");
            return Response.fail("The current tenant is disabled or the binding changed, sign in again");
        }

        log.info("User login succeeded, userId={}, tenantId={}, orgId={}", userId,
                currentUserOrg.getTenantId(), currentUserOrg.getOrgId());
        return Response.success(info);
    }

    @Override
    @Transactional(propagation = Propagation.NEVER)
    public Response selectContext(SelectContextDTO input) {
        var binding = loginTicketService.consume(input.getTicket());
        if (binding == null || binding.authVersion() == null || binding.authVersion() < 0
                || binding.choices() == null || StringUtil.isBlank(binding.credentialDigest())
                || StringUtil.isBlank(binding.userId())) {
            LoginAuditContext.reason("INVALID_LOGIN_TICKET");
            return Response.fail("Login ticket is invalid or expired, sign in again");
        }

        boolean acceptInvitation = Boolean.TRUE.equals(input.getAcceptInvitation());
        boolean platformTarget = "PLATFORM".equals(input.getAuthDomain());
        if (!validTarget(input.getAuthDomain(), input.getTenantId(), input.getOrgId())
                || (platformTarget && acceptInvitation)) {
            return Response.fail("Invalid authorization domain or target context");
        }

        LoginContextSelectionVO.Choice chosen = binding.choices().stream()
                .filter(Objects::nonNull)
                .filter(choice -> platformTarget == choice.isPlatform())
                .filter(choice -> Objects.equals(input.getTenantId(), choice.tenantId())
                        && Objects.equals(input.getOrgId(), choice.orgId())
                        && acceptInvitation == choice.isInvitation())
                .findFirst().orElse(null);
        if (chosen == null) {
            LoginAuditContext.reason("INVALID_LOGIN_TICKET");
            return Response.fail("Login ticket does not permit this action, sign in again");
        }

        UserVO user = userDao.selectById(binding.userId());
        UserCredentialVO credential = user == null ? null
                : userDao.selectLoginCredential(user.getUserCode(), DateUtil.nowTime());
        if (credential == null || credential.getPassword() == null
                || !binding.userId().equals(credential.getUserId())
                || !Objects.equals(binding.authVersion(), credential.getAuthVersion())
                || !binding.credentialDigest().equals(LoginTicketService.digest(credential.getPassword()))
                || loginLockService.checkLock(user.getUserCode()).isLocked()) {
            LoginAuditContext.reason("CREDENTIAL_CHANGED");
            return Response.fail("Credentials changed, sign in again");
        }

        if (chosen.isPlatform()) {
            List<UserOrgVO> tenantBindings = userOrgDao.selectByUserId(user.getUserId());
            LoginInfo info = establishAuthenticatedSession(user, null, tenantBindings, credential.getPassword(),
                    credential.getAuthVersion(), chosen);
            if (info == null) {
                return Response.fail("Platform membership changed, sign in again");
            }
            LoginAuditContext.account(user.getUserCode());
            return Response.success(info);
        }

        if (chosen.isInvitation()) {
            return distributedLockTemplate.call(ACCOUNT_SESSION_LOCK, user.getUserId(), () -> {
                if (loginLockService.checkLock(user.getUserCode()).isLocked()) {
                    LoginAuditContext.reason("ACCOUNT_LOCKED");
                    return Response.fail("Account is locked, sign in again");
                }

                if (memberService != null && memberService.isMemberInvitation(user.getUserId(), chosen)) {
                    memberService.accept(user.getUserId(), user.getUserCode(), binding.credentialDigest(), binding.authVersion(), chosen);
                } else {
                    ownerInvitationService.accept(user.getUserId(), user.getUserCode(),
                            binding.credentialDigest(), binding.authVersion(), chosen);
                }
                LoginAuditContext.account(user.getUserCode());
                LoginAuditContext.identity(user.getUserId(), chosen.tenantId(), chosen.orgId());
                LoginAuditContext.invitationAccepted();
                return Response.success(new OwnerInvitationAcceptedVO(chosen.tenantId(), chosen.tenantName()));
            });
        }

        List<UserOrgVO> bindings = userOrgDao.selectByUserId(user.getUserId());
        if (CollectionUtils.isEmpty(bindings)) {
            LoginAuditContext.reason("NO_MEMBERSHIP");
            return Response.fail("Login context is unavailable, sign in again");
        }
        UserOrgVO selected = bindings.stream()
                .filter(item -> input.getTenantId().equals(item.getTenantId())
                        && Objects.equals(input.getOrgId(), item.getOrgId()))
                .findFirst().orElse(null);
        if (selected == null) {
            LoginAuditContext.reason("CONTEXT_UNAVAILABLE");
            return Response.fail("Login context is unavailable, sign in again");
        }

        LoginInfo info = establishAuthenticatedSession(user, selected, bindings, credential.getPassword(), credential.getAuthVersion(), null);
        if (info == null) {
            LoginAuditContext.reason("TENANT_UNAVAILABLE");
            return Response.fail("Login context is unavailable, sign in again");
        }
        LoginAuditContext.account(user.getUserCode());
        return Response.success(info);
    }

    @Override
    public Response switchContext(SwitchContextDTO switchContextDTO) {
        String userId = StpUtil.getLoginIdAsString();
        String previousToken = StpUtil.getTokenValue();
        if (StringUtil.isBlank(previousToken) || switchContextDTO == null
                || !validTarget(switchContextDTO.getAuthDomain(), switchContextDTO.getTenantId(), switchContextDTO.getOrgId())) {
            return Response.fail("A valid session and target context are required");
        }

        return distributedLockTemplate.call(ACCOUNT_SESSION_LOCK, userId, () -> {
            // 等待锁期间旧令牌可能已被另一个切换请求撤销。
            if (!userId.equals(StpUtil.getLoginIdDefaultNull())
                    || !previousToken.equals(StpUtil.getTokenValue())) {
                return Response.fail("The session has changed, sign in again");
            }

            UserVO userVO = userDao.selectById(userId);
            UserCredentialVO credential = userVO == null ? null
                    : userDao.selectLoginCredential(userVO.getUserCode(), DateUtil.nowTime());
            if (credential == null || !userId.equals(credential.getUserId())
                    || credential.getAuthVersion() == null
                    || !isCurrentSessionVersion(userId, credential.getAuthVersion())) {
                return Response.fail("The session has changed, sign in again");
            }

            var actor = SecurityContextHolder.get();
            if (actor != null && "PLATFORM".equals(actor.getAuthDomain())) {
                platformMemberService.requireSuperAdmin();
            }

            List<UserOrgVO> userOrgList = userOrgDao.selectByUserId(userId);
            if ("PLATFORM".equals(switchContextDTO.getAuthDomain())) {
                var platform = platformMemberService.activePlatformIdentity(userId);
                if (platform == null) {
                    return Response.fail("Platform membership is unavailable");
                }

                LoginInfo info = platformMemberService.establishSession(userVO, userOrgList,
                        platform.getId(), platform.getVersion(), credential.getAuthVersion(), previousToken);
                return info == null ? Response.fail("Platform membership changed, sign in again") : Response.success(info);
            }

            if (CollectionUtils.isEmpty(userOrgList)) {
                return Response.fail("The current user is not bound to the target tenant");
            }

            UserOrgVO currentUserOrg = userOrgList.stream()
                    .filter(binding -> binding != null
                            && switchContextDTO.getTenantId().equals(binding.getTenantId())
                            && Objects.equals(switchContextDTO.getOrgId(), binding.getOrgId()))
                    .findFirst().orElse(null);
            if (currentUserOrg == null) {
                return Response.fail("The current user is not bound to the target organization");
            }

            LoginInfo info = establishSession(userVO, currentUserOrg, userOrgList, previousToken, credential.getAuthVersion());
            if (info == null) {
                return Response.fail("The current tenant is disabled or the binding changed, sign in again");
            }

            log.info("User context switched, userId={}, tenantId={}, orgId={}",
                    userId, currentUserOrg.getTenantId(), currentUserOrg.getOrgId());
            return Response.success(info);
        });
    }

    @Override
    @Transactional(propagation = Propagation.NEVER)
    public Response changePassword(ChangePasswordDTO input) {
        String userId = SecurityContextHolder.currentUserId();
        if (input == null || StringUtil.isBlank(userId) || !userId.equals(StpUtil.getLoginIdDefaultNull())) {
            return Response.fail("Login required");
        }

        Response captchaResponse = verifyLoginCaptcha(input.getCaptchaVerification(), input.getClientUid());
        if (!captchaResponse.isSuccess()) {
            return captchaResponse;
        }

        String currentPassword;
        String newPassword;
        try {
            currentPassword = RsaPasswordUtil.decrypt(input.getOldPassword());
            newPassword = RsaPasswordUtil.decrypt(input.getNewPassword());
        } catch (Exception exception) {
            return Response.fail("Password decryption failed");
        }

        if (StringUtil.isBlank(newPassword) || newPassword.codePointCount(0, newPassword.length()) < 12
                || newPassword.getBytes(StandardCharsets.UTF_8).length > 62) {
            return Response.fail("New password must contain at least 12 characters and at most 62 UTF-8 bytes");
        }
        if (newPassword.equals(currentPassword)) {
            return Response.fail("New password must be different");
        }

        return distributedLockTemplate.call(ACCOUNT_SESSION_LOCK, userId, () -> {
            if (!userId.equals(StpUtil.getLoginIdDefaultNull())) {
                return Response.fail("Login required");
            }

            UserVO user = userDao.selectById(userId);
            if (user == null || StringUtil.isBlank(user.getUserCode())) {
                return Response.fail("Account is unavailable");
            }

            String username = user.getUserCode();
            LoginLockStatusVO lockStatus = loginLockService.checkLock(username);
            if (lockStatus.isLocked()) {
                return Response.fail(formatLockMessage(lockStatus));
            }

            UserCredentialVO credential = userDao.selectLoginCredential(username, DateUtil.nowTime());
            if (credential == null || !userId.equals(credential.getUserId()) || credential.getAuthVersion() == null
                    || credential.getAuthVersion() < 0 || credential.getAuthVersion() == Long.MAX_VALUE
                    || !isCurrentSessionVersion(userId, credential.getAuthVersion())) {
                return Response.fail("The session has changed, sign in again");
            }

            boolean legacyAllowed = PasswordCredentialSupport.isLegacyUpgradeAllowed(
                    environment.getProperty("peach.auth.legacy-password-upgrade-until"), Instant.now());
            if (!PasswordCredentialSupport.matches(currentPassword, credential.getPassword(), legacyAllowed)) {
                loginLockService.recordFailure(username);
                return Response.fail("Current password is incorrect");
            }

            String replacement = PasswordCredentialSupport.encode(newPassword);
            long version = credential.getAuthVersion();
            // 阻断和撤销在数据库写入之前执行。任一步失败都保留安全阻断，不允许旧会话继续。
            if (!loginPermissionCacheRefresher.blockUserVersion(userId, version)) {
                return Response.fail("Authorization service unavailable");
            }

            StpUtil.logout(userId);
            // 当前入口禁止外层事务；MyBatis单语句提交后才发布递增版本。
            if (userDao.changeCredential(userId, credential.getPassword(), version, replacement, DateUtil.nowTime()) != 1) {
                log.warn("Password change conflict; account remains blocked, userId={}", userId);
                return Response.fail("Credentials changed, sign in again");
            }

            // 数据库已提交。发布失败时仍保持旧版本阻断，下一次已验证的新密码登录可发布更高版本。
            try {
                if (!loginPermissionCacheRefresher.publishUserVersion(userId, version + 1)) {
                    log.warn("Committed credential version awaits recovery, userId={}", userId);
                }
                loginLockService.clearOnSuccess(username);
            } catch (RuntimeException exception) {
                log.warn("Committed credential version awaits recovery, userId={}, errorType={}",
                        userId, exception.getClass().getSimpleName());
            }

            log.info("Password changed, userId={}", userId);
            return Response.success();
        });
    }

    /**
     * 在共享账号锁内复核密码和持久版本；旧认证请求不得在密码变更后创建新会话。
     * @param user 已完成初次认证的用户
     * @param selected 所选租户机构
     * @param bindings 已查询的可用绑定
     * @param password 初次认证时验证的存储凭证
     * @param authVersion 初次认证时的持久版本
     * @param platformChoice 服务端票据绑定的平台成员；租户登录为空
     * @return 正式会话或空
     */
    private LoginInfo establishAuthenticatedSession(UserVO user, UserOrgVO selected, List<UserOrgVO> bindings,
                                                     String password, long authVersion,
                                                     LoginContextSelectionVO.Choice platformChoice) {
        String userId = user.getUserId();
        return distributedLockTemplate.call(ACCOUNT_SESSION_LOCK, userId, () -> {
            UserCredentialVO latest = userDao.selectLoginCredential(user.getUserCode(), DateUtil.nowTime());
            if (latest == null || !userId.equals(latest.getUserId())
                    || !Objects.equals(latest.getAuthVersion(), authVersion)
                    || !Objects.equals(latest.getPassword(), password)
                    || loginLockService.checkLock(user.getUserCode()).isLocked()) {
                return null;
            }

            long sessionVersion = authVersion;
            if (loginPermissionCacheRefresher.prepareUserVersionRecovery(userId, authVersion)) {
                if (authVersion == Long.MAX_VALUE) {
                    return null;
                }

                // 缓存缺失或上次写入未完成时，旧版本可能仍存在于其他设备。
                // 阻断之后先撤销所有会话，再提交新的持久版本。
                StpUtil.logout(userId);
                if (userDao.advanceAuthVersion(userId, password, authVersion, DateUtil.nowTime()) != 1) {
                    return null;
                }

                sessionVersion = authVersion + 1;
            }

            if (!loginPermissionCacheRefresher.publishUserVersion(userId, sessionVersion)) {
                return null;
            }

            if (platformChoice != null) {
                return platformMemberService.establishSession(user, bindings, platformChoice.memberId(),
                        platformChoice.memberVersion(), sessionVersion, null);
            }

            return establishSession(user, selected, bindings, null, sessionVersion);
        });
    }

    /**
     * 同时校验令牌内的账号版本和Redis已提交版本，禁止旧令牌切换或修改凭证。
     * @param userId 当前认证用户
     * @param authVersion 数据库当前账号授权版本
     * @return 当前会话仍有效时返回true
     */
    private boolean isCurrentSessionVersion(String userId, long authVersion) {
        var session = StpUtil.getTokenSession();
        return session != null
                && Long.toString(authVersion).equals(session.getString(SaTokenConstant.TOKEN_SESSION_USER_AUTH_VERSION))
                && loginPermissionCacheRefresher.isUserVersionCurrent(userId, authVersion);
    }

    /**
     * 先生成可信权限快照，再签发独立会话；上下文发布后复核绑定。
     * 切换成功只撤销被替换令牌，失败时撤销新令牌而不退出其他设备。
     * @param userVO 已认证用户
     * @param currentUserOrg 已匹配的租户机构
     * @param userOrgList 当前有效绑定
     * @param previousToken 切换时的旧令牌，初次登录为空
     * @param authVersion 已复核的持久账号版本
     * @return 已完成权限初始化的新会话；目标绑定失效时返回 null
     */
    private LoginInfo establishSession(UserVO userVO, UserOrgVO currentUserOrg,
                                       List<UserOrgVO> userOrgList, String previousToken, long authVersion) {
        return new TransactionTemplate(transactionManager).execute(status ->
                establishSessionInTransaction(userVO, currentUserOrg, userOrgList, previousToken, authVersion));
    }

    /** 在版本锁所覆盖的事务内编译快照并发布新会话，防止旧快照绑定新版本。 */
    private LoginInfo establishSessionInTransaction(UserVO userVO, UserOrgVO currentUserOrg,
                                                    List<UserOrgVO> userOrgList, String previousToken, long authVersion) {
        String userId = userVO.getUserId();
        String tenantId = currentUserOrg.getTenantId();
        String orgId = currentUserOrg.getOrgId();
        if (!tenantLoginAvailability.isAvailable(userId, tenantId, orgId)
                || !loginPermissionCacheRefresher.isUserVersionCurrent(userId, authVersion)) {
            return null;
        }

        StpUtil.login(userId, new SaLoginParameter().setIsConcurrent(true).setIsShare(false));
        String token = StpUtil.getTokenValue();
        try {
            authorizationChanges.captureTenantVersion(StpUtil.getTokenSession(), tenantId);
            RoleQO roleQO = new RoleQO();
            roleQO.setUserCode(userVO.getUserCode());
            roleQO.setTenantId(tenantId);
            roleQO.setOrgId(orgId);
            List<RoleVO> roleList = iRoleService.selectByUserCode(roleQO);
            LoginPermissionSnapshotVO snapshot = loginPermissionAssembler.assemble(currentUserOrg, roleList);
            loginPermissionCacheRefresher.writeCache(userVO, currentUserOrg, snapshot);

            refreshTokenSessionContext(currentUserOrg, userId, authVersion);
            if (!tenantLoginAvailability.isAvailable(userId, tenantId, orgId)
                    || !loginPermissionCacheRefresher.isUserVersionCurrent(userId, authVersion)) {
                StpUtil.logoutByTokenValue(token);
                return null;
            }

            LoginInfo info = buildLoginInfo(userVO, currentUserOrg, token, userOrgList, snapshot);
            if (StringUtil.isNotBlank(previousToken)) {
                StpUtil.logoutByTokenValue(previousToken);
            }

            return info;
        } catch (RuntimeException exception) {
            try {
                StpUtil.logoutByTokenValue(token);
            } catch (RuntimeException cleanupException) {
                exception.addSuppressed(cleanupException);
            }

            throw exception;
        }
    }

    @Override
    public LoginInitVO initLogin() {
        return loginInitConfigSupport.buildLoginInit(RsaPasswordUtil.getPublicKeyBase64());
    }

    /**
     * 按登录配置验证滑块回执，开启校验时拒绝缺失或无效的回执。
     *
     * @param captchaVerification 前端取得的滑块验证回执
     * @param clientUid 验证回执关联的客户端标识
     * @return 可继续登录时返回成功，否则返回验证失败原因
     */
    private Response verifyLoginCaptcha(String captchaVerification, String clientUid) {
        if (!loginInitConfigSupport.isCaptchaRequired()) {
            return Response.success();
        }
        if (StringUtil.isBlank(captchaVerification)) {
            return Response.fail("Complete the slider verification first");
        }
        CaptchaVO captchaVO = new CaptchaVO();
        captchaVO.setCaptchaType(loginInitConfigSupport.resolveCaptchaType());
        captchaVO.setCaptchaVerification(StringUtil.trim(captchaVerification));
        if (StringUtil.isNotBlank(clientUid)) {
            captchaVO.setClientUid(StringUtil.trim(clientUid));
        }
        Response response = captchaService.verification(captchaVO);
        if (response == null || !response.isSuccess()) {
            return Response.fail("Slider verification failed or expired, verify again");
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

    /**
     * 将当前租户、机构及版本写入新令牌专属会话，版本最后写入。
     * @param currentUserOrg 当前租户机构
     * @param authVersion 持久账号授权版本
     */
    private void refreshTokenSessionContext(UserOrgVO currentUserOrg, String userId, long authVersion) {
        var member = memberService.activeIdentity(currentUserOrg.getTenantId(), userId);
        ThrowUtil.throwIf(member == null || member.getMemberId() == null || member.getVersion() == null,
                () -> new BusinessException("Current tenant member is unavailable"));
        var tokenSession = StpUtil.getTokenSession();
        tokenSession.set(SaTokenConstant.TOKEN_SESSION_AUTH_DOMAIN, "TENANT");
        tokenSession.set(SaTokenConstant.TOKEN_SESSION_MEMBER_ID, member.getMemberId());
        tokenSession.set(SaTokenConstant.TOKEN_SESSION_MEMBER_VERSION, member.getVersion().toString());
        tokenSession.set(SaTokenConstant.TOKEN_SESSION_TENANT_ID, currentUserOrg.getTenantId());
        if (currentUserOrg.getOrgId() != null) {
            tokenSession.set(SaTokenConstant.TOKEN_SESSION_ORG_ID, currentUserOrg.getOrgId());
        }
        tokenSession.set(SaTokenConstant.TOKEN_SESSION_USER_AUTH_VERSION, Long.toString(authVersion));
        tokenSession.set(SaTokenConstant.TOKEN_SESSION_CONTEXT_VERSION, String.valueOf(System.currentTimeMillis()));
    }

    /**
     * 用同一机构、令牌和权限快照组装登录及切换上下文的响应。
     *
     * @param userVO 已通过校验的用户
     * @param currentUserOrg 当前令牌选择的租户机构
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
        loginInfo.setAuthDomain("TENANT");
        loginInfo.setMemberId(StpUtil.getTokenSession().getString(SaTokenConstant.TOKEN_SESSION_MEMBER_ID));
        loginInfo.setPlatformAvailable(platformMemberService.activePlatformIdentity(userVO.getUserId()) != null);
        loginInfo.setUserId(userVO.getUserId());
        loginInfo.setUserName(userVO.getUserName());
        loginInfo.setTenantId(currentUserOrg.getTenantId());
        loginInfo.setTenantCode(currentUserOrg.getTenantCode());
        loginInfo.setTenantName(currentUserOrg.getTenantName());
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
     * 平台目标不携带租户机构，租户目标必须明确且非空；禁止未知域。
     * @param domain 目标域，旧租户客户端允许缺省
     * @param tenantId 目标租户
     * @param orgId 目标机构
     * @return 合法目标形态返回true
     */
    private boolean validTarget(String domain, String tenantId, String orgId) {
        if ("PLATFORM".equals(domain)) {
            return tenantId == null && orgId == null;
        }
        return (domain == null || "TENANT".equals(domain))
                && StringUtil.isNotBlank(tenantId) && (orgId == null || StringUtil.isNotBlank(orgId));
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
     * 显式指定范围必须精确匹配；未指定时才使用默认机构、默认绑定和首个可用绑定。
     *
     * @param loginDTO 客户端请求选择的租户机构
     * @param userVO 包含默认机构的用户
     * @param userOrgList 非空的可用机构绑定
     * @return 用于建立会话的机构绑定
     */
    private UserOrgVO resolveUserOrg(LoginDTO loginDTO, UserVO userVO, List<UserOrgVO> userOrgList) {
        if (StringUtil.isNotBlank(loginDTO.getTenantId()) || StringUtil.isNotBlank(loginDTO.getOrgId())) {
            return matchUserOrgByLoginSelection(loginDTO, userOrgList);
        }

        UserOrgVO matched = matchUserOrgByDefaultOrgId(userVO, userOrgList);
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
     * 在可用绑定中查找同时符合请求指定范围的首个机构。
     *
     * @param loginDTO 登录请求，缺省的租户或机构字段不参与匹配
     * @param userOrgList 数据库返回的可用机构绑定
     * @return 匹配的机构绑定，未指定范围或无匹配时返回 null
     */
    private UserOrgVO matchUserOrgByLoginSelection(LoginDTO loginDTO, List<UserOrgVO> userOrgList) {
        if (StringUtil.isBlank(loginDTO.getTenantId()) && StringUtil.isBlank(loginDTO.getOrgId())) {
            return null;
        }
        for (UserOrgVO userOrgVO : userOrgList) {
            if (userOrgVO == null) {
                continue;
            }

            boolean tenantMatch = StringUtil.isBlank(loginDTO.getTenantId())
                    || loginDTO.getTenantId().equals(userOrgVO.getTenantId());
            boolean orgMatch = StringUtil.isBlank(loginDTO.getOrgId())
                    || loginDTO.getOrgId().equals(userOrgVO.getOrgId());
            if (tenantMatch && orgMatch) {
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
        return memberService.legacyUserById(id);
    }

    @Override
    public void add(UserDTO userDTO) {
        AdminScope.actor();
        throw new BusinessException("Global account creation requires the invitation workflow");
    }

    @Override
    public void delById(String id) {
        AdminScope.actor();
        throw new BusinessException("Global accounts cannot be deleted by a tenant; use member management");
    }

    @Override
    public void update(UserDTO userDTO) {
        AdminScope.actor();
        throw new BusinessException("Global account changes require the dedicated account workflow");
    }

}
