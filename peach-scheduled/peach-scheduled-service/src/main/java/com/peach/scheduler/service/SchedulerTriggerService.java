package com.peach.scheduler.service;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.redission.distrbutedlock.support.DistributedLockTemplate;
import com.peach.redission.repeat.annoation.RepeatLimit;
import com.peach.scheduled.common.ExecutionEvent;
import com.peach.scheduled.common.ExecutionState;
import com.peach.scheduled.common.JobState;
import com.peach.scheduled.common.TriggerType;
import com.peach.scheduled.entity.SchedulerExecutionDO;
import com.peach.scheduled.entity.SchedulerJobDO;
import com.peach.scheduler.dao.SchedulerExecutionDao;
import com.peach.scheduler.dao.SchedulerJobDao;
import com.peach.scheduler.dao.SchedulerOperationLogDao;
import com.peach.scheduler.dispatch.JobDispatcher;
import com.peach.scheduler.model.ConcurrencyPolicy;
import com.peach.scheduler.provider.ScheduleTriggerContext;
import com.peach.scheduler.provider.ScheduleTriggerHandler;
import com.peach.scheduler.transport.JobExecutionCommand;
import jakarta.validation.constraints.NotBlank;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

/**
 * 按触发来源创建调度执行记录，在任务锁内复查状态并写入投递事件。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
@Slf4j
@Validated
public class SchedulerTriggerService implements ScheduleTriggerHandler {
    /**
     * 自动执行调度操作时的审计身份。
     */
    private static final String SYSTEM_OPERATOR = "system";

    /**
     * 调度任务写操作的锁标识。
     */
    private static final String SCHEDULER_JOB_LOCK = "SCHEDULER_JOB";

    private final SchedulerJobDao jobDao;
    private final SchedulerExecutionDao executionDao;
    private final SchedulerExecutionLifecycleService lifecycleService;
    private final JobDispatcher dispatcher;
    private final SchedulerOperationLogDao operationLogDao;
    private final DistributedLockTemplate distributedLockTemplate;

    /**
     * 创建实例。
     *
     * @param jobDao job Dao。
     * @param executionDao execution Dao。
     * @param lifecycleService lifecycle Service。
     * @param dispatcher dispatcher。
     * @param operationLogDao 操作审计日志数据访问对象
     * @param distributedLockTemplate 分布式锁模板
     */
    public SchedulerTriggerService(SchedulerJobDao jobDao,
                                   SchedulerExecutionDao executionDao,
                                   SchedulerExecutionLifecycleService lifecycleService,
                                   JobDispatcher dispatcher,
                                   SchedulerOperationLogDao operationLogDao,
                                   DistributedLockTemplate distributedLockTemplate) {
        this.jobDao = jobDao;
        this.executionDao = executionDao;
        this.lifecycleService = lifecycleService;
        this.dispatcher = dispatcher;
        this.operationLogDao = operationLogDao;
        this.distributedLockTemplate = distributedLockTemplate;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void onTrigger(ScheduleTriggerContext context) {
        SchedulerJobDO job = jobDao.selectByCode(context.jobCode());
        if (job == null || job.getState() != JobState.ENABLED) {
            log.info("Scheduler trigger ignored because job is not enabled, jobCode={}", context.jobCode());
            return;
        }
        createOccurrence(job, TriggerType.SCHEDULED, context.scheduledTime(),
                job.getId() + ":" + context.scheduledTime().toEpochMilli());
    }

    /**
     * 创建实例。
     *
     * @param jobId job Id。
     * @param operatorId operator Id。
     * @return 执行结果。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    @RepeatLimit(name = "scheduler-manual", keys = {"#p0", "#p1"},
            scoped = true, durationTime = RepeatLimit.INTERACTIVE_SECONDS)
    public String triggerManual(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String jobId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String operatorId) {
        SchedulerJobDO job = jobDao.selectById(jobId);
        if (job == null || job.getState() == JobState.DELETED) {
            throw new IllegalArgumentException("Scheduler job not found: " + jobId);
        }
        String occurrenceKey = "manual:" + jobId + ":" + UniqueIdFacade.nextId();
        String executionId = createOccurrence(job, TriggerType.MANUAL, Instant.now(), occurrenceKey);
        if (executionId != null) {
            operationLogDao.insertSuccess("RUN", "JOB", String.valueOf(jobId), operatorId, null);
        }
        return executionId;
    }

    /**
     * 调度模块说明。
     *
     * @param executionId execution Id。
     * @return 执行结果。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public boolean dispatchRetry(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String executionId) {
        return dispatchRetry(executionId, false);
    }

    /**
     * 自动恢复任务只处理已到达重试时间的执行记录。
     *
     * @param executionId 待重试执行标识
     * @return 是否已重新入队
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public boolean dispatchDueRetry(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String executionId) {
        return dispatchRetry(executionId, true);
    }

    /**
     * 在任务锁内复查待重试状态，区分提前人工重试与到期自动重试。
     *
     * @param executionId 待重试执行标识
     * @param dueOnly 是否要求已到重试时间
     * @return 状态迁移并写入投递事件时为真
     */
    private boolean dispatchRetry(String executionId, boolean dueOnly) {
        SchedulerExecutionDO execution = executionDao.selectById(executionId);
        if (execution == null || execution.getState() != ExecutionState.RETRY_WAIT) {
            return false;
        }
        return distributedLockTemplate.call(SCHEDULER_JOB_LOCK, execution.getJobId(), () -> {
            SchedulerExecutionDO current = executionDao.selectById(executionId);
            if (current == null || current.getState() != ExecutionState.RETRY_WAIT
                    || (dueOnly && (current.getNextRetryTime() == null
                    || current.getNextRetryTime().isAfter(LocalDateTime.now(ZoneId.systemDefault()))))) {
                return false;
            }
            SchedulerJobDO job = jobDao.selectById(execution.getJobId());
            if (job == null || job.getState() == JobState.DELETED) {
                lifecycleService.transition(executionId, ExecutionEvent.EXHAUST,
                        "JOB_UNAVAILABLE", "Scheduler job is no longer available", SYSTEM_OPERATOR);
                return false;
            }
            if (!lifecycleService.requeueRetry(executionId)) {
                return false;
            }
            SchedulerExecutionDO refreshed = executionDao.selectById(executionId);
            dispatcher.dispatch(command(job, refreshed));
            return true;
        });
    }

    /** 原实例补发与 Outbox 同事务，领取或其他节点先一步成功时跳过。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void redispatchUnclaimed(SchedulerExecutionDO pending, int seconds) {
        if (executionDao.reserveRedispatch(pending.getExecutionId(), pending.getVersion(), seconds) != 1) {
            return;
        }
        SchedulerJobDO job = jobDao.selectById(pending.getJobId());
        if (job == null || job.getState() == JobState.DELETED) {
            lifecycleService.transition(pending.getExecutionId(), ExecutionEvent.CANCEL,
                    "JOB_UNAVAILABLE", "Scheduler job is no longer available", SYSTEM_OPERATOR);
            return;
        }
        dispatcher.dispatch(command(job, pending));
        log.info("Scheduler command resubmitted to outbox, executionId={}, attempt={}",
                pending.getExecutionId(), pending.getAttempt());
    }

    /**
     * 尝试执行相关操作。
     *
     * <p>调度模块说明。</p>
     *
     * @param executionId execution Id。
     * @return 执行结果。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public boolean dispatchDeferred(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String executionId) {
        SchedulerExecutionDO execution = executionDao.selectById(executionId);
        if (execution == null || execution.getState() != ExecutionState.CREATED) {
            return false;
        }
        return distributedLockTemplate.call(SCHEDULER_JOB_LOCK, execution.getJobId(), () -> {
            SchedulerExecutionDO current = executionDao.selectById(executionId);
            if (current == null || current.getState() != ExecutionState.CREATED) {
                return false;
            }
            SchedulerJobDO job = jobDao.selectById(execution.getJobId());
            if (job == null || job.getState() == JobState.DELETED) {
                lifecycleService.transition(executionId, ExecutionEvent.CANCEL,
                        "JOB_UNAVAILABLE", "Scheduler job is no longer available", SYSTEM_OPERATOR);
                return false;
            }
            if (executionDao.countActiveByJobId(job.getId()) > 0) {
                return false;
            }
            dispatcher.dispatch(command(job, current));
            lifecycleService.queue(executionId);
            return true;
        });
    }

    /**
     * 为一次触发创建执行实例。
     *
     * @param sourceJob 来源任务
     * @param triggerType 触发类型
     * @param scheduledTime 计划执行时间
     * @param occurrenceKey 触发唯一键
     * @return 执行实例标识
     */
    private String createOccurrence(SchedulerJobDO sourceJob, TriggerType triggerType,
                                    Instant scheduledTime, String occurrenceKey) {
        return distributedLockTemplate.call(SCHEDULER_JOB_LOCK, sourceJob.getId(), () -> {
            SchedulerJobDO job = jobDao.selectById(sourceJob.getId());
            if (job == null || job.getState() == JobState.DELETED) {
                return null;
            }

            SchedulerExecutionDO execution = new SchedulerExecutionDO();
            execution.setExecutionId(UniqueIdFacade.nextId());
            execution.setJobId(job.getId());
            execution.setJobCode(job.getJobCode());
            execution.setOccurrenceKey(occurrenceKey);
            execution.setTriggerType(triggerType.name());
            execution.setScheduledTime(LocalDateTime.ofInstant(scheduledTime, ZoneOffset.UTC));
            execution.setState(ExecutionState.CREATED);
            execution.setAttempt(1);
            execution.setVersion(0L);
            execution.setTraceId(UniqueIdFacade.nextId());

            if (executionDao.insertIgnore(execution) != 1) {
                log.info("Duplicate scheduler occurrence ignored, jobCode={}, occurrenceKey={}",
                        job.getJobCode(), occurrenceKey);
                return null;
            }

            ConcurrencyPolicy policy = concurrencyPolicy(job);
            int activeCount = executionDao.countActiveByJobId(job.getId());
            if (activeCount > 0 && policy == ConcurrencyPolicy.SKIP_IF_RUNNING) {
                lifecycleService.transition(execution.getExecutionId(), ExecutionEvent.SKIP,
                        "CONCURRENCY_POLICY", "Skipped because another occurrence is active", SYSTEM_OPERATOR);
                log.info("Scheduler occurrence skipped by concurrency policy, executionId={}, jobCode={}",
                        execution.getExecutionId(), job.getJobCode());
                return execution.getExecutionId();
            }
            if (activeCount > 0 && policy == ConcurrencyPolicy.DISALLOW) {
                log.info("Scheduler occurrence deferred by concurrency policy, executionId={}, jobCode={}",
                        execution.getExecutionId(), job.getJobCode());
                return execution.getExecutionId();
            }

            dispatcher.dispatch(command(job, execution));
            lifecycleService.queue(execution.getExecutionId());
            return execution.getExecutionId();
        });
    }

    /**
     * 解析任务的并发执行策略。
     *
     * @param job 任务记录
     * @return 并发策略
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    private ConcurrencyPolicy concurrencyPolicy(SchedulerJobDO job) {
        try {
            return ConcurrencyPolicy.valueOf(job.getConcurrencyPolicy());
        } catch (RuntimeException ex) {
            throw new IllegalStateException("Invalid persisted concurrency policy for job " + job.getJobCode(), ex);
        }
    }

    /**
     * 构造发给执行器的任务命令。
     *
     * @param job 任务记录
     * @param execution 执行实例
     * @return 执行命令
     */
    private JobExecutionCommand command(SchedulerJobDO job, SchedulerExecutionDO execution) {
        return new JobExecutionCommand(
                execution.getExecutionId(),
                job.getJobCode(),
                job.getApplicationName(),
                job.getHandlerName(),
                job.getParametersJson(),
                job.getTimeoutMs() == null ? 0L : job.getTimeoutMs(),
                execution.getAttempt(),
                execution.getTraceId());
    }
}
