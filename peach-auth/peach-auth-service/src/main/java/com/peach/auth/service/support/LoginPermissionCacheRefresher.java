package com.peach.auth.service.support;

import com.peach.auth.dao.AuthPartyDao;
import com.peach.common.constant.SaTokenConstant;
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
import com.peach.common.util.StringUtil;
import com.peach.satoken.constant.SatokenConstant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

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
 * @CreateTime 2026/11/06
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginPermissionCacheRefresher {

    private final StringRedisTemplate stringRedisTemplate;

    private final UserDao userDao;

    private final UserOrgDao userOrgDao;

    private final IRoleService roleService;

    private final LoginPermissionAssembler loginPermissionAssembler;

    private final AuthPartyDao authPartyDao;

    /**
     * 在机构生命周期写入前捕获成员，提交后清除停用机构的 API 缓存或恢复启用机构权限。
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
        if (currentUserOrg == null) {
            stringRedisTemplate.delete(SaTokenConstant.userApiResourceCacheKey(userVO.getUserId(), orgId));
            return;
        }
        RoleQO roleQO = new RoleQO();
        roleQO.setOrgId(orgId);
        roleQO.setUserCode(StringUtil.trim(userCode));
        List<RoleVO> roleList = roleService.selectByUserCode(roleQO);
        LoginPermissionSnapshotVO snapshot = loginPermissionAssembler.assemble(
                currentUserOrg, roleList);
        writeCache(userVO, currentUserOrg, snapshot);
    }

    public void writeCache(UserVO userVO, UserOrgVO currentUserOrg,
                           LoginPermissionSnapshotVO snapshot) {
        String userId = userVO.getUserId();
        String profileKey = SatokenConstant.USER_PROFILE_CACHE_PREFIX + userId;
        String apiKey = SaTokenConstant.userApiResourceCacheKey(
                userId, currentUserOrg.getOrgId());
        String legacyApiKey = SaTokenConstant.USER_API_RESOURCE_CACHE_PREFIX + userId;
        String buttonKey = "peach:security:user:button-resources:" + userId;
        stringRedisTemplate.delete(profileKey);
        stringRedisTemplate.delete(apiKey);
        stringRedisTemplate.delete(legacyApiKey);
        stringRedisTemplate.delete(buttonKey);

        Map<String, String> profile = new LinkedHashMap<>();
        profile.put(SatokenConstant.USER_PROFILE_FIELD_USER_ID, userId);
        profile.put(SatokenConstant.USER_PROFILE_FIELD_USER_CODE, userVO.getUserCode());
        profile.put(SatokenConstant.USER_PROFILE_FIELD_USER_NAME, userVO.getUserName());
        profile.put(SatokenConstant.USER_PROFILE_FIELD_ORG_ID, currentUserOrg.getOrgId());
        profile.put(SatokenConstant.USER_PROFILE_FIELD_ORG_CODE, currentUserOrg.getOrgCode());
        profile.put(SatokenConstant.USER_PROFILE_FIELD_ORG_NAME, currentUserOrg.getOrgName());
        profile.put(SatokenConstant.USER_PROFILE_FIELD_CONTEXT_VERSION, "1");
        stringRedisTemplate.opsForHash().putAll(profileKey, profile);

        Set<String> apiResources = snapshot.getApiResourceCodes() == null
                ? new LinkedHashSet<>()
                : new LinkedHashSet<>(snapshot.getApiResourceCodes());
        Set<String> buttonResources = snapshot.getButtonResourceCodes() == null
                ? new LinkedHashSet<>()
                : new LinkedHashSet<>(snapshot.getButtonResourceCodes());
        if (!apiResources.isEmpty()) {
            String[] resourceValues = apiResources.toArray(new String[0]);
            stringRedisTemplate.opsForSet().add(apiKey, resourceValues);
            // 双写旧版 Key，保证 Gateway 滚动升级期间的旧实例仍可读取权限缓存。
            stringRedisTemplate.opsForSet().add(legacyApiKey, resourceValues);
        }
        if (!buttonResources.isEmpty()) {
            stringRedisTemplate.opsForSet().add(buttonKey, buttonResources.toArray(new String[0]));
        }
        log.debug("Refreshed login permission cache, userId={}, orgId={}",
                userId, currentUserOrg.getOrgId());
    }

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
