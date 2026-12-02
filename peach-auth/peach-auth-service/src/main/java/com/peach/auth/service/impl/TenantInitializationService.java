package com.peach.auth.service.impl;

import com.peach.auth.dao.OrganizationDao;
import com.peach.auth.service.support.TenantModuleReadiness;
import com.peach.auth.dao.RoleDao;
import com.peach.auth.dao.TenantDao;
import com.peach.auth.dao.TenantInitTaskDao;
import com.peach.auth.entity.OrganizationDO;
import com.peach.auth.entity.RoleDO;
import com.peach.auth.vo.OrganizationVO;
import com.peach.auth.vo.TenantInitTaskVO;
import com.peach.auth.vo.TenantVO;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.common.util.StringUtil;
import com.peach.common.util.ThrowUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

/**
 * 持久化租户初始化步骤；本地根机构、内置角色与任务成功记录原子提交。
 * 其余步骤只有对应的真实处理器完成并写入成功后才可进入激活。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 17:00
 */
@Indexed
@Service
@RequiredArgsConstructor
public class TenantInitializationService {

    /** 固定步骤顺序，由服务端定义，不能由创建请求修改。 */
    private static final List<Step> STEPS = List.of(
            new Step("AUTH_ROOT", "初始化根机构"),
            new Step("AUTH_ROLE", "初始化内置角色"),
            new Step("AUTH_OWNER", "管理员邀请与激活"),
            new Step("ENTITLEMENT", "校验租户能力开通"),
            new Step("SETTING", "初始化基础配置"),
            new Step("CODE_RULE", "初始化发号规则"),
            new Step("MODULE_CHECK", "检查模块就绪状态"),
            new Step("ACTIVATE", "激活租户")
    );

    /** 本地初始化事务的预期最长租约。 */
    private static final int LEASE_SECONDS = 60;

    private final TenantDao tenantDao;

    private final OrganizationDao organizationDao;

    private final TenantInitTaskDao taskDao;

    private final RoleDao roleDao;

    private final TenantEntitlementInitializationService entitlementInitializationService;

    private final TenantSettingInitializationService settingInitializationService;

    private final List<TenantModuleReadiness> moduleReadiness;

    /**
     * 在调用者的租户创建事务中持久化步骤，任何插入失败使整个创建回滚。
     * @param tenantId 租户业务ID
     * @param actorId 创建人业务ID
     * @param now 当前业务时间
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void register(String tenantId, String actorId, String now) {
        for (int i = 0; i < STEPS.size(); i++) {
            Step step = STEPS.get(i);
            TenantInitTaskVO row = new TenantInitTaskVO();
            row.setId(UniqueIdFacade.generateUuid());
            row.setTenantId(tenantId);
            row.setTaskCode(step.code());
            row.setTaskName(step.name());
            row.setTaskSeq(i + 1);
            ThrowUtil.throwIf(taskDao.insertStep(row, actorId, now) != 1,
                    () -> new BusinessException("Tenant initialization registration failed"));
        }
    }

    /**
     * 只扫描已有实际处理逻辑的步骤；缺少处理器不是成功。
     * @return 有限数量且满足依赖的本地任务候选
     */
    public List<TenantInitTaskVO> runnableSteps() {
        return taskDao.runnableSteps(DateUtil.nowTime());
    }

    /**
     * 对已实现的本地步骤使用同一数据库事务和租户行锁。
     * 进程中断时整笔事务回滚；未知处理器不能标记成功。
     * @param candidate 待执行步骤候选
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void initializeStep(TenantInitTaskVO candidate) {
        TenantVO tenant = tenantDao.lockByTenantId(candidate.getTenantId());
        if (tenant == null || !"PENDING".equals(tenant.getStatus())
                || "FAILED".equals(tenant.getInitStatus())) {
            return;
        }

        String now = DateUtil.nowTime();
        TenantInitTaskVO task = taskDao.lockRunnableStep(candidate, now);
        if (task == null) {
            return;
        }

        String owner = UniqueIdFacade.generateUuid();
        ThrowUtil.throwIf(taskDao.claimStep(task, owner, now, timeAfter(LEASE_SECONDS)) != 1,
                () -> new BusinessException("Tenant initialization claim changed"));

        switch (task.getTaskCode()) {
            case "AUTH_ROOT" -> createRoot(tenant, now);
            case "AUTH_ROLE" -> createBuiltinRoles(tenant);
            case "ENTITLEMENT" -> entitlementInitializationService.initialize(tenant, now);
            case "SETTING" -> settingInitializationService.initialize(tenant.getTenantId());
            case "CODE_RULE" -> initializeCode(tenant, now);
            case "MODULE_CHECK" -> checkModules(tenant, now);
            case "ACTIVATE" -> activate(tenant, now);
            default -> throw new BusinessException("Tenant initialization handler is unavailable");
        }

        ThrowUtil.throwIf(taskDao.completeStep(task, owner, DateUtil.nowTime()) != 1,
                () -> new BusinessException("Tenant initialization completion changed"));
    }

    /** 初始化只新增缺失的发号规则，已有禁用或错误规则不会被静默覆盖。 */
    private void initializeCode(TenantVO tenant, String now) {
        tenantDao.initializeRoleCode(tenant.getTenantId(), now);
        ThrowUtil.throwIf(tenantDao.countReadyRoleCode(tenant.getTenantId()) != 1,
                () -> new BusinessException("Tenant role code rule is inconsistent"));
    }

    /** 所有已开通模块均须有实际检查器，未知模块拒绝激活。 */
    private void checkModules(TenantVO tenant, String now) {
        settingInitializationService.check(tenant.getTenantId());
        Map<String, TenantModuleReadiness> checks = new HashMap<>();
        for (TenantModuleReadiness readiness : moduleReadiness) {
            for (String module : readiness.modules()) {
                ThrowUtil.throwIf(checks.putIfAbsent(module, readiness) != null,
                        () -> new BusinessException("Tenant module readiness registration is ambiguous"));
            }
        }

        for (String module : tenantDao.selectEnabledModules(tenant.getTenantId(), now)) {
            if ("auth".equals(module)) {
                ThrowUtil.throwIf(tenantDao.countReadyAdministrators(tenant.getTenantId(), now) == 0,
                        () -> new BusinessException("Tenant administrator is unavailable"));
            } else {
                TenantModuleReadiness check = checks.get(module);
                ThrowUtil.throwIfNull(check, () -> new BusinessException("Enabled module has no readiness provider"));
                check.check(tenant.getTenantId());
            }
        }
    }

    /** 业务事实和七项前置任务均成功后，与ACTIVATE任务完成同事务启用租户。 */
    private void activate(TenantVO tenant, String now) {
        List<TenantInitTaskVO> rows = tasks(tenant.getTenantId());
        ThrowUtil.throwIf(!STEPS.stream().filter(step -> !"ACTIVATE".equals(step.code())).allMatch(step ->
                        rows.stream().anyMatch(row -> step.code().equals(row.getTaskCode()) && "SUCCESS".equals(row.getStatus()))),
                () -> new BusinessException("Tenant initialization prerequisites are incomplete"));
        requireRoot(tenant);
        ThrowUtil.throwIf(tenantDao.countReadyAdministrators(tenant.getTenantId(), now) == 0
                        || tenantDao.countReadyRoleCode(tenant.getTenantId()) != 1,
                () -> new BusinessException("Tenant administrator or code configuration is unavailable"));
        entitlementInitializationService.initialize(tenant, now);
        checkModules(tenant, now);
        ThrowUtil.throwIf(tenantDao.activateInitialized(tenant.getTenantId(), now) != 1,
                () -> new BusinessException("Tenant activation state changed"));
    }

    /**
     * 创建或核验本租户唯一技术根。
     * @param tenant 已锁定租户
     * @param now 当前业务时间
     */
    private void createRoot(TenantVO tenant, String now) {
        if (StringUtil.isBlank(tenant.getRootOrgId())) {
            OrganizationDO root = new OrganizationDO();
            root.setOrgId(UniqueIdFacade.generateUuid());
            root.setTenantId(tenant.getTenantId());
            root.setOrgCode("__ROOT__");
            root.setOrgName(tenant.getTenantName());
            root.setOrgType("ROOT");
            root.setOrgPath("/" + root.getOrgId() + "/");
            root.setOrgLevel(0);
            root.setStatus("ENABLE");
            root.setSortNum(0);
            root.setIsDelete(0);
            root.setVersion(0L);
            root.fillCreateTime(null);
            organizationDao.insert(root);
            ThrowUtil.throwIf(tenantDao.recordRoot(tenant.getTenantId(), root.getOrgId(), now) != 1,
                    () -> new BusinessException("Tenant root changed"));
        } else {
            requireRoot(tenant);
        }
    }

    /**
     * 确认根引用指向本租户真实且有效的技术根；不可使用其他租户机构。
     * @param tenant 已锁定租户
     * @return 有效技术根
     */
    private OrganizationVO requireRoot(TenantVO tenant) {
        ThrowUtil.throwIf(StringUtil.isBlank(tenant.getRootOrgId()),
                () -> new BusinessException("Tenant root has not been initialized"));
        OrganizationVO root = organizationDao.selectById(tenant.getRootOrgId());
        ThrowUtil.throwIf(root == null || !tenant.getTenantId().equals(root.getTenantId())
                        || !"ROOT".equals(root.getOrgType()) || root.getParentOrgId() != null
                        || !("/" + root.getOrgId() + "/").equals(root.getOrgPath())
                        || !Integer.valueOf(0).equals(root.getOrgLevel()) || !"ENABLE".equals(root.getStatus())
                        || Integer.valueOf(1).equals(root.getIsDelete()),
                () -> new BusinessException("Tenant root is inconsistent"));
        return root;
    }

    /**
     * 创建固定内置角色。现有角色表仍要求机构锚点，暂以技术根存储，
     * 不复制旧租户授权、不自动授予任何账号或资源；后续使用稳定角色ID完成授权迁移。
     * @param tenant 已锁定租户
     */
    private void createBuiltinRoles(TenantVO tenant) {
        OrganizationVO root = requireRoot(tenant);
        createBuiltinRole(tenant, root.getOrgId(), "TENANT_ADMIN", "租户管理员", "TENANT");
        createBuiltinRole(tenant, root.getOrgId(), "TENANT_USER", "普通用户", "TENANT");

        if (!"NONE".equals(tenant.getOrgMode())) {
            createBuiltinRole(tenant, root.getOrgId(), "ORG_ADMIN", "机构管理员", "ORG");
        }
    }

    /**
     * 按租户、技术根和保留编码幂等生成系统角色；冲突不得覆盖原角色或恢复删除记录。
     * @param tenant 已锁定租户
     * @param rootOrgId 已验证技术根
     * @param roleCode 内置角色编码
     * @param roleName 内置角色名称
     * @param scope 角色默认范围
     */
    private void createBuiltinRole(TenantVO tenant, String rootOrgId, String roleCode,
                                   String roleName, String scope) {
        var existing = roleDao.selectReservedRole(tenant.getTenantId(), rootOrgId, roleCode);
        if (existing != null) {
            ThrowUtil.throwIf(!"SYSTEM".equals(existing.getRoleType())
                            || !scope.equals(existing.getRoleScope())
                            || !"ENABLE".equals(existing.getStatus())
                            || (existing.getRoleKey() != null && !roleCode.equals(existing.getRoleKey()))
                            || Integer.valueOf(1).equals(existing.getIsDelete()),
                    () -> new BusinessException("Reserved tenant role is inconsistent"));
            return;
        }

        RoleDO role = new RoleDO();
        role.setRoleId(UniqueIdFacade.generateUuid());
        role.setTenantId(tenant.getTenantId());
        role.setOrgId(rootOrgId);
        role.setRoleCode(roleCode);
        role.setRoleKey(roleCode);
        role.setRoleName(roleName);
        role.setRoleScope(scope);
        role.setRoleType("SYSTEM");
        role.setSkipUrl("");
        role.setIsDelete(0);
        role.fillCreateTime(tenant.getCreatorId());
        ThrowUtil.throwIf(roleDao.insertReservedRole(role) != 1,
                () -> new BusinessException("Unable to initialize reserved tenant role"));
    }

    /**
     * 在本地步骤事务失败回滚后独立记录失败及指数退避。
     * @param candidate 原始版本候选
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void recordFailure(TenantInitTaskVO candidate) {
        TenantVO tenant = tenantDao.lockByTenantId(candidate.getTenantId());
        if (tenant == null || !"PENDING".equals(tenant.getStatus())) {
            return;
        }

        String now = DateUtil.nowTime();
        TenantInitTaskVO task = taskDao.lockRunnableStep(candidate, now);
        if (task == null) {
            return;
        }

        int count = task.getRetryCount() + 1;
        boolean exhausted = count >= task.getMaxRetry();
        String next = exhausted ? null : timeAfter(Math.min(3600, 30 * (1 << Math.min(count - 1, 7))));
        if (taskDao.recordStepFailure(task, now, next) == 1 && exhausted) {
            tenantDao.markInitializationFailed(tenant.getTenantId(), now);
        }
    }

    /**
     * 校验每个规定步骤均实际成功，缺少记录不等价于完成。
     * @param tenantId 租户业务ID
     * @return 所有步骤是否成功
     */
    public boolean isComplete(String tenantId) {
        List<TenantInitTaskVO> rows = tasks(tenantId);
        return STEPS.stream().allMatch(step -> rows.stream().anyMatch(
                row -> step.code().equals(row.getTaskCode()) && "SUCCESS".equals(row.getStatus())));
    }

    /**
     * 重开已耗尽自动重试次数的步骤；调用者持有租户锁且必须与主状态恢复同事务。
     * @param tenantId 失败租户业务ID
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void retryExhausted(String tenantId) {
        ThrowUtil.throwIf(taskDao.retryExhausted(tenantId, DateUtil.nowTime()) == 0,
                () -> new BusinessException("No failed initialization step can be retried"));
    }

    /**
     * 查询当前租户初始化进度，服务端调用者负责授权。
     * @param tenantId 已确认租户业务ID
     * @return 初始化步骤
     */
    public List<TenantInitTaskVO> tasks(String tenantId) {
        return taskDao.selectByTenantId(tenantId);
    }

    /**
     * 租户更名时同步技术根，保证根不被普通机构维护入口独立修改。
     * @param tenant 已锁定且修改后的租户
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void renameRoot(TenantVO tenant) {
        if (StringUtil.isNotBlank(tenant.getRootOrgId())) {
            ThrowUtil.throwIf(organizationDao.renameRoot(tenant.getTenantId(), tenant.getRootOrgId(),
                            tenant.getTenantName(), tenant.getModifierId(), tenant.getModifyTime()) != 1,
                    () -> new BusinessException("Tenant root organization is inconsistent"));
        }
    }

    /**
     * 关闭租户时取消未完成步骤；已成功步骤保留审计。
     * @param tenantId 租户业务ID
     */
    public void cancel(String tenantId) {
        taskDao.cancelUnfinished(tenantId, DateUtil.nowTime());
    }

    /**
     * 基于业务时间格式生成短期租约或下一次重试时间。
     * @param seconds 正向偏移秒数
     * @return yyyy-MM-dd HH:mm:ss 时间
     */
    private static String timeAfter(int seconds) {
        return LocalDateTime.now().plusSeconds(seconds).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /**
     * 注册步骤的稳定代码和显示名称。
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/1 17:00
     */
    private record Step(String code, String name) {
    }
}
