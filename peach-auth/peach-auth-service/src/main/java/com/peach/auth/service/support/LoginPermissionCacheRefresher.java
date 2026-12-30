package com.peach.auth.service.support;

import com.peach.auth.common.AuthPermissionConst;
import com.peach.auth.common.AuthRedisConst;
import com.peach.auth.dao.AuthPartyDao;
import com.peach.auth.dao.UserDao;
import com.peach.auth.dao.UserOrgDao;
import com.peach.auth.entity.AuthPartyDO;
import com.peach.auth.entity.UserDO;
import com.peach.auth.qo.RoleQO;
import com.peach.auth.service.IRoleService;
import com.peach.auth.service.assembler.LoginPermissionAssembler;
import com.peach.auth.vo.LoginPermissionSnapshotVO;
import com.peach.auth.vo.RoleVO;
import com.peach.auth.vo.UserOrgVO;
import com.peach.auth.vo.UserVO;
import com.peach.common.constant.SaTokenConstant;
import com.peach.common.util.StringUtil;
import com.peach.redis.tool.RedisDao;
import com.peach.satoken.constant.SatokenConstant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 登录权限缓存刷新：授权变更后同步网关共享读模型。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/6 00:00
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginPermissionCacheRefresher {

    private final RedisDao redis;

    private final UserDao userDao;

    private final UserOrgDao userOrgDao;

    private final IRoleService roleService;

    private final LoginPermissionAssembler loginPermissionAssembler;

    private final AuthPartyDao authPartyDao;

    /**
     * 在机构生命周期写入前捕获成员，提交后清除停用机构的 API 缓存或恢复启用机构权限。
     *
     * @param orgId 目标机构
     */
    public void refreshOrganizationAfterCommit(String orgId) {
        List<String> users = userOrgDao.selectUserCodesByOrg(orgId);
        PermissionRefreshSupport.afterCommit(() -> {
            for (String code : users) {
                refreshUserByCode(orgId, code);
            }
        });
    }

    /**
     * 按受影响的角色刷新用户权限。
     *
     * @param orgId 机构标识
     * @param roleCode 角色编码
     */
    public void refreshUsersByRole(String orgId, String roleCode) {
        if (StringUtil.isBlank(orgId) || StringUtil.isBlank(roleCode)) {
            return;
        }
        AuthPartyDO query = new AuthPartyDO();
        query.setOrgId(orgId);
        query.setRoleCode(roleCode);
        List<String> userCodes = authPartyDao.selectUserCodesByRole(query);
        if (CollectionUtils.isEmpty(userCodes)) {
            return;
        }
        for (String userCode : userCodes) {
            refreshUserByCode(orgId, userCode);
        }
    }

    /**
     * 按用户编码刷新对应机构下的权限。
     *
     * @param orgId 机构标识
     * @param userCode 用户编码
     */
    public void refreshUserByCode(String orgId, String userCode) {
        if (StringUtil.isBlank(orgId) || StringUtil.isBlank(userCode)) {
            return;
        }
        UserDO query = new UserDO();
        query.setUserCode(StringUtil.trim(userCode));
        List<UserVO> users = userDao.select(query);
        if (CollectionUtils.isEmpty(users)) {
            return;
        }
        UserVO userVO = users.get(0);
        UserSensitiveFieldSupport.decryptUserFields(userVO);
        UserOrgVO currentUserOrg = resolveUserOrg(userVO.getUserId(), orgId);
        if (currentUserOrg == null || !AuthPermissionConst.isEnabled(userVO.getStatus())) {
            String userId = userVO.getUserId();
            redis.delete(SaTokenConstant.userApiResourceCacheKey(userId, orgId));
            if (orgId.equals(redis.hmGet(SatokenConstant.USER_PROFILE_CACHE_PREFIX + userId,
                    SatokenConstant.USER_PROFILE_FIELD_ORG_ID))) {
                clearSharedKeys(userId);
            }
            return;
        }
        RoleQO roleQO = new RoleQO();
        roleQO.setOrgId(orgId);
        roleQO.setUserCode(StringUtil.trim(userCode));
        List<RoleVO> roleList = roleService.selectByUserCode(roleQO);
        LoginPermissionSnapshotVO snapshot = loginPermissionAssembler.assemble(
                currentUserOrg, roleList);
        Object activeOrg = redis.hmGet(SatokenConstant.USER_PROFILE_CACHE_PREFIX + userVO.getUserId(),
                SatokenConstant.USER_PROFILE_FIELD_ORG_ID);
        if (activeOrg != null && !orgId.equals(activeOrg)) {
            redis.replaceSet(SaTokenConstant.userApiResourceCacheKey(userVO.getUserId(), orgId),
                    resources(snapshot.getApiResourceCodes()));
            return;
        }
        writeCache(userVO, currentUserOrg, snapshot);
    }

    /**
     * 写入新的用户权限快照。
     *
     * @param userVO 用户视图
     * @param currentUserOrg 当前用户机构关系
     * @param snapshot 状态快照
     */
    public void writeCache(UserVO userVO, UserOrgVO currentUserOrg,
                           LoginPermissionSnapshotVO snapshot) {
        String userId = userVO.getUserId();
        String profileKey = SatokenConstant.USER_PROFILE_CACHE_PREFIX + userId;
        String apiKey = SaTokenConstant.userApiResourceCacheKey(
                userId, currentUserOrg.getOrgId());
        String legacyApiKey = SaTokenConstant.USER_API_RESOURCE_CACHE_PREFIX + userId;
        String buttonKey = SaTokenConstant.USER_BUTTON_RESOURCE_CACHE_PREFIX + userId;
        Map<Object, Object> profile = new LinkedHashMap<>();
        profile.put(SatokenConstant.USER_PROFILE_FIELD_USER_ID, userId);
        profile.put(SatokenConstant.USER_PROFILE_FIELD_USER_CODE, userVO.getUserCode());
        profile.put(SatokenConstant.USER_PROFILE_FIELD_USER_NAME, userVO.getUserName());
        profile.put(SatokenConstant.USER_PROFILE_FIELD_ORG_ID, currentUserOrg.getOrgId());
        profile.put(SatokenConstant.USER_PROFILE_FIELD_ORG_CODE, currentUserOrg.getOrgCode());
        profile.put(SatokenConstant.USER_PROFILE_FIELD_ORG_NAME, currentUserOrg.getOrgName());
        profile.put(SatokenConstant.USER_PROFILE_FIELD_CONTEXT_VERSION, AuthRedisConst.INITIAL_CONTEXT_VERSION);
        Set<String> apiResources = resources(snapshot.getApiResourceCodes());
        redis.replaceSet(apiKey, apiResources);
        redis.replaceSet(legacyApiKey, apiResources);
        redis.replaceSet(buttonKey, resources(snapshot.getButtonResourceCodes()));
        // 仅更新身份和机构字段，保留语言等与本次会话无关的用户偏好。
        redis.hmSetAll(profileKey, profile);
        log.debug("Refreshed login permission cache, userId={}, orgId={}",
                userId, currentUserOrg.getOrgId());
    }

    private Set<String> resources(Collection<String> codes) {
        return codes == null ? Set.of() : new LinkedHashSet<>(codes);
    }

    /**
     * 停用、删除或更换密码时，在写入前捕获机构，提交后清理所有登录读模型。
     */
    public void clearAfterCommit(String userId, Runnable logout) {
        List<UserOrgVO> memberships = userOrgDao.selectByUserId(userId);
        PermissionRefreshSupport.afterCommit(() -> {
            try {
                logout.run();
            } finally {
                for (UserOrgVO membership : memberships) {
                    redis.delete(SaTokenConstant.userApiResourceCacheKey(userId, membership.getOrgId()));
                }
                clearSharedKeys(userId);
            }
        });
    }

    /**
     * 清除身份变更影响的共享缓存键。
     *
     * @param userId 用户标识
     */
    private void clearSharedKeys(String userId) {
        redis.delete(SatokenConstant.USER_PROFILE_CACHE_PREFIX + userId);
        redis.delete(SaTokenConstant.USER_API_RESOURCE_CACHE_PREFIX + userId);
        redis.delete(SaTokenConstant.USER_BUTTON_RESOURCE_CACHE_PREFIX + userId);
    }

    /**
     * 管理端改名后只更新现有登录资料，不为离线用户组装残缺资料。
     */
    public void renameAfterCommit(String userId, String userName) {
        PermissionRefreshSupport.afterCommit(() -> redis.putHashFieldIfPresent(
                SatokenConstant.USER_PROFILE_CACHE_PREFIX + userId, SatokenConstant.USER_PROFILE_FIELD_USER_NAME, userName));
    }

    /**
     * 解析需要刷新权限的用户机构关系。
     *
     * @param userId 用户标识
     * @param orgId 机构标识
     * @return 用户机构关系
     */
    private UserOrgVO resolveUserOrg(String userId, String orgId) {
        List<UserOrgVO> userOrgList = userOrgDao.selectByUserId(userId);
        if (CollectionUtils.isEmpty(userOrgList)) {
            return null;
        }
        for (UserOrgVO userOrgVO : userOrgList) {
            if (userOrgVO != null && orgId.equals(userOrgVO.getOrgId())) {
                return userOrgVO;
            }
        }
        return null;
    }
}
