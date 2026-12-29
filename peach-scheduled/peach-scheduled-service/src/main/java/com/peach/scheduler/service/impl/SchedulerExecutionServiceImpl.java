package com.peach.scheduler.service.impl;

import com.peach.scheduled.common.ExecutionEvent;
import com.peach.scheduled.common.ExecutionState;
import com.peach.scheduled.entity.SchedulerExecutionDO;
import com.peach.scheduled.entity.SchedulerJobDO;
import com.peach.scheduled.qo.SchedulerExecutionQO;
import com.peach.scheduled.vo.SchedulerExecutionVO;
import com.peach.scheduler.dao.SchedulerExecutionDao;
import com.peach.scheduler.dao.SchedulerJobDao;
import com.peach.scheduler.dao.SchedulerOperationLogDao;
import com.peach.scheduler.model.ExecutionResultStatus;
import com.peach.scheduler.service.ISchedulerExecutionService;
import com.peach.scheduler.service.SchedulerExecutionLifecycleService;
import com.peach.scheduler.service.SchedulerTriggerService;
import com.peach.scheduler.transport.JobExecutionResultEvent;
import org.springframework.beans.BeanUtils;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * 处理执行租约、结果上报和人工操作，委托生命周期服务校验状态迁移与乐观锁。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
@Validated
public class SchedulerExecutionServiceImpl implements ISchedulerExecutionService {

    /**
     * 操作原因的长度上限。
     */
    private static final int MAX_REASON_LENGTH = 500;

    private final SchedulerExecutionDao executionDao;
    private final SchedulerJobDao jobDao;
    private final SchedulerExecutionLifecycleService lifecycleService;
    private final SchedulerTriggerService triggerService;
    private final SchedulerOperationLogDao operationLogDao;

    /**
     * 创建调度执行实例服务。
     *
     * @param executionDao 执行实例数据访问对象
     * @param jobDao 任务定义数据访问对象
     * @param lifecycleService 执行生命周期服务
     * @param triggerService 执行触发服务
     * @param operationLogDao 人工操作审计数据访问对象
     */
    public SchedulerExecutionServiceImpl(SchedulerExecutionDao executionDao,
                                     SchedulerJobDao jobDao,
                                     SchedulerExecutionLifecycleService lifecycleService,
                                     SchedulerTriggerService triggerService,
                                     SchedulerOperationLogDao operationLogDao) {
        this.executionDao = executionDao;
        this.jobDao = jobDao;
        this.lifecycleService = lifecycleService;
        this.triggerService = triggerService;
        this.operationLogDao = operationLogDao;
    }

    @Override
    public boolean claim(String executionId, String executorInstance) {
        SchedulerExecutionDO execution = required(executionId);
        SchedulerJobDO job = jobDao.selectById(execution.getJobId());
        long timeoutMs = job == null || job.getTimeoutMs() == null ? 1800000L : job.getTimeoutMs();
        long leaseSeconds = Math.clamp(timeoutMs / 1000L + 120L, 60L, 86400L);
        return lifecycleService.claim(executionId, executorInstance, leaseSeconds);
    }

    @Override
    public void processResult(JobExecutionResultEvent event) {
        SchedulerExecutionDO execution = required(event.executionId());
        if (execution.getState() != ExecutionState.RUNNING) {
            if (isTerminal(execution.getState()) || execution.getState() == ExecutionState.RETRY_WAIT) {
                return;
            }
            throw new IllegalStateException("Execution is not running: " + event.executionId());
        }
        if (event.status() == ExecutionResultStatus.SUCCEEDED) {
            lifecycleService.complete(event.executionId(), ExecutionEvent.SUCCESS, event.executorInstance(),
                    event.resultCode(), null);
            return;
        }
        if (event.status() == ExecutionResultStatus.TIMED_OUT) {
            lifecycleService.complete(event.executionId(), ExecutionEvent.TIMEOUT, event.executorInstance(),
                    event.resultCode(), event.errorMessage());
            return;
        }
        SchedulerJobDO job = jobDao.selectById(execution.getJobId());
        int maxAttempts = job == null || job.getMaxAttempts() == null ? 1 : Math.max(1, job.getMaxAttempts());
        int retryIntervalSeconds = job == null || job.getRetryIntervalSeconds() == null
                ? 60 : Math.max(1, job.getRetryIntervalSeconds());
        if (execution.getAttempt() < maxAttempts) {
            lifecycleService.scheduleRetry(event.executionId(), event.executorInstance(),
                    LocalDateTime.now(ZoneId.systemDefault()).plusSeconds(retryIntervalSeconds), event.resultCode(), event.errorMessage());
        } else {
            lifecycleService.scheduleRetry(event.executionId(), event.executorInstance(), LocalDateTime.now(ZoneId.systemDefault()),
                    event.resultCode(), event.errorMessage());
            lifecycleService.transition(event.executionId(), ExecutionEvent.EXHAUST,
                    event.resultCode(), event.errorMessage(), "system");
        }
    }

    // 调度模块说明。
    // 调度模块说明。
    // 调度模块说明。
    // 调度模块说明。
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    @Override
    public boolean retry(String executionId, String operatorId, String reason) {
        SchedulerExecutionDO execution = required(executionId);
        if (execution.getState() != ExecutionState.RETRY_WAIT) {
            throw new IllegalStateException("Only RETRY_WAIT executions can be manually retried");
        }
        String auditedReason = requireReason(reason);
        boolean dispatched = triggerService.dispatchRetry(executionId);
        if (!dispatched) {
            throw new IllegalStateException("Execution retry was rejected by concurrent state change");
        }
        operationLogDao.insertSuccess("RETRY", "EXECUTION", executionId, operatorId, auditedReason);
        return true;
    }

    // 调度模块说明。
    // 调度模块说明。
    // 调度模块说明。
    // 调度模块说明。
    @Transactional
    @Override
    public SchedulerExecutionVO cancel(String executionId, String operatorId, String reason) {
        SchedulerExecutionDO execution = required(executionId);
        if (execution.getState() != ExecutionState.CREATED
                && execution.getState() != ExecutionState.QUEUED
                && execution.getState() != ExecutionState.RETRY_WAIT) {
            throw new IllegalStateException("Only CREATED, QUEUED or RETRY_WAIT executions can be cancelled");
        }
        String auditedReason = requireReason(reason);
        lifecycleService.transition(executionId, ExecutionEvent.CANCEL,
                "OPERATOR_CANCELLED", null, operatorId);
        operationLogDao.insertSuccess("CANCEL", "EXECUTION", executionId, operatorId, auditedReason);
        return toVO(required(executionId));
    }

    @Override
    public List<SchedulerExecutionVO> list(SchedulerExecutionQO query) {
        if (query.getScheduledFromValue() != null && query.getScheduledToValue() != null
                && query.getScheduledFromValue().isAfter(query.getScheduledToValue())) {
            throw new IllegalArgumentException("Scheduled time range is reversed");
        }
        return toVOList(executionDao.selectPage(query));
    }

    @Override
    public SchedulerExecutionVO get(String executionId) {
        return toVO(required(executionId));
    }

    /**
     * 生成执行实例的展示数据。
     *
     * @param execution 执行实例
     * @return 执行实例视图
     */
    private SchedulerExecutionVO toVO(SchedulerExecutionDO execution) {
        SchedulerExecutionVO vo = new SchedulerExecutionVO();
        BeanUtils.copyProperties(execution, vo);
        return vo;
    }

    /**
     * 批量转换执行实例列表。
     *
     * @param executions 执行实例集合
     * @return 执行实例列表
     */
    private List<SchedulerExecutionVO> toVOList(List<SchedulerExecutionDO> executions) {
        ArrayList<SchedulerExecutionVO> result = new ArrayList<SchedulerExecutionVO>(executions.size());
        for (SchedulerExecutionDO execution : executions) {
            result.add(toVO(execution));
        }
        return result;
    }

    /**
     * 判断执行实例是否已结束。
     *
     * @param state 当前状态
     * @return 是否已进入终态
     */
    private boolean isTerminal(ExecutionState state) {
        return state == ExecutionState.SUCCEEDED || state == ExecutionState.TIMED_OUT
                || state == ExecutionState.DEAD || state == ExecutionState.CANCELLED
                || state == ExecutionState.SKIPPED;
    }

    /**
     * 校验人工操作是否填写原因。
     *
     * @param reason 操作原因
     * @return 有效操作原因
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private String requireReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Operation reason is required");
        }
        String normalized = reason.trim();
        if (normalized.length() > MAX_REASON_LENGTH) {
            throw new IllegalArgumentException("Operation reason exceeds 500 characters");
        }
        return normalized;
    }

    /**
     * 按执行标识查找待操作的实例。
     *
     * @param executionId 执行实例标识
     * @return 指定执行实例
     * @throws IllegalArgumentException 未找到指定记录
     */
    private SchedulerExecutionDO required(String executionId) {
        SchedulerExecutionDO execution = executionDao.selectById(executionId);
        if (execution == null) {
            throw new IllegalArgumentException("Execution not found: " + executionId);
        }
        return execution;
    }
}
