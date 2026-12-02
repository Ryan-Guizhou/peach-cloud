package com.peach.auth.service.impl;

import com.peach.satoken.data.AuthorizationWriteGuard;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import com.github.pagehelper.PageInfo;
import com.peach.auth.LoginInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.auth.dao.PlatformMemberDao;
import com.peach.auth.dao.PlatformRoleDao;
import com.peach.auth.service.support.AuthorizationChangeService;
import com.peach.auth.vo.ResourceVO;
import com.peach.auth.dao.UserDao;
import com.peach.auth.vo.PlatformMemberVO;
import com.peach.auth.vo.MenuVO;
import com.peach.auth.vo.RoleVO;
import com.peach.auth.vo.RouterVO;
import com.peach.auth.vo.UserOrgVO;
import com.peach.auth.vo.UserVO;
import com.peach.common.constant.SaTokenConstant;
import com.peach.satoken.constant.SatokenConstant;
import org.springframework.data.redis.core.StringRedisTemplate;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.common.util.StringUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.stream.Collectors;
import java.util.function.Function;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;

/**
 * 受保护的平台身份及超管任命。
 * 账号、平台成员和角色关系独立；任何平台权限不产生客户业务数据许可。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 18:10
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class PlatformMemberService {

    private final PlatformMemberDao memberDao;

    private final UserDao userDao;

    private final StringRedisTemplate redisTemplate;
    private final PlatformRoleDao platformRoleDao;
    private final AuthorizationChangeService authorizationChanges;
    private final AuthorizationWriteGuard writeGuard;

    /**
     * 治理写入先锁定受保护角色，避免操作者停用与治理变更并发穿透。
     * @return 当前有效超管
     */
    public UserContext requireSuperAdminForWrite() {
        requireSuperAdmin();
        authorizationChanges.beginGlobalChange();
        ThrowUtil.throwIfNull(memberDao.lockSuperAdminRole(),
                () -> new BusinessException("Protected platform role is unavailable"));
        return requireSuperAdmin();
    }

    /**
     * 仅由已验证密码或当前有效会话的认证服务调用；在共享平台角色锁下签发新令牌。
     * @param user 已认证账号
     * @param bindings 当前可用租户机构
     * @param memberId 已核验平台成员主键
     * @param memberVersion 已核验成员版本
     * @param authVersion 已提交账号版本
     * @param previousToken 切换时被替换令牌
     * @return 不包含任何租户机构的平台会话，失效时返回空
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public LoginInfo establishSession(UserVO user, List<UserOrgVO> bindings, String memberId,
                                      Long memberVersion, long authVersion, String previousToken) {
        RoleVO role = memberDao.lockSuperAdminRole();
        PlatformMemberVO member = role == null ? null : activePlatformIdentity(user.getUserId());
        String accountVersion = Long.toString(authVersion);
        String accountKey = SaTokenConstant.userAuthVersionKey(user.getUserId());
        if (member == null || !Objects.equals(member.getId(), memberId)
                || memberVersion == null || !Objects.equals(member.getVersion(), memberVersion)
                || !accountVersion.equals(redisTemplate.opsForValue().get(accountKey))) {
            return null;
        }

        String userId = user.getUserId();
        redisTemplate.opsForHash().putAll(SatokenConstant.USER_PROFILE_CACHE_PREFIX + userId, Map.of(
                SatokenConstant.USER_PROFILE_FIELD_USER_ID, userId,
                SatokenConstant.USER_PROFILE_FIELD_USER_CODE, user.getUserCode(),
                SatokenConstant.USER_PROFILE_FIELD_USER_NAME, StringUtil.nvl(user.getUserName(), "")));

        StpUtil.login(userId, new SaLoginParameter().setIsConcurrent(true).setIsShare(false));
        String token = StpUtil.getTokenValue();
        try {
            var tokenSession = StpUtil.getTokenSession();
            authorizationChanges.captureGlobalVersion(tokenSession);
            tokenSession.set(SaTokenConstant.TOKEN_SESSION_AUTH_DOMAIN, "PLATFORM");
            tokenSession.set(SaTokenConstant.TOKEN_SESSION_MEMBER_ID, memberId);
            tokenSession.set(SaTokenConstant.TOKEN_SESSION_MEMBER_VERSION, memberVersion.toString());
            tokenSession.set(SaTokenConstant.TOKEN_SESSION_USER_AUTH_VERSION, accountVersion);
            tokenSession.set(SaTokenConstant.TOKEN_SESSION_CONTEXT_VERSION, Long.toString(System.currentTimeMillis()));
            redisTemplate.opsForValue().set(SaTokenConstant.platformContextCacheKey(userId, memberId),
                    memberVersion.toString());

            LoginInfo info = new LoginInfo();
            info.setAuthDomain("PLATFORM");
            info.setMemberId(memberId);
            info.setPlatformAvailable(true);
            info.setUserId(userId);
            info.setUserName(user.getUserName());
            info.setUserOrgList(bindings == null ? List.of() : bindings);
            boolean superAdmin = activeSuperAdmin(userId) != null;
            RoleVO effectiveRole = superAdmin ? role : platformRoleDao.role(member.getRoleId());
            ThrowUtil.throwIfNull(effectiveRole, () -> new BusinessException("Platform role is unavailable"));
            effectiveRole.setAuthDomain("PLATFORM");
            effectiveRole.setRoleScope("PLATFORM");
            info.setRoleList(List.of(effectiveRole));
            List<ResourceVO> resources = superAdmin ? platformRoleDao.availableResources() : platformRoleDao.effectiveResources(userId);
            Set<String> permissionSet = resources.stream().filter(resource -> "BUTTON".equals(resource.getResourceType()))
                    .map(ResourceVO::getResourceCode).collect(Collectors.toCollection(LinkedHashSet::new));
            if (superAdmin) {
                permissionSet.addAll(List.of("tenant:view", "tenant:add", "tenant:update", "tenant:status", "tenant:delete",
                    "platformMember:view", "platformMember:appoint", "platformMember:status",
                    "platformCatalog:view", "platformCatalog:write", "platformRole:view", "platformRole:write", "platformField:appoint",
                    "tenantCapability:view", "tenantCapability:write", "tenantCapability:sensitive"));
            }
            List<String> permissions = List.copyOf(permissionSet);
            info.setPermissionList(permissions);
            List<MenuVO> menus = new ArrayList<>();
            List<RouterVO> routes = new ArrayList<>();
            if (permissions.contains("tenant:view")) {
                menus.add(protectedMenu("platformTenant", "租户管理", "/tenant", 1));
                routes.add(protectedRoute("platformTenant", "租户管理", "/tenant", "system/tenant"));
            }
            if (permissions.contains("platformMember:view") || permissions.contains("platformRole:view")) {
                menus.add(protectedMenu("platformMember", "平台成员与角色", "/platform-members", 2));
                routes.add(protectedRoute("platformMember", "平台成员与角色", "/platform-members", "system/platform-member"));
            }
            if (permissions.contains("platformCatalog:view")) {
                menus.add(protectedMenu("platformCatalog", "全局目录", "/platform-catalog", 3));
                routes.add(protectedRoute("platformCatalog", "全局目录", "/platform-catalog", "system/platform-catalog"));
            }
            Set<String> functionIds = resources.stream().map(ResourceVO::getFuncId)
                    .filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new));
            if (!functionIds.isEmpty()) {
                List<MenuVO> definitions = platformRoleDao.navigationMenus();
                Map<String, MenuVO> byId = definitions.stream().collect(Collectors.toMap(MenuVO::getMenuId, Function.identity()));
                Set<String> selected = definitions.stream().filter(menu -> functionIds.contains(menu.getFuncId()))
                        .map(MenuVO::getMenuId).collect(Collectors.toCollection(LinkedHashSet::new));
                for (String id : List.copyOf(selected)) {
                    MenuVO current = byId.get(id);
                    Set<String> visited = new LinkedHashSet<>();
                    while (current != null && current.getParentMenuId() != null) {
                        ThrowUtil.throwIf(!visited.add(current.getMenuId()) || visited.size() > 30,
                                () -> new BusinessException("Platform navigation hierarchy is invalid"));
                        MenuVO parent = byId.get(current.getParentMenuId());
                        ThrowUtil.throwIf(parent == null || !Integer.valueOf(0).equals(parent.getIsLeaf()),
                                () -> new BusinessException("Platform navigation ancestor is unavailable"));
                        selected.add(parent.getMenuId());
                        current = parent;
                    }
                }
                menus.addAll(definitions.stream().filter(menu -> selected.contains(menu.getMenuId())).toList());
                routes.addAll(platformRoleDao.navigationRoutes(List.copyOf(functionIds)));
            }
            Map<String, MenuVO> uniqueMenus = new LinkedHashMap<>();
            for (MenuVO menu : menus) {
                uniqueMenus.putIfAbsent(StringUtil.isBlank(menu.getMenuUrl()) ? "ID:" + menu.getMenuId() : menu.getMenuUrl(), menu);
            }
            Map<String, RouterVO> uniqueRoutes = new LinkedHashMap<>();
            routes.forEach(route -> uniqueRoutes.putIfAbsent(route.getRouterUrl(), route));
            info.setMenuList(List.copyOf(uniqueMenus.values()));
            info.setRouterList(List.copyOf(uniqueRoutes.values()));
            Set<String> apis = new LinkedHashSet<>(ownAccountApis());
            if (superAdmin) {
                apis.addAll(superAdminApis());
            }
            resources.stream().filter(resource -> "API".equals(resource.getResourceType()))
                    .map(ResourceVO::getResourceCode).forEach(apis::add);
            String apiKey = SaTokenConstant.userApiResourceCacheKey(userId, "PLATFORM", memberId);
            redisTemplate.delete(apiKey);
            redisTemplate.opsForSet().add(apiKey, apis.toArray(String[]::new));
            String buttonKey = SatokenConstant.userButtonResourceCacheKey(userId, "PLATFORM", memberId);
            redisTemplate.delete(buttonKey);
            if (!permissions.isEmpty()) {
                redisTemplate.opsForSet().add(buttonKey, permissions.toArray(String[]::new));
            }
            ThrowUtil.throwIf(apis.size() > 4096 || permissions.size() > 4096,
                    () -> new BusinessException("Platform permission snapshot exceeds the supported limit"));
            long deadline = System.currentTimeMillis() + 15 * 60 * 1000;
            String expiresAt = platformRoleDao.snapshotExpiry(userId);
            if (expiresAt != null) {
                long expires = LocalDateTime.parse(expiresAt, DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")
                        .withResolverStyle(ResolverStyle.STRICT)).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
                deadline = Math.min(deadline, expires);
            }
            ThrowUtil.throwIf(deadline <= System.currentTimeMillis(),
                    () -> new BusinessException("Platform authorization expired during authentication"));
            tokenSession.set(SaTokenConstant.TOKEN_SESSION_API_PERMISSIONS, List.copyOf(apis));
            tokenSession.set(SaTokenConstant.TOKEN_SESSION_BUTTON_PERMISSIONS, List.copyOf(permissions));
            tokenSession.set(SaTokenConstant.TOKEN_SESSION_AUTH_VALID_UNTIL, Long.toString(deadline));
            tokenSession.set(SaTokenConstant.TOKEN_SESSION_SNAPSHOT_READY, "READY");
            tokenSession.set(SaTokenConstant.TOKEN_SESSION_NAVIGATION_SNAPSHOT, Map.of(
                    "roleList", info.getRoleList(), "menuList", info.getMenuList(),
                    "routerList", info.getRouterList(), "permissionList", info.getPermissionList()));
            info.setResourceList(List.of());
            info.setDefaultRoute("/workspace");
            info.setToken(token);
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

    /**
     * 构造首批受保护治理菜单；后续全局目录发布接管普通动态菜单。
     * @param code 稳定菜单编码
     * @param name 展示名称
     * @param path 固定前端入口
     * @param order 展示顺序
     * @return 已授权菜单
     */
    private MenuVO protectedMenu(String code, String name, String path, int order) {
        MenuVO menu = new MenuVO();
        menu.setMenuId(code);
        menu.setMenuCode(code);
        menu.setMenuName(name);
        menu.setMenuUrl(path);
        menu.setIsLeaf(1);
        menu.setIsShow(1);
        menu.setSortNo(order);
        return menu;
    }

    /**
     * 构造与现有组件白名单对应的受保护路由。
     * @param code 稳定编码
     * @param name 展示名称
     * @param path 页面地址
     * @param component 前端组件目录
     * @return 已授权路由
     */
    private RouterVO protectedRoute(String code, String name, String path, String component) {
        RouterVO route = new RouterVO();
        route.setRouterId(code);
        route.setRouterCode(code);
        route.setRouterName(name);
        route.setRouterUrl(path);
        route.setFilePath(component);
        route.setIsAuth(1);
        return route;
    }

    /**
     * 仅对已通过本次密码认证的账号查询有效平台治理身份。
     * @param userId 已认证账号
     * @return 当前有效超管身份
     */
    public PlatformMemberVO activeSuperAdmin(String userId) {
        if (StringUtil.isBlank(userId)) {
            return null;
        }

        return memberDao.selectSuperAdmin(userId, DateUtil.nowTime());
    }

    /** 密码认证后查找有效平台身份，普通角色没有超管的固定治理能力。 */
    public PlatformMemberVO activePlatformIdentity(String userId) {
        return StringUtil.isBlank(userId) ? null : platformRoleDao.identity(userId);
    }

    /** 对真实目标租户重新验证同一路径中的平台治理许可。 */
    public UserContext requirePermission(String permission, String targetTenantId) {
        UserContext actor = SecurityContextHolder.get();
        ThrowUtil.throwIf(actor == null || !"PLATFORM".equals(actor.getAuthDomain())
                        || actor.getTenantId() != null || actor.getOrgId() != null,
                () -> new BusinessException("Platform member context is required"));
        PlatformMemberVO member = activePlatformIdentity(actor.getUserId());
        ThrowUtil.throwIf(member == null || !Objects.equals(member.getId(), actor.getMemberId())
                        || !Objects.equals(member.getVersion(), actor.getMemberVersion()),
                () -> new BusinessException("Platform membership is no longer current"));
        ThrowUtil.throwIf(activeSuperAdmin(actor.getUserId()) == null
                        && platformRoleDao.permission(actor.getUserId(), permission, targetTenantId) == 0,
                () -> new BusinessException("Platform governance permission or target scope is missing"));
        return actor;
    }

    /** 由业务写事务复核平台许可；调用方负责按实际变更域建立版本屏障。 */
    public UserContext requirePermissionForWrite(String permission, String targetTenantId) {
        writeGuard.requireCurrent();
        ThrowUtil.throwIfNull(memberDao.lockSuperAdminRole(),
                () -> new BusinessException("Platform management authority is unavailable"));
        return requirePermission(permission, targetTenantId);
    }

    /** 返回null仅表示持久超管全局治理；普通角色的空集合绝不代表全部租户。 */
    public List<String> allowedTenantIds(String permission) {
        UserContext actor = requirePermission(permission, null);
        return activeSuperAdmin(actor.getUserId()) != null ? null
                : platformRoleDao.manageableTenants(actor.getUserId(), permission);
    }

    /**
     * 返回平台及租户身份均可操作的本人账号接口，不包含客户业务权限。
     * @return 本人账号操作API集合
     */
    private static Set<String> ownAccountApis() {
        return Set.of("GET:/api/auth/profile", "POST:/api/auth/profile/basic", "POST:/api/auth/changePassword",
                "POST:/api/auth/switchContext", "POST:/api/auth/logout", "GET:/api/auth/context", "GET:/api/auth/permissions",
                "GET:/api/auth/security/status", "POST:/api/auth/security/contact/start", "POST:/api/auth/security/contact/verify");
    }

    /**
     * 构建平台超级管理员明确允许的治理目录操作集合。
     * @return 平台治理API集合
     */
    private static Set<String> superAdminApis() {
        Set<String> result = new LinkedHashSet<>();
        for (String kind : List.of("function", "resource", "menu", "router")) {
            String prefix = "/api/auth/platform/catalog/" + kind;
            result.add("POST:" + prefix + "/pageList");
            result.add("GET:" + prefix + "/selectById");
            result.add("POST:" + prefix + "/add");
            result.add("POST:" + prefix + "/update");
            result.add("DELETE:" + prefix + "/delete");
        }
        for (String action : List.of("pageList", "add", "update", "status", "capability/pageList", "capability/status", "capability/sensitive")) {
            result.add("POST:/api/auth/platform/tenant/" + action);
        }
        result.add("GET:/api/auth/platform/tenant/selectById");
        result.add("DELETE:/api/auth/platform/tenant/delete");
        for (String action : List.of("pageList", "appoint", "status")) {
            result.add("POST:/api/auth/platform/member/" + action);
        }
        result.addAll(Set.of("POST:/api/auth/platform/role/pageList", "GET:/api/auth/platform/role/selectById",
                "POST:/api/auth/platform/role/save", "DELETE:/api/auth/platform/role/delete", "POST:/api/auth/platform/field/appoint",
                "POST:/api/auth/platform/capability/appoint", "GET:/api/auth/platform/field/workspace"));
        return result;
    }

    /**
     * 在业务治理入口重新核对持久成员版本和受保护角色，不信任客户端或旧快照。
     * @return 当前可信操作者
     */
    public UserContext requireSuperAdmin() {
        UserContext actor = SecurityContextHolder.get();
        ThrowUtil.throwIf(actor == null || !"PLATFORM".equals(actor.getAuthDomain())
                        || actor.getTenantId() != null || actor.getOrgId() != null
                        || StringUtil.isBlank(actor.getMemberId()) || actor.getMemberVersion() == null,
                () -> new BusinessException("Platform administrator context is required"));
        PlatformMemberVO member = activeSuperAdmin(actor.getUserId());
        ThrowUtil.throwIf(member == null || !Objects.equals(member.getId(), actor.getMemberId())
                        || !Objects.equals(member.getVersion(), actor.getMemberVersion()),
                () -> new BusinessException("Platform authorization is no longer available"));
        return actor;
    }

    /**
     * 查询平台成员，权限域内重新验证治理身份。
     * @param keyword 查询关键词
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @return 平台成员分页
     */
    public PageInfo<PlatformMemberVO> pageList(String keyword, int pageNum, int pageSize) {
        requirePermission("platformMember:view", null);
        ThrowUtil.throwIf(pageNum < 1 || pageSize < 1 || pageSize > 100,
                () -> new BusinessException("Invalid pagination"));
        return PageMethod.startPage(pageNum, pageSize).doSelectPageInfo(() -> memberDao.selectMembers(keyword));
    }

    /**
     * 显式任命另一已有账号为超管，不创建账号或恢复历史成员。
     * @param username 目标账号
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void appointSuperAdmin(String username) {
        requireSuperAdminForWrite();
        var role = memberDao.lockSuperAdminRole();
        ThrowUtil.throwIfNull(role, () -> new BusinessException("Protected platform role is unavailable"));
        UserContext actor = requireSuperAdmin();
        String now = DateUtil.nowTime();
        String userId = userDao.selectInvitableUserId(username, now);
        ThrowUtil.throwIf(StringUtil.isBlank(userId) || Objects.equals(userId, actor.getUserId()),
                () -> new BusinessException("Target account is unavailable"));
        ThrowUtil.throwIf(memberDao.lockMember(userId) != null,
                () -> new BusinessException("Platform membership already exists; use status management"));

        ThrowUtil.throwIf(memberDao.insertMember(UniqueIdFacade.generateUuid(), userId, actor.getUserId(), now) != 1
                        || memberDao.assignSuperAdmin(UniqueIdFacade.generateUuid(), role.getRoleId(),
                        userId, actor.getUserId(), now) != 1,
                () -> new BusinessException("Platform appointment failed"));
        log.info("Platform super administrator appointed, userId={}, actorId={}", userId, actor.getUserId());
    }

    /**
     * 停用或恢复平台成员。禁止自我停用及移除最后有效超管。
     * @param userId 目标账号ID
     * @param version 成员版本
     * @param enabled 是否启用
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void changeStatus(String userId, Long version, boolean enabled) {
        requireSuperAdminForWrite();
        ThrowUtil.throwIfNull(memberDao.lockSuperAdminRole(),
                () -> new BusinessException("Protected platform role is unavailable"));
        UserContext actor = requireSuperAdmin();
        ThrowUtil.throwIf(Objects.equals(actor.getUserId(), userId),
                () -> new BusinessException("Cannot change your own platform membership"));
        PlatformMemberVO member = memberDao.lockMember(userId);
        ThrowUtil.throwIf(member == null || !Objects.equals(version, member.getVersion()),
                () -> new BusinessException("Platform membership changed, refresh and retry"));
        String now = DateUtil.nowTime();
        if (!enabled && activeSuperAdmin(userId) != null) {
            ThrowUtil.throwIf(memberDao.countEnabledSuperAdmins(now) <= 1,
                    () -> new BusinessException("The last platform administrator cannot be disabled"));
        }

        String status = enabled ? "ENABLE" : "DISABLE";
        // 签发与状态变更共享平台角色锁；写入前删除就绪键，回滚时保持拒绝直到重新认证。
        Boolean invalidated = redisTemplate.delete(SaTokenConstant.platformContextCacheKey(userId, member.getId()));
        ThrowUtil.throwIfNull(invalidated, () -> new BusinessException("Platform authorization store is unavailable"));
        ThrowUtil.throwIf(memberDao.updateStatus(member.getId(), version, status, actor.getUserId(), now) != 1,
                () -> new BusinessException("Platform membership changed, refresh and retry"));
        log.info("Platform membership status changed, userId={}, status={}, actorId={}", userId, status, actor.getUserId());
    }
}
