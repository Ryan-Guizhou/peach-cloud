package com.peach.auth.service.impl;

import com.peach.auth.dao.OrganizationDao;
import com.peach.auth.dao.TenantDao;
import com.peach.auth.dao.TenantInitTaskDao;
import com.peach.auth.entity.OrganizationDO;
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

/**
 * 持久化租户初始化步骤；本地根节点步骤与任务成功记录原子提交。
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

    /** 本地根节点事务的预期最长租约。 */
    private static final int LEASE_SECONDS = 60;

    private final TenantDao tenantDao;

    private final OrganizationDao organizationDao;

    private final TenantInitTaskDao taskDao;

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
     * @return 有限数量根节点候选
     */
    public List<TenantInitTaskVO> runnableRoots() {
        return taskDao.runnableRoots(DateUtil.nowTime());
    }

    /**
     * 对本地根节点步骤使用同一数据库事务和租户行锁。
     * 进程中断时整笔事务回滚，重试不会产生第二个根节点。
     * @param candidate 待执行步骤候选
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void initializeRoot(TenantInitTaskVO candidate) {
        TenantVO tenant = tenantDao.lockByTenantId(candidate.getTenantId());
        if (tenant == null || !"PENDING".equals(tenant.getStatus())
                || "FAILED".equals(tenant.getInitStatus())) {
            return;
        }

        String now = DateUtil.nowTime();
        TenantInitTaskVO task = taskDao.lockRunnableRoot(candidate, now);
        if (task == null) {
            return;
        }

        String owner = UniqueIdFacade.generateUuid();
        ThrowUtil.throwIf(taskDao.claimRoot(task, owner, now, timeAfter(LEASE_SECONDS)) != 1,
                () -> new BusinessException("Tenant initialization claim changed"));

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
            var root = organizationDao.selectById(tenant.getRootOrgId());
            ThrowUtil.throwIf(root == null || !tenant.getTenantId().equals(root.getTenantId())
                            || !"ROOT".equals(root.getOrgType()) || root.getParentOrgId() != null
                            || !("/" + root.getOrgId() + "/").equals(root.getOrgPath())
                            || !Integer.valueOf(0).equals(root.getOrgLevel()) || !"ENABLE".equals(root.getStatus()),
                    () -> new BusinessException("Tenant root is inconsistent"));
        }

        ThrowUtil.throwIf(taskDao.completeRoot(task, owner, DateUtil.nowTime()) != 1,
                () -> new BusinessException("Tenant root completion changed"));
    }

    /**
     * 在根节点事务失败回滚后独立记录失败及指数退避。
     * @param candidate 原始版本候选
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void recordFailure(TenantInitTaskVO candidate) {
        TenantVO tenant = tenantDao.lockByTenantId(candidate.getTenantId());
        if (tenant == null || !"PENDING".equals(tenant.getStatus())) {
            return;
        }

        String now = DateUtil.nowTime();
        TenantInitTaskVO task = taskDao.lockRunnableRoot(candidate, now);
        if (task == null) {
            return;
        }

        int count = task.getRetryCount() + 1;
        boolean exhausted = count >= task.getMaxRetry();
        String next = exhausted ? null : timeAfter(Math.min(3600, 30 * (1 << Math.min(count - 1, 7))));
        if (taskDao.recordRootFailure(task, now, next) == 1 && exhausted) {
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

    /** 注册步骤的稳定代码和显示名称。 */
    private record Step(String code, String name) {
    }
}
