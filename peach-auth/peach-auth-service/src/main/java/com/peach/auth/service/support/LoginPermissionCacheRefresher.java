package com.peach.auth.service.support;

import java.time.format.DateTimeFormatter;

import java.time.ZoneId;

import java.time.LocalDateTime;

import com.peach.auth.dao.AuthPartyDao;
import cn.dev33.satoken.stp.StpUtil;
import com.peach.common.exception.BusinessException;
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
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Indexed;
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
@Indexed
@Component
@RequiredArgsConstructor
public class LoginPermissionCacheRefresher {

    /** 按十进制长度和字典序比较版本，避免Lua浮点数丢失BIGINT精度；只发布已提交的更高版本。 */
    private static final DefaultRedisScript<Long> PUBLISH_USER_VERSION = new DefaultRedisScript<>("""
            local current = redis.call('GET', KEYS[1])
            local nextVersion = ARGV[1]
            if not current then
                return 0
            end
            if current == nextVersion then
                return 1
            end
            local previous = current
            if string.sub(previous, 1, 8) == 'BLOCKED:' then
                previous = string.sub(previous, 9)
            end
            if not string.match(previous, '^%d+$') then
                return 0
            end
            if string.len(nextVersion) > string.len(previous)
                or (string.len(nextVersion) == string.len(previous) and nextVersion > previous) then
                redis.call('SET', KEYS[1], nextVersion)
                return 1
            end
            return 0
            """, Long.class);

    /** 缺失账号版本先阻断；已经阻断当前持久版本时继续恢复，不直接恢复旧令牌。 */
    private static final DefaultRedisScript<Long> PREPARE_USER_VERSION_RECOVERY = new DefaultRedisScript<>("""
            local current = redis.call('GET', KEYS[1])
            local blocked = 'BLOCKED:' .. ARGV[1]
            if not current then
                redis.call('SET', KEYS[1], blocked)
                return 1
            end
            if current == blocked then
                return 1
            end
            return 0
            """, Long.class);

    /** 只有已知当前版本才能原子建立非过期阻断标记。 */
    private static final DefaultRedisScript<Long> BLOCK_USER_VERSION = new DefaultRedisScript<>("""
            if redis.call('GET', KEYS[1]) ~= ARGV[1] then
                return 0
            end
            redis.call('SET', KEYS[1], 'BLOCKED:' .. ARGV[1])
            return 1
            """, Long.class);

    private final StringRedisTemplate stringRedisTemplate;

    private final UserDao userDao;

    private final UserOrgDao userOrgDao;

    private final IRoleService roleService;

    private final LoginPermissionAssembler loginPermissionAssembler;

    private final AuthPartyDao authPartyDao;

    /**
     * 发布数据库新鲜读取的已提交用户版本，不恢复缺失键、不覆盖更高版本或同版本阻断标记。
     * @param userId 用户业务ID
     * @param version 已提交的非负账号版本
     * @return 版本已发布或已一致时返回true
     */
    public boolean publishUserVersion(String userId, long version) {
        if (StringUtil.isBlank(userId) || version < 0) {
            return false;
        }

        Long result = stringRedisTemplate.execute(PUBLISH_USER_VERSION,
                List.of(SaTokenConstant.userAuthVersionKey(userId)), Long.toString(version));
        return Long.valueOf(1).equals(result);
    }

    /**
     * 确认重新认证后是否需要恢复当前持久账号版本。
     * 缺失键会原子写入非过期阻断标记，必须撤销会话并推进数据库版本才能解除。
     * @param userId 用户业务ID
     * @param version 当前持久账号版本
     * @return 当前版本需要恢复时返回true；已有其他状态返回false
     */
    public boolean prepareUserVersionRecovery(String userId, long version) {
        if (StringUtil.isBlank(userId) || version < 0) {
            throw new IllegalArgumentException("Invalid account version");
        }

        Long result = stringRedisTemplate.execute(PREPARE_USER_VERSION_RECOVERY,
                List.of(SaTokenConstant.userAuthVersionKey(userId)), Long.toString(version));
        if (!Long.valueOf(0).equals(result) && !Long.valueOf(1).equals(result)) {
            throw new IllegalStateException("Account version recovery status is unavailable");
        }

        return Long.valueOf(1).equals(result);
    }

    /**
     * 在账号变更之前建立阻断，不将失败或未知状态解释为允许写入。
     * @param userId 用户业务ID
     * @param version 当前持久账号版本
     * @return 原子建立阻断时返回true
     */
    public boolean blockUserVersion(String userId, long version) {
        if (StringUtil.isBlank(userId) || version < 0) {
            return false;
        }

        Long result = stringRedisTemplate.execute(BLOCK_USER_VERSION,
                List.of(SaTokenConstant.userAuthVersionKey(userId)), Long.toString(version));
        return Long.valueOf(1).equals(result);
    }

    /**
     * 核对用户版本读模型；不存在、阻断或版本不一致均拒绝。
     * @param userId 用户业务ID
     * @param version 当前会话持有的账号版本
     * @return 版本一致时返回true
     */
    public boolean isUserVersionCurrent(String userId, long version) {
        if (StringUtil.isBlank(userId) || version < 0) {
            return false;
        }

        return Long.toString(version).equals(stringRedisTemplate.opsForValue()
                .get(SaTokenConstant.userAuthVersionKey(userId)));
    }

    /**
     * 刷新指定机构内拥有目标角色的用户权限缓存。
     * @param tenantId 租户业务 ID
     * @param orgId 机构业务 ID
     * @param roleCode 角色编码
     */
    public void refreshUsersByRole(String tenantId, String orgId, String roleCode) {
        if (StringUtil.isBlank(tenantId) || StringUtil.isBlank(orgId) || StringUtil.isBlank(roleCode)) {
            return;
        }
        AuthPartyDO query = new AuthPartyDO();
        query.setTenantId(tenantId);
        query.setOrgId(orgId);
        query.setRoleCode(roleCode);
        List<String> userCodes = authPartyDao.selectUserCodesByRole(query);
        if (CollectionUtils.isEmpty(userCodes)) {
            return;
        }
        for (String userCode : userCodes) {
            refreshUserByCode(tenantId, orgId, userCode);
        }
    }

    /**
     * 仅刷新用户在指定租户机构中的有效权限，不复用其他机构的绑定。
     * @param tenantId 租户业务 ID
     * @param orgId 机构业务 ID
     * @param userCode 用户编码
     */
    public void refreshUserByCode(String tenantId, String orgId, String userCode) {
        if (StringUtil.isBlank(tenantId) || StringUtil.isBlank(orgId) || StringUtil.isBlank(userCode)) {
            return;
        }
        UserDO query = new UserDO();
        query.setUserCode(StringUtil.trim(userCode));
        List<UserVO> users = userDao.select(query);
        if (CollectionUtils.isEmpty(users)) {
            return;
        }
        UserVO userVO = users.get(0);
        UserOrgVO currentUserOrg = resolveUserOrg(userVO.getUserId(), tenantId, orgId);
        if (currentUserOrg == null) {
            String userId = userVO.getUserId();
            stringRedisTemplate.delete(SatokenConstant.userContextCacheKey(userId, tenantId, orgId));
            stringRedisTemplate.delete(SaTokenConstant.userApiResourceCacheKey(userId, tenantId, orgId));
            stringRedisTemplate.delete(SatokenConstant.userButtonResourceCacheKey(userId, tenantId, orgId));
            return;
        }

        RoleQO roleQO = new RoleQO();
        roleQO.setTenantId(tenantId);
        roleQO.setOrgId(orgId);
        roleQO.setUserCode(StringUtil.trim(userCode));
        List<RoleVO> roleList = roleService.selectByUserCode(roleQO);
        LoginPermissionSnapshotVO snapshot = loginPermissionAssembler.assemble(
                currentUserOrg, roleList);
        writeCache(userVO, currentUserOrg, snapshot);
    }

    /**
     * 将全局身份资料与租户机构权限缓存分离；调用方必须提供已验证的绑定。
     * @param userVO 用户基础信息
     * @param currentUserOrg 当前有效机构绑定
     * @param snapshot 当前机构权限快照
     */
    public void writeCache(UserVO userVO, UserOrgVO currentUserOrg,
                           LoginPermissionSnapshotVO snapshot) {
        String userId = userVO.getUserId();
        String tenantId = currentUserOrg.getTenantId();
        String orgId = currentUserOrg.getOrgId();
        String profileKey = SatokenConstant.USER_PROFILE_CACHE_PREFIX + userId;
        String contextKey = SatokenConstant.userContextCacheKey(userId, tenantId, orgId);
        String apiKey = SaTokenConstant.userApiResourceCacheKey(userId, tenantId, orgId);
        String buttonKey = SatokenConstant.userButtonResourceCacheKey(userId, tenantId, orgId);
        stringRedisTemplate.delete(contextKey);
        stringRedisTemplate.delete(apiKey);
        stringRedisTemplate.delete(buttonKey);
        // 清除旧用户级授权键，避免不同租户机构之间共享权限。
        stringRedisTemplate.delete(SaTokenConstant.USER_API_RESOURCE_CACHE_PREFIX + userId);
        stringRedisTemplate.delete(SatokenConstant.USER_BUTTON_RESOURCE_CACHE_PREFIX + userId);

        Map<String, String> profile = new LinkedHashMap<>();
        profile.put(SatokenConstant.USER_PROFILE_FIELD_USER_ID, userId);
        profile.put(SatokenConstant.USER_PROFILE_FIELD_USER_CODE, StringUtil.nvl(userVO.getUserCode(), ""));
        profile.put(SatokenConstant.USER_PROFILE_FIELD_USER_NAME, StringUtil.nvl(userVO.getUserName(), ""));
        stringRedisTemplate.opsForHash().putAll(profileKey, profile);

        Map<String, String> context = new LinkedHashMap<>();
        context.put(SatokenConstant.USER_PROFILE_FIELD_USER_ID, userId);
        context.put(SatokenConstant.USER_PROFILE_FIELD_TENANT_ID, tenantId);
        context.put(SatokenConstant.USER_PROFILE_FIELD_TENANT_NAME, StringUtil.nvl(currentUserOrg.getTenantName(), ""));
        context.put(SatokenConstant.USER_PROFILE_FIELD_ORG_ID, StringUtil.nvl(orgId, ""));
        context.put(SatokenConstant.USER_PROFILE_FIELD_ORG_CODE, StringUtil.nvl(currentUserOrg.getOrgCode(), ""));
        context.put(SatokenConstant.USER_PROFILE_FIELD_ORG_NAME, StringUtil.nvl(currentUserOrg.getOrgName(), ""));

        Set<String> apiResources = snapshot.getApiResourceCodes() == null
                ? new LinkedHashSet<>()
                : new LinkedHashSet<>(snapshot.getApiResourceCodes());
        Set<String> buttonResources = snapshot.getButtonResourceCodes() == null
                ? new LinkedHashSet<>()
                : new LinkedHashSet<>(snapshot.getButtonResourceCodes());
        if (!apiResources.isEmpty()) {
            String[] resourceValues = apiResources.toArray(new String[0]);
            stringRedisTemplate.opsForSet().add(apiKey, resourceValues);
        }
        if (!buttonResources.isEmpty()) {
            stringRedisTemplate.opsForSet().add(buttonKey, buttonResources.toArray(new String[0]));
        }
        // 最后发布上下文；业务服务在此之前拒绝恢复该范围的上下文。
        if (apiResources.size() > 5000 || buttonResources.size() > 5000) {
            throw new BusinessException("Authorization snapshot exceeds the safety bound");
        }
        var session = StpUtil.getTokenSession();
        session.set(SaTokenConstant.TOKEN_SESSION_API_PERMISSIONS, List.copyOf(apiResources));
        session.set(SaTokenConstant.TOKEN_SESSION_BUTTON_PERMISSIONS, List.copyOf(buttonResources));
        session.set(SaTokenConstant.TOKEN_SESSION_CONTEXT_SNAPSHOT, Map.copyOf(context));
        session.set(SaTokenConstant.TOKEN_SESSION_NAVIGATION_SNAPSHOT, Map.of(
                "roleList", snapshot.getRoleList(), "menuList", snapshot.getMenuList(),
                "routerList", snapshot.getRouterList(), "permissionList", snapshot.getPermissionList()));
        long deadline = System.currentTimeMillis() + 900_000;
        if (snapshot.getExpiresAt() != null) {
            deadline = Math.min(deadline, LocalDateTime.parse(snapshot.getExpiresAt(),
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
        }
        session.set(SaTokenConstant.TOKEN_SESSION_AUTH_VALID_UNTIL, Long.toString(deadline));
        session.set(SaTokenConstant.TOKEN_SESSION_SNAPSHOT_READY, "READY");
        stringRedisTemplate.opsForHash().putAll(contextKey, context);
        log.debug("Refreshed login permission cache, userId={}, tenantId={}, orgId={}",
                userId, currentUserOrg.getTenantId(), currentUserOrg.getOrgId());
    }

    /**
     * 仅查找指定租户和机构的有效绑定，缺少目标绑定时禁止回退到其他机构。
     * @param userId 用户业务 ID
     * @param tenantId 目标租户
     * @param orgId 目标机构
     * @return 精确匹配的绑定；不存在时返回 null
     */
    private UserOrgVO resolveUserOrg(String userId, String tenantId, String orgId) {
        List<UserOrgVO> userOrgList = userOrgDao.selectByUserIdAndTenantId(userId, tenantId);
        if (CollectionUtils.isEmpty(userOrgList)) {
            return null;
        }
        for (UserOrgVO userOrgVO : userOrgList) {
            if (userOrgVO != null && tenantId.equals(userOrgVO.getTenantId())
                    && orgId.equals(userOrgVO.getOrgId())) {
                return userOrgVO;
            }
        }
        return null;
    }
}
