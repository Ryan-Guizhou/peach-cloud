package com.peach.auth.service.impl;

import com.peach.auth.dao.FunctionDao;
import com.peach.auth.dao.ResourceDao;
import com.peach.auth.dao.RoleDao;
import com.peach.auth.dao.RoleWorkspaceDao;
import com.peach.auth.dto.RoleWorkspaceDTO;
import com.peach.auth.entity.AuthFunctionDO;
import com.peach.auth.entity.AuthPartyDO;
import com.peach.auth.entity.AuthResourceDO;
import com.peach.auth.entity.FunctionDO;
import com.peach.auth.qo.FunctionQO;
import com.peach.auth.qo.ResourceQO;
import com.peach.auth.service.support.AdminScope;
import com.peach.auth.service.support.AuthLogSupport;
import com.peach.auth.service.support.LoginPermissionCacheRefresher;
import com.peach.auth.service.support.UserSensitiveFieldSupport;
import com.peach.auth.vo.AuthResourceVO;
import com.peach.auth.vo.FunctionVO;
import com.peach.auth.vo.ResourceVO;
import com.peach.auth.vo.RoleCalibrationVO;
import com.peach.auth.vo.RoleMembersVO;
import com.peach.auth.vo.RoleVO;
import com.peach.auth.vo.RoleWorkspaceVO;
import com.peach.auth.vo.UserVO;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.StringUtil;
import com.peach.common.util.ThrowUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 角色工作区：限定当前上下文，原子保存功能和资源授权，校准只返回待清理差异。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 21:00
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class RoleWorkspaceService {

    private final RoleDao roleDao;
    private final RoleWorkspaceDao dao;
    private final FunctionDao functionDao;
    private final ResourceDao resourceDao;
    private final LoginPermissionCacheRefresher refresher;
    private final AuthLogSupport audit;

    /** 完整快照，不将界面筛选后的子集作为全量授权事实。 */
    public RoleWorkspaceVO get(String id) {
        permission("role:view");
        return snapshot(role(id));
    }

    /**
     * 读取当前范围内的角色成员及修订号，避免旧成员列表覆盖后续授权变更。
     * @param id 角色 ID
     * @return 可选择用户、已绑定账号和成员修订号
     */
    public RoleMembersVO members(String id) {
        permission("authorization:update");
        RoleVO role = role(id);
        RoleMembersVO result = new RoleMembersVO();
        List<UserVO> users = dao.users(role);
        users.forEach(UserSensitiveFieldSupport::decryptAndMaskUserFields);
        result.setUsers(users);
        result.setUserCodes(dao.memberCodes(role));
        result.setRevision(memberRevision(role, result.getUserCodes()));
        return result;
    }

    /** 两类授权在同一事务更新；修订号不匹配时拒绝覆盖，缓存仅在提交后刷新。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void saveGrants(RoleWorkspaceDTO input) {
        lockTenantAuthority();
        permission("authorization:update");
        RoleVO role = locked(input.getRoleId());
        Set<String> functions = required(input.getFuncCodes());
        Set<String> resources = required(input.getResourceKeys());

        for (String code : functions.stream().sorted().toList()) {
            FunctionDO definition = new FunctionDO();
            definition.setTenantId(role.getTenantId());
            definition.setFuncCode(code);
            functionDao.lockByCode(definition);
        }

        RoleWorkspaceVO current = snapshot(role);
        revision(input.getRevision(), current.getRevision());
        Set<String> existingFunctions = new HashSet<>(current.getFuncCodes());
        Set<String> existingResources = current.getResourceGrants().stream()
                .map(item -> key(item.getFuncCode(), item.getOpType(), item.getResourceCode()))
                .collect(Collectors.toSet());

        if (existingFunctions.equals(functions) && existingResources.equals(resources)) {
            return;
        }

        requireOrdinaryRole(role);
        Set<String> addedFunctions = new HashSet<>(functions);
        addedFunctions.removeAll(existingFunctions);
        Set<String> addedResources = new HashSet<>(resources);
        addedResources.removeAll(existingResources);
        Set<String> activeFunctions = new HashSet<>(dao.activeFunctionCodes(role));
        Set<String> retainedFunctions = new HashSet<>(functions);
        retainedFunctions.retainAll(existingFunctions);
        ThrowUtil.throwIf(!activeFunctions.containsAll(retainedFunctions),
                () -> new BusinessException("Disabled grants must not be implicitly re-enabled"));

        if (!addedFunctions.isEmpty() || !addedResources.isEmpty()) {
            requireDelegationTarget(role);
            checkDelegation(addedFunctions, addedResources);
        }

        Map<String, FunctionVO> available = current.getFunctions().stream()
                .filter(item -> !Integer.valueOf(1).equals(item.getIsDisable()))
                .collect(Collectors.toMap(FunctionVO::getFuncCode, Function.identity(), (left, right) -> left));
        for (String code : functions) {
            ThrowUtil.throwIf(!available.containsKey(code),
                    () -> new BusinessException("Function is unavailable or not entitled to the current tenant"));
        }

        Map<String, ResourceVO> definitions = current.getResources().stream()
                .collect(Collectors.toMap(
                        item -> key(item.getFuncCode(), item.getResourceType(), item.getResourceCode()),
                        Function.identity(),
                        (left, right) -> left));
        List<AuthResourceDO> granted = new ArrayList<>();

        for (String resourceKey : resources) {
            ResourceVO resource = definitions.get(resourceKey);
            ThrowUtil.throwIfNull(resource,
                    () -> new BusinessException("Resource is unavailable or not entitled to the current tenant"));
            String funcCode = resource.getFuncCode();
            ThrowUtil.throwIf(!functions.contains(funcCode) || !available.containsKey(funcCode),
                    () -> new BusinessException("Resource must belong to a selected entitled function"));

            AuthResourceDO row = new AuthResourceDO();
            row.setResourceId(UniqueIdFacade.generateUuid());
            row.setTenantId(role.getTenantId());
            row.setOrgId(role.getOrgId());
            row.setPartyCode(role.getRoleCode());
            row.setFuncCode(funcCode);
            row.setOpType(resource.getResourceType());
            row.setResourceCode(resource.getResourceCode());
            row.setResourceName(resource.getResourceName());
            row.fillCreateTime(AdminScope.actor().getUserId());
            if (addedResources.contains(resourceKey)) {
                granted.add(row);
            }
        }

        for (AuthResourceVO grant : current.getResourceGrants()) {
            if (!resources.contains(key(grant.getFuncCode(), grant.getOpType(), grant.getResourceCode()))) {
                dao.deleteResource(role, grant);
            }
        }

        for (String code : existingFunctions) {
            if (!functions.contains(code)) {
                dao.deleteFunction(role, code);
            }
        }

        for (String code : addedFunctions) {
            AuthFunctionDO row = new AuthFunctionDO();
            row.setId(UniqueIdFacade.generateUuid());
            row.setTenantId(role.getTenantId());
            row.setOrgId(role.getOrgId());
            row.setPartyCode(role.getRoleCode());
            row.setFuncCode(code);
            row.fillCreateTime(AdminScope.actor().getUserId());
            dao.insertFunction(row);
        }

        for (AuthResourceDO row : granted) {
            dao.insertResource(row);
        }

        if (role.getSkipUrl() != null
                && !role.getSkipUrl().isBlank()
                && dao.menus(role).stream().noneMatch(menu -> role.getSkipUrl().equals(menu.getMenuUrl()))) {
            dao.updateDefault(role, "");
        }

        audit.recordRoleGrant(role.getTenantId(), role.getOrgId(), role.getRoleCode(),
                "角色工作区授权，功能数量：" + functions.size() + "，资源数量：" + resources.size());
        afterCommit(() -> refresher.refreshUsersByRole(role.getTenantId(), role.getOrgId(), role.getRoleCode()));
    }

    /** 只生成差异，不新增授权，不自动写库。 */
    public RoleCalibrationVO calibrate(RoleWorkspaceDTO input) {
        permission("authorization:update");
        RoleWorkspaceVO current = snapshot(role(input.getRoleId()));
        revision(input.getRevision(), current.getRevision());
        Set<String> chosen = required(input.getFuncCodes());
        Set<String> resources = required(input.getResourceKeys());
        Set<String> active = current.getFunctions().stream()
                .filter(item -> !Integer.valueOf(1).equals(item.getIsDisable()))
                .map(FunctionVO::getFuncCode)
                .collect(Collectors.toSet());
        Set<String> allowed = current.getResources().stream()
                .filter(item -> active.contains(item.getFuncCode()) && chosen.contains(item.getFuncCode()))
                .map(item -> key(item.getFuncCode(), item.getResourceType(), item.getResourceCode()))
                .collect(Collectors.toSet());
        RoleCalibrationVO result = new RoleCalibrationVO();
        result.setRemovedFuncCodes(chosen.stream().filter(code -> !active.contains(code)).sorted().toList());
        result.setRemovedResourceKeys(resources.stream().filter(code -> !allowed.contains(code)).sorted().toList());
        return result;
    }

    /** 仅替换本角色的成员，保留用户的其他角色；修订号防止旧成员列表覆盖新变更。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void saveMembers(RoleWorkspaceDTO input) {
        lockTenantAuthority();
        permission("authorization:update");
        RoleVO role = locked(input.getRoleId());
        List<String> old = dao.memberCodes(role);
        revision(input.getRevision(), memberRevision(role, old));
        Set<String> desired = required(input.getUserCodes());
        Set<String> existing = new HashSet<>(old);
        if (existing.equals(desired)) {
            return;
        }

        requireOrdinaryRole(role);
        Set<String> added = new HashSet<>(desired);
        added.removeAll(existing);
        List<UserVO> eligibleUsers = dao.users(role);
        Set<String> allowed = eligibleUsers.stream().map(UserVO::getUserCode).collect(Collectors.toSet());
        ThrowUtil.throwIf(!allowed.containsAll(desired),
                () -> new BusinessException("Members must belong to the current tenant organization"));

        if (!added.isEmpty()) {
            requireDelegationTarget(role);
            ThrowUtil.throwIf(eligibleUsers.stream().anyMatch(user -> added.contains(user.getUserCode())
                            && AdminScope.actor().getUserId().equals(user.getUserId())),
                    () -> new BusinessException("Self-assignment is not allowed"));
            ThrowUtil.throwIf(dao.countDelegableRoleGrants(role) > 0,
                    () -> new BusinessException("Delegation authority requires a dedicated assignment workflow"));
            Set<String> assignedFunctions = new HashSet<>(dao.functions(role));
            ThrowUtil.throwIf(!new HashSet<>(dao.activeFunctionCodes(role)).containsAll(assignedFunctions),
                    () -> new BusinessException("Role has inactive grants"));
            Set<String> assignedResources = dao.resources(role).stream()
                    .map(item -> key(item.getFuncCode(), item.getOpType(), item.getResourceCode()))
                    .collect(Collectors.toSet());
            checkDelegation(assignedFunctions, assignedResources);
        }

        for (String code : existing) {
            if (!desired.contains(code)) {
                dao.deleteMember(role, code);
            }
        }

        for (String code : added) {
            AuthPartyDO row = new AuthPartyDO();
            row.setId(UniqueIdFacade.generateUuid());
            row.setTenantId(role.getTenantId());
            row.setOrgId(role.getOrgId());
            row.setRoleCode(role.getRoleCode());
            row.setRoleType(StringUtil.nvl(role.getRoleType(), "CUSTOM"));
            row.setPartyCode(code);
            row.fillCreateTime(AdminScope.actor().getUserId());
            dao.insertMember(row);
        }

        Set<String> affected = new HashSet<>(old);
        affected.addAll(desired);
        audit.recordRoleGrant(role.getTenantId(), role.getOrgId(), role.getRoleCode(),
                "角色成员维护，用户数量：" + desired.size());
        afterCommit(() -> {
            for (String code : affected) {
                refresher.refreshUserByCode(role.getTenantId(), role.getOrgId(), code);
            }
        });
    }

    /** 默认菜单必须是该角色已保存授权中的可用菜单；空值恢复工作台。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void saveDefault(RoleWorkspaceDTO input) {
        permission("role:update");
        RoleVO role = locked(input.getRoleId());
        RoleWorkspaceVO current = snapshot(role);
        revision(input.getRevision(), current.getRevision());
        String url = StringUtil.getStringValue(input.getSkipUrl());
        ThrowUtil.throwIf(!url.isBlank()
                        && (!url.startsWith("/")
                        || url.startsWith("//")
                        || current.getMenus().stream().noneMatch(menu -> url.equals(menu.getMenuUrl()))),
                () -> new BusinessException("Default menu must come from menus granted to this role"));
        dao.updateDefault(role, url);
    }

    /**
     * 按已验证范围的角色组装完整授权快照，并由稳定排序内容生成修订号。
     * @param role 已验证范围的角色
     * @return 功能、资源、菜单和修订号的完整快照
     */
    private RoleWorkspaceVO snapshot(RoleVO role) {
        RoleWorkspaceVO result = new RoleWorkspaceVO();
        result.setRole(role);
        FunctionQO functions = new FunctionQO();
        functions.setTenantId(role.getTenantId());
        ResourceQO resources = new ResourceQO();
        resources.setTenantId(role.getTenantId());
        Set<String> entitledFunctions = new HashSet<>(dao.entitledFunctionCodes(role.getTenantId()));
        Set<String> entitledResources = new HashSet<>(dao.entitledResourceIds(role.getTenantId()));
        List<FunctionVO> visibleFunctions = new ArrayList<>(functionDao.selectByQO(functions).stream()
                .filter(item -> entitledFunctions.contains(item.getFuncCode())).toList());
        List<ResourceVO> visibleResources = new ArrayList<>(resourceDao.selectByQO(resources).stream()
                .filter(item -> entitledResources.contains(item.getResourceId())
                        && entitledFunctions.contains(item.getFuncCode())).toList());
        var visibleMenus = new ArrayList<>(dao.menus(role));
        if ("SYSTEM".equals(role.getRoleType()) && "TENANT".equals(role.getRoleScope())
                && "TENANT_ADMIN".equals(role.getRoleCode())) {
            // 稳定定义仅在受保护的系统角色只读工作区展示，不进入普通角色的编码授权入口。
            visibleFunctions.addAll(dao.selectStableFunctions(role));
            visibleResources.addAll(dao.selectStableResources(role));
            visibleMenus.addAll(dao.selectStableMenus(role));
        }

        result.setFunctions(visibleFunctions);
        result.setResources(visibleResources);
        result.setFuncCodes(dao.functions(role));
        result.setResourceGrants(dao.resources(role));
        result.setMenus(visibleMenus);
        result.setRevision(digest(part(result.getFuncCodes().stream().sorted().map(RoleWorkspaceService::part).collect(Collectors.joining()))
                + part(result.getResourceGrants().stream()
                .map(item -> key(item.getFuncCode(), item.getOpType(), item.getResourceCode()))
                .sorted()
                .map(RoleWorkspaceService::part)
                .collect(Collectors.joining()))
                + part(role.getSkipUrl())));
        return result;
    }

    /**
     * 读取未删除且属于当前租户机构的角色，不可访问时统一抛业务异常。
     * @param id 角色 ID
     * @return 当前操作者可访问的角色
     */
    private RoleVO role(String id) {
        RoleVO row = roleDao.selectById(id);
        var actor = AdminScope.actor();
        ThrowUtil.throwIf(row == null
                        || Integer.valueOf(1).equals(row.getIsDelete())
                        || !Objects.equals(row.getTenantId(), actor.getTenantId())
                        || !Objects.equals(row.getOrgId(), actor.getOrgId()),
                () -> new BusinessException("Role does not exist or is not accessible"));
        return row;
    }

    /**
     * 在当前事务中锁定允许访问的角色；不存在或范围不符时拒绝写入。
     * @param id 角色 ID
     * @return 已锁定的角色
     */
    private RoleVO locked(String id) {
        RoleVO row = dao.lockRole(id, AdminScope.actor());
        ThrowUtil.throwIfNull(row,
                () -> new BusinessException("Role does not exist or is not accessible"));
        return row;
    }

    /**
     * 当前兼容阶段仅维护普通机构角色；保护内置管理员及其他扩大范围分配。
     * @param role 已锁定角色
     */
    private void requireOrdinaryRole(RoleVO role) {
        ThrowUtil.throwIf(!"CUSTOM".equals(role.getRoleType()) || !"ORG".equals(role.getRoleScope()),
                () -> new BusinessException("Built-in and extended-scope roles require a dedicated administration workflow"));
    }

    /**
     * 禁止扩大自己的角色，也不把尚未完成策略比较的角色授权作为普通机构授权。
     * @param role 已锁定目标角色
     */
    private void requireDelegationTarget(RoleVO role) {
        ThrowUtil.throwIf(dao.actorAssigned(role, AdminScope.actor().getUserId()) > 0,
                () -> new BusinessException("Increasing permissions of an assigned role is not allowed"));
        ThrowUtil.throwIf(dao.countExtendedPolicies(role) > 0,
                () -> new BusinessException("Extended data and field policies require explicit scope comparison"));
    }

    /**
     * 对每项新增许可查询操作者同机构的显式转授权路径；开通和使用权限不能替代转授。
     * @param functions 待增加的功能
     * @param resources 待增加的资源
     */
    private void checkDelegation(Set<String> functions, Set<String> resources) {
        var actor = AdminScope.actor();
        ThrowUtil.throwIf(!functions.isEmpty() && !new HashSet<>(dao.delegableFunctionCodes(actor)).containsAll(functions),
                () -> new BusinessException("Function delegation permission is missing"));
        if (!resources.isEmpty()) {
            Set<String> allowed = dao.delegableResources(actor).stream()
                    .map(item -> key(item.getFuncCode(), item.getOpType(), item.getResourceCode()))
                    .collect(Collectors.toSet());
            ThrowUtil.throwIf(!allowed.containsAll(resources),
                    () -> new BusinessException("Resource delegation permission is missing"));
        }
    }

    private void lockTenantAuthority() {
        ThrowUtil.throwIfNull(dao.lockTenantAuthority(AdminScope.actor().getTenantId()),
                () -> new BusinessException("Current tenant is unavailable"));
    }

    private void permission(String value) {
        ThrowUtil.throwIf(dao.hasPermission(AdminScope.actor(), value) == 0,
                () -> new BusinessException("No permission to maintain roles"));
    }

    /**
     * 校验完整列表已提交并去重，保留空列表以表达显式清空授权或成员。
     * @param values 本次提交的完整列表
     * @return 保持输入顺序的去重集合
     */
    private static Set<String> required(List<String> values) {
        ThrowUtil.throwIfNull(values,
                () -> new BusinessException("A complete grant or member list is required"));
        return new LinkedHashSet<>(values);
    }

    private static void revision(String supplied, String actual) {
        ThrowUtil.throwIf(!Objects.equals(supplied, actual),
                () -> new BusinessException("Role grants have changed, refresh and retry"));
    }

    private static String memberRevision(RoleVO role, List<String> users) {
        return digest(part(role.getRoleId()) + users.stream().sorted().map(RoleWorkspaceService::part).collect(Collectors.joining()));
    }

    /** 长度前缀身份编码，与前端一致，避免分隔符出现在资源编码时发生碰撞。 */
    public static String key(String function, String type, String code) {
        return part(function) + part(type) + part(code);
    }

    private static String part(String value) {
        String text = StringUtil.getStringValue(value);
        return text.length() + ":" + text;
    }

    /**
     * 对已规范编码的快照生成 SHA-256 修订号；算法不可用时明确失败。
     * @param value 已稳定排序及长度编码的快照
     * @return 十六进制修订号
     */
    private static String digest(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    /**
     * 事务提交后刷新权限缓存；提交后刷新失败仅记录类型，非事务调用立即刷新。
     * @param refresh 本次授权变更对应的缓存刷新操作
     */
    private static void afterCommit(Runnable refresh) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    try {
                        refresh.run();
                    } catch (RuntimeException ex) {
                        log.error("Role permission cache refresh failed after commit, errorType={}",
                                ex.getClass().getSimpleName());
                    }
                }
            });
            return;
        }
        refresh.run();
    }
}
