package com.peach.auth.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.auth.dao.AuthorizationDao;
import com.peach.auth.dao.RolePolicyDao;
import com.peach.auth.dao.RoleWorkspaceDao;
import com.peach.auth.dto.RoleAssignmentDTO;
import com.peach.auth.dto.PrivilegedGrantDTO;
import com.peach.auth.dto.RoleDataPolicyDTO;
import com.peach.auth.dto.RoleFieldPolicyDTO;
import com.peach.auth.dto.RolePolicyCommandDTO;
import com.peach.auth.service.support.AdminScope;
import com.peach.auth.service.support.AuthLogSupport;
import com.peach.auth.service.support.AuthorizationBusinessRegistry;
import com.peach.auth.service.support.AuthorizationChangeService;
import com.peach.auth.service.support.SecurityAuditService;
import com.peach.auth.vo.RolePolicyWorkspaceVO;
import com.peach.auth.vo.RoleVO;
import com.peach.auth.vo.ResourceVO;
import com.peach.auth.entity.AuthFunctionDO;
import com.peach.auth.entity.AuthResourceDO;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.satoken.context.UserContext;
import com.peach.satoken.data.AuthorizationPath;
import com.peach.satoken.data.FieldGrant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 角色分配、数据范围与字段许可原子维护；敏感任命和普通委派分别校验。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class RolePolicyService {
    private final RolePolicyDao dao;
    private final RoleWorkspaceDao workspaceDao;
    private final AuthorizationDao authorizationDao;
    private final AuthorizationBusinessRegistry registry;
    private final DataAuthorizationService authorization;
    private final AuthorizationChangeService changes;
    private final PlatformMemberService platform;
    private final AuthLogSupport audit;
    private final ObjectMapper objectMapper;
    private final SecurityAuditService securityAudit;

    /**
     * 查询角色五区中的分配、数据和字段配置；域与目标租户由服务端验证。
     * @param roleId 角色业务ID
     * @return 当前配置与可选注册目录
     */
    public RolePolicyWorkspaceVO workspace(String roleId) {
        UserContext actor = AdminScope.actor();
        requireManagement(actor);
        RoleVO role = requireRole(dao.role(roleId), actor);
        RolePolicyWorkspaceVO result = new RolePolicyWorkspaceVO();
        result.setRole(role);
        result.setAssignments(dao.assignments(roleId));
        result.setDataPolicies(dao.dataPolicies(roleId));
        result.setFieldPolicies(dao.fieldPolicies(roleId));
        result.setOperations(registry.operations());
        Map<String, Set<String>> fields = new LinkedHashMap<>();
        registry.operations().keySet().forEach(business -> fields.put(business, registry.fields(business)));
        result.setFields(fields);
        return result;
    }

    /** 平台只读取待任命角色的授权配置，不读取客户业务记录。 */
    public RolePolicyWorkspaceVO appointmentWorkspace(String roleId) {
        platform.requireSuperAdmin();
        RoleVO role = dao.role(roleId);
        ThrowUtil.throwIf(role == null || role.getTenantId() == null,
                () -> new BusinessException("A tenant role is required"));
        RolePolicyWorkspaceVO result = new RolePolicyWorkspaceVO();
        result.setRole(role);
        result.setAssignments(dao.assignments(roleId));
        result.setDataPolicies(dao.dataPolicies(roleId));
        result.setFieldPolicies(dao.fieldPolicies(roleId));
        result.setOperations(registry.operations());
        Map<String, Set<String>> fields = new LinkedHashMap<>();
        registry.operations().keySet().forEach(business -> fields.put(business, registry.fields(business)));
        result.setFields(fields);
        return result;
    }

    /** 独立敏感操作任命仅对已确认成员和明确能力上限生效。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void appointCapabilities(PrivilegedGrantDTO input) {
        UserContext actor = platform.requireSuperAdminForWrite();
        RoleVO initial = dao.role(input.getRoleId());
        ThrowUtil.throwIf(initial == null || initial.getTenantId() == null,
                () -> new BusinessException("A tenant role is required"));
        changes.beginTenantChange(initial.getTenantId());
        RoleVO role = dao.lockRole(input.getRoleId());
        requireVersion(role, input.getVersion());
        requireMutable(role);
        requireFutureEnd(input.getEndTime());
        List<RoleAssignmentDTO> recipients = dao.assignments(role.getRoleId());
        ThrowUtil.throwIf(recipients.isEmpty() || recipients.stream().anyMatch(recipient ->
                        actor.getUserId().equals(recipient.getUserId())
                        || dao.activeMember(role.getTenantId(), recipient.getUserId()) != 1),
                () -> new BusinessException("Confirmed active recipients other than the operator are required"));
        List<ResourceVO> resources = dao.privilegedResources(role.getTenantId(), input.getResourceIds());
        ThrowUtil.throwIf(resources.size() != input.getResourceIds().size()
                        || input.getResourceIds().stream().distinct().count() != input.getResourceIds().size(),
                () -> new BusinessException("Sensitive resources must be distinct and explicitly entitled"));
        for (ResourceVO resource : resources) {
            grantOperation(role, resource, input.getEndTime(), false, actor.getUserId());
        }
        advance(role, actor.getUserId(), DateUtil.nowTime());
        securityAudit.record("PRIVILEGED_APPOINTMENT", role.getTenantId(), role.getRoleId(), List.of(), input.getAuthorizationReference());
    }

    /**
     * 一事务替换完整数据和字段配置，不能只提交可见筛选子集。
     * @param input 完整配置与持久版本
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void savePolicies(RolePolicyCommandDTO input) {
        UserContext actor = AdminScope.actor();
        changes.beginTenantChange(actor.getTenantId());
        requireManagement(actor);
        RoleVO role = requireRole(dao.lockRole(input.getRoleId()), actor);
        requireVersion(role, input.getVersion());
        requireMutable(role);
        ThrowUtil.throwIf(input.getDataPolicies() == null || input.getFieldPolicies() == null,
                () -> new BusinessException("Complete data and field policy lists are required"));
        ThrowUtil.throwIf(dao.actorAssigned(role.getRoleId(), actor.getUserId()) > 0,
                () -> new BusinessException("Cannot change policies of your assigned role"));
        validatePolicies(role, input, actor, false);
        persistPolicies(role, input, actor.getUserId());
    }

    /**
     * 平台专用初次敏感任命，只为已确认的租户成员角色登记，不授予平台业务读取权。
     * @param input 租户确认依据、目标角色、限定字段及到期时间
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void appointFields(RolePolicyCommandDTO input) {
        UserContext actor = platform.requireSuperAdminForWrite();
        RoleVO initial = dao.role(input.getRoleId());
        ThrowUtil.throwIf(initial == null || initial.getTenantId() == null,
                () -> new BusinessException("A tenant role is required"));
        changes.beginTenantChange(initial.getTenantId());
        RoleVO role = dao.lockRole(initial.getRoleId());
        requireVersion(role, input.getVersion());
        requireMutable(role);
        ThrowUtil.throwIf(input.getAuthorizationReference() == null || input.getAuthorizationReference().isBlank()
                        || input.getDataPolicies() == null || input.getFieldPolicies() == null || input.getFieldPolicies().isEmpty()
                        || dao.assignments(role.getRoleId()).isEmpty()
                        || dao.actorAssigned(role.getRoleId(), actor.getUserId()) > 0,
                () -> new BusinessException("Confirmed tenant recipients and an authorization reference are required"));
        validatePolicies(role, input, actor, true);
        grantAppointmentOperations(role, input, actor.getUserId());
        persistPolicies(role, input, actor.getUserId());
        securityAudit.record("FIELD_APPOINTMENT", role.getTenantId(), role.getRoleId(),
                input.getFieldPolicies().stream().map(RoleFieldPolicyDTO::getFieldCode).distinct().toList(),
                input.getAuthorizationReference());
    }

    /**
     * 角色分配与范围独立于机构归属维护，禁止借分配敏感角色间接自我提权。
     * @param input 完整分配集合
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void saveAssignments(RolePolicyCommandDTO input) {
        UserContext actor = AdminScope.actor();
        changes.beginTenantChange(actor.getTenantId());
        requireManagement(actor);
        RoleVO role = requireRole(dao.lockRole(input.getRoleId()), actor);
        requireMutable(role);
        requireVersion(role, input.getVersion());
        ThrowUtil.throwIf(input.getAssignments() == null,
                () -> new BusinessException("A complete assignment list is required"));
        boolean tenantAdmin = workspaceDao.hasTenantAdmin(actor) > 0;
        Set<String> distinct = new HashSet<>();
        List<RoleFieldPolicyDTO> fieldPolicies = dao.fieldPolicies(role.getRoleId());
        ThrowUtil.throwIf(fieldPolicies.isEmpty() && dao.privilegedGrantCount(role.getRoleId()) > 0,
                () -> new BusinessException("Sensitive capability recipients require a protected appointment workflow"));
        for (RoleAssignmentDTO row : input.getAssignments()) {
            ThrowUtil.throwIf(!distinct.add(row.getUserId() + ":" + row.getScopeType() + ":" + row.getScopeRef())
                            || dao.activeMember(role.getTenantId(), row.getUserId()) != 1
                            || actor.getUserId().equals(row.getUserId()),
                    () -> new BusinessException("Role recipients must be distinct active members other than yourself"));
            validateAssignment(role, row, actor, tenantAdmin);
            for (RoleFieldPolicyDTO field : fieldPolicies) {
                requireFieldDelegation(role, field, actor, List.of(row));
            }
        }
        String now = DateUtil.nowTime();
        dao.revokeAssignments(role.getRoleId(), actor.getUserId(), now);
        for (RoleAssignmentDTO row : input.getAssignments()) {
            dao.saveAssignment(UniqueIdFacade.generateUuid(), role, row, actor.getUserId(), now);
        }
        advance(role, actor.getUserId(), now);
        audit.recordRoleGrant(role.getTenantId(), role.getOrgId(), role.getRoleCode(),
                "Role scope assignments changed; count=" + input.getAssignments().size());
    }

    /**
     * 逐项校验已注册操作、数据与字段策略、作用域分配及委派边界，不允许普通授权扩大敏感任命。
     * @param role 已验证的目标角色
     * @param input 待保存策略及分配
     * @param actor 当前可信管理主体
     * @param appointment 是否执行受保护敏感任命
     */
    private void validatePolicies(RoleVO role, RolePolicyCommandDTO input, UserContext actor, boolean appointment) {
        Set<String> keys = new HashSet<>();
        boolean tenantAdmin = !appointment && workspaceDao.hasTenantAdmin(actor) > 0;
        for (RoleDataPolicyDTO row : input.getDataPolicies()) {
            registry.resources(row.getBusinessCode(), row.getOperationCode());
            ThrowUtil.throwIf(!keys.add(row.getBusinessCode() + ":" + row.getOperationCode()),
                    () -> new BusinessException("Duplicate data policy"));
            if ("CUSTOM".equals(row.getDataScope())) {
                List<String> ids = row.getOrganizationIds();
                ThrowUtil.throwIf(!"ORG_SET".equals(row.getPolicyCode()) || ids == null || ids.isEmpty()
                                || ids.size() > 100 || ids.stream().distinct().count() != ids.size()
                                || authorizationDao.countOrganizations(role.getTenantId(), ids) != ids.size(),
                        () -> new BusinessException("Custom policy references are invalid"));
            }
            if (!appointment && !tenantAdmin) {
                ThrowUtil.throwIf(!"ORG".equals(row.getDataScope()) || !Objects.equals(role.getOrgId(), actor.getOrgId()),
                        () -> new BusinessException("Extended data scope requires tenant-wide delegation"));
                boolean allowed = authorization.authorize(row.getBusinessCode(), row.getOperationCode()).paths().stream()
                        .anyMatch(path -> path.delegable() && "ORG".equals(path.scopeType())
                                && Objects.equals(path.scopeRef(), role.getOrgId())
                                && Set.of("ORG", "TENANT_ALL").contains(path.dataScope()));
                ThrowUtil.throwIf(!allowed, () -> new BusinessException("Data scope delegation is missing"));
            }
        }
        keys.clear();
        List<RoleAssignmentDTO> recipients = dao.assignments(role.getRoleId());
        for (RoleFieldPolicyDTO row : input.getFieldPolicies()) {
            registry.resources(row.getBusinessCode(), row.getOperationCode());
            ThrowUtil.throwIf(!registry.fields(row.getBusinessCode()).contains(row.getFieldCode())
                            || !keys.add(row.getBusinessCode() + ":" + row.getOperationCode() + ":" + row.getFieldCode())
                            || dao.fieldEntitled(role.getTenantId(), row.getBusinessCode(), row.getFieldCode()) != 1,
                    () -> new BusinessException("Field is not registered or not entitled"));
            if ("FULL".equals(row.getViewMode()) || row.isEditable() || row.isCanDelegate()) {
                requireFutureEnd(row.getEndTime());
            }
            if (!appointment) {
                requireFieldDelegation(role, row, actor, recipients);
            }
        }
    }

    /**
     * 核对每个目标分配均存在允许操作及充分字段转授能力的完整授权路径。
     * @param role 目标角色
     * @param target 待授予字段策略
     * @param actor 当前可信主体
     * @param recipients 目标角色分配集合
     */
    private void requireFieldDelegation(RoleVO role, RoleFieldPolicyDTO target, UserContext actor,
                                       List<RoleAssignmentDTO> recipients) {
        if ("DENY".equals(target.getViewMode()) && !target.isEditable() && !target.isCanDelegate()) {
            return;
        }
        List<AuthorizationPath> paths = authorization.authorize(target.getBusinessCode(), target.getOperationCode()).paths();
        boolean covered = paths.stream().anyMatch(path -> path.delegable()
                && (path.expiresAt() == null || (target.getEndTime() != null && target.getEndTime().compareTo(path.expiresAt()) <= 0))
                && path.fields().stream().anyMatch(field -> sufficient(field, target))
                && recipients.stream().allMatch(recipient -> covers(path, recipient)
                    && (path.expiresAt() == null || (recipient.getEndTime() != null && recipient.getEndTime().compareTo(path.expiresAt()) <= 0)
                        || path.expiresAt().startsWith("9999-"))));
        ThrowUtil.throwIf(!covered || recipients.stream().anyMatch(row -> actor.getUserId().equals(row.getUserId())),
                () -> new BusinessException("Complete field delegation and recipient scope are required"));
    }

    /**
     * 比较同字段的转授许可、查看级别、编辑能力和有效期，目标不得超出来源。
     * @param source 现有字段许可
     * @param target 拟授予字段策略
     * @return 来源是否足以授予目标字段能力
     */
    private static boolean sufficient(FieldGrant source, RoleFieldPolicyDTO target) {
        int sourceRank = "FULL".equals(source.viewMode()) ? 2 : "MASK".equals(source.viewMode()) ? 1 : 0;
        int targetRank = "FULL".equals(target.getViewMode()) ? 2 : "MASK".equals(target.getViewMode()) ? 1 : 0;
        return source.fieldCode().equals(target.getFieldCode()) && source.delegable() && sourceRank >= targetRank
                && (!target.isEditable() || source.editable())
                && (source.endTime() == null || (target.getEndTime() != null && target.getEndTime().compareTo(source.endTime()) <= 0));
    }

    /**
     * 判断来源角色的数据范围及分配作用域能否覆盖目标分配。
     * @param path 来源完整授权路径
     * @param target 拟登记的角色作用域分配
     * @return 目标作用域是否被来源路径覆盖
     */
    private static boolean covers(AuthorizationPath path, RoleAssignmentDTO target) {
        if (!"TENANT_ALL".equals(path.dataScope())) {
            return "ORG".equals(path.scopeType()) && "ORG".equals(target.getScopeType())
                    && Objects.equals(path.scopeRef(), target.getScopeRef()) && "ORG".equals(path.dataScope());
        }
        return "TENANT".equals(path.scopeType()) || (path.scopeType().equals(target.getScopeType())
                && Objects.equals(path.scopeRef(), target.getScopeRef()));
    }

    /**
     * 校验目标分配的真实租户、组织模式及可管理成员范围。
     * @param role 目标角色
     * @param row 拟保存的作用域分配
     * @param actor 当前可信主体
     * @param tenantAdmin 是否具备租户管理员路径
     */
    private void validateAssignment(RoleVO role, RoleAssignmentDTO row, UserContext actor, boolean tenantAdmin) {
        String mode = dao.organizationMode(role.getTenantId());
        boolean tenant = "TENANT".equals(row.getScopeType());
        ThrowUtil.throwIf(tenant ? !role.getTenantId().equals(row.getScopeRef())
                        : "NONE".equals(mode) || dao.organizationPath(role.getTenantId(), row.getScopeRef()) == null,
                () -> new BusinessException("Assignment scope is outside the tenant"));
        ThrowUtil.throwIf(!"TENANT".equals(role.getRoleScope()) && !Objects.equals(role.getRoleScope(), row.getScopeType()),
                () -> new BusinessException("Assignment exceeds the role scope"));
        ThrowUtil.throwIf(!tenantAdmin && (!"ORG".equals(row.getScopeType())
                        || !Objects.equals(actor.getOrgId(), row.getScopeRef())),
                () -> new BusinessException("Assignment scope exceeds delegation authority"));
        parseTime(row.getStartTime());
        parseTime(row.getEndTime());
        ThrowUtil.throwIf(row.getStartTime() != null && row.getEndTime() != null
                        && row.getStartTime().compareTo(row.getEndTime()) >= 0,
                () -> new BusinessException("Assignment validity interval is invalid"));
    }

    /**
     * 在当前角色授权变更事务中撤销旧策略并保存已校验的显式配置。
     * @param role 已锁定目标角色
     * @param input 已校验策略命令
     * @param actorId 操作者业务ID
     */
    private void persistPolicies(RoleVO role, RolePolicyCommandDTO input, String actorId) {
        String now = DateUtil.nowTime();
        dao.revokePolicies(role.getRoleId(), actorId, now);
        dao.revokeFieldPolicies(role.getRoleId(), actorId, now);
        for (RoleDataPolicyDTO row : input.getDataPolicies()) {
            String config = null;
            if ("CUSTOM".equals(row.getDataScope())) {
                try {
                    config = objectMapper.writeValueAsString(row.getOrganizationIds());
                } catch (Exception ex) {
                    throw new BusinessException("Custom policy serialization failed");
                }
            }
            dao.saveData(UniqueIdFacade.generateUuid(), role.getRoleId(), row, config, actorId, now);
        }
        for (RoleFieldPolicyDTO row : input.getFieldPolicies()) {
            dao.saveField(UniqueIdFacade.generateUuid(), role.getRoleId(), row, actorId, now);
        }
        advance(role, actorId, now);
        audit.recordRoleGrant(role.getTenantId(), role.getOrgId(), role.getRoleCode(),
                "Role data and field policies changed; dataCount=" + input.getDataPolicies().size()
                        + "; fieldCount=" + input.getFieldPolicies().size());
    }

    /** 初次敏感任命显式登记对应操作路径，字段表本身不会产生API使用权。 */
    private void grantAppointmentOperations(RoleVO role, RolePolicyCommandDTO input, String actorId) {
        String now = DateUtil.nowTime();
        Set<String> functions = new HashSet<>();
        Set<String> resources = new HashSet<>();
        for (RoleFieldPolicyDTO field : input.getFieldPolicies()) {
            List<ResourceVO> definitions = dao.operationResources(role.getTenantId(),
                    registry.resources(field.getBusinessCode(), field.getOperationCode()));
            ThrowUtil.throwIf(definitions.isEmpty(),
                    () -> new BusinessException("The appointed operation has not been entitled to this tenant"));
            for (ResourceVO resource : definitions) {
                if (functions.add(resource.getFuncId())) {
                    AuthFunctionDO function = new AuthFunctionDO();
                    function.setId(UniqueIdFacade.generateUuid());
                    function.setTenantId(role.getTenantId());
                    function.setOrgId(role.getOrgId());
                    function.setPartyCode(role.getRoleCode());
                    function.setRoleId(role.getRoleId());
                    function.setFuncId(resource.getFuncId());
                    function.setFuncCode(resource.getFuncCode());
                    function.setCanDelegate(field.isCanDelegate() ? 1 : 0);
                    function.setEndTime(field.getEndTime());
                    function.fillCreateTime(actorId);
                    workspaceDao.insertFunction(function);
                }
                if (resources.add(resource.getResourceId())) {
                    AuthResourceDO grant = new AuthResourceDO();
                    grant.setResourceId(UniqueIdFacade.generateUuid());
                    grant.setTenantId(role.getTenantId());
                    grant.setOrgId(role.getOrgId());
                    grant.setPartyCode(role.getRoleCode());
                    grant.setRoleId(role.getRoleId());
                    grant.setFuncId(resource.getFuncId());
                    grant.setDefinitionResourceId(resource.getResourceId());
                    grant.setFuncCode(resource.getFuncCode());
                    grant.setOpType("API");
                    grant.setResourceCode(resource.getResourceCode());
                    grant.setResourceName(resource.getResourceName());
                    grant.setCanDelegate(field.isCanDelegate() ? 1 : 0);
                    grant.setEndTime(field.getEndTime());
                    grant.fillCreateTime(actorId);
                    workspaceDao.insertResource(grant);
                }
            }
        }
    }

    /**
     * 在稳定角色功能授权路径上登记明确的操作资源许可及有效期。
     * @param role 目标稳定角色
     * @param resource 已开通的操作资源
     * @param endTime 许可截止时间
     * @param delegable 是否允许转授
     * @param actorId 操作者业务ID
     */
    private void grantOperation(RoleVO role, ResourceVO resource, String endTime, boolean delegable, String actorId) {
        AuthFunctionDO function = new AuthFunctionDO();
        function.setId(UniqueIdFacade.generateUuid());
        function.setTenantId(role.getTenantId());
        function.setOrgId(role.getOrgId());
        function.setPartyCode(role.getRoleCode());
        function.setRoleId(role.getRoleId());
        function.setFuncId(resource.getFuncId());
        function.setFuncCode(resource.getFuncCode());
        function.setCanDelegate(delegable ? 1 : 0);
        function.setEndTime(endTime);
        function.fillCreateTime(actorId);
        workspaceDao.insertFunction(function);
        AuthResourceDO grant = new AuthResourceDO();
        grant.setResourceId(UniqueIdFacade.generateUuid());
        grant.setTenantId(role.getTenantId());
        grant.setOrgId(role.getOrgId());
        grant.setPartyCode(role.getRoleCode());
        grant.setRoleId(role.getRoleId());
        grant.setFuncId(resource.getFuncId());
        grant.setDefinitionResourceId(resource.getResourceId());
        grant.setFuncCode(resource.getFuncCode());
        grant.setOpType(resource.getResourceType());
        grant.setResourceCode(resource.getResourceCode());
        grant.setResourceName(resource.getResourceName());
        grant.setCanDelegate(delegable ? 1 : 0);
        grant.setEndTime(endTime);
        grant.fillCreateTime(actorId);
        workspaceDao.insertResource(grant);
    }

    private void requireManagement(UserContext actor) {
        ThrowUtil.throwIf(workspaceDao.hasPermission(actor, "authorization:update") == 0,
                () -> new BusinessException("Role authorization management is not permitted"));
    }

    /**
     * 核验角色属于当前管理租户及允许的机构范围，不满足时拒绝访问。
     * @param role 待校验目标角色
     * @param actor 当前可信管理主体
     * @return 范围校验通过的角色
     * @throws BusinessException 校验或授权条件不满足
     */
    private RoleVO requireRole(RoleVO role, UserContext actor) {
        ThrowUtil.throwIf(role == null || !Objects.equals(actor.getTenantId(), role.getTenantId())
                        || (workspaceDao.hasTenantAdmin(actor) == 0 && !Objects.equals(actor.getOrgId(), role.getOrgId())),
                () -> new BusinessException("Role is outside the authorized management scope"));
        return role;
    }

    private static void requireMutable(RoleVO role) {
        ThrowUtil.throwIf(!"CUSTOM".equals(role.getRoleType()),
                () -> new BusinessException("Protected built-in roles cannot be changed through this workflow"));
    }

    private static void requireVersion(RoleVO role, Long version) {
        ThrowUtil.throwIf(role == null || !Objects.equals(role.getVersion(), version),
                () -> new BusinessException("Role changed, refresh and retry"));
    }

    private void advance(RoleVO role, String actor, String now) {
        ThrowUtil.throwIf(dao.advanceVersion(role.getRoleId(), role.getVersion(), actor, now) != 1,
                () -> new BusinessException("Role changed, refresh and retry"));
    }

    /**
     * 校验敏感许可必须有格式合法且严格晚于当前时间的到期时间。
     * @param value 待校验的到期时间
     */
    private static void requireFutureEnd(String value) {
        parseTime(value);
        ThrowUtil.throwIf(value == null || value.compareTo(DateUtil.nowTime()) <= 0,
                () -> new BusinessException("Sensitive permissions require a future expiry"));
    }

    /**
     * 允许空截止时间；非空值必须按严格业务时间格式解析。
     * @param value 待校验的业务时间
     */
    private static void parseTime(String value) {
        if (value == null) {
            return;
        }
        try {
            LocalDateTime.parse(value, DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")
                    .withResolverStyle(ResolverStyle.STRICT));
        } catch (DateTimeParseException ex) {
            throw new BusinessException("Invalid business time");
        }
    }
}
