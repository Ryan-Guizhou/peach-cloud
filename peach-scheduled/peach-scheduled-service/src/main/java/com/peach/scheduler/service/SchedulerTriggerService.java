package com.peach.scheduler.service;

import com.peach.common.unique.UniqueIdFacade;
import com.peach.redission.distrbutedlock.support.DistributedLockTemplate;
import com.peach.scheduled.common.ExecutionEvent;
import com.peach.scheduled.common.ExecutionState;
import com.peach.scheduled.common.JobState;
import com.peach.scheduled.common.TriggerType;
import com.peach.scheduler.dao.SchedulerExecutionDao;
import com.peach.scheduler.dao.SchedulerJobDao;
import com.peach.scheduler.dao.SchedulerOperationLogDao;
import com.peach.scheduler.dispatch.JobDispatcher;
import com.peach.scheduled.entity.SchedulerExecutionDO;
import com.peach.scheduled.entity.SchedulerJobDO;
import com.peach.scheduler.model.ConcurrencyPolicy;
import com.peach.scheduler.provider.ScheduleTriggerContext;
import com.peach.scheduler.provider.ScheduleTriggerHandler;
import com.peach.scheduler.transport.JobExecutionCommand;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

/**
 * 调度Trigger服务类。
 * 调度模块说明。
 * 调度模块说明。
 * 调度模块说明。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
public class SchedulerTriggerService implements ScheduleTriggerHandler {
    /**
     * 自动执行调度操作时的审计身份。
     */
    private static final String SYSTEM_OPERATOR = "system";

    /**
     * 调度任务写操作的锁标识。
     */
    private static final String SCHEDULER_JOB_LOCK = "SCHEDULER_JOB";

    private static final Logger log = LoggerFactory.getLogger(SchedulerTriggerService.class);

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
    @Transactional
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
    @Transactional
    public String triggerManual(String jobId, String operatorId) {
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
    @Transactional
    public boolean dispatchRetry(String executionId) {
        SchedulerExecutionDO execution = executionDao.selectById(executionId);
        if (execution == null || execution.getState() != ExecutionState.RETRY_WAIT) {
            return false;
        }
        return distributedLockTemplate.call(SCHEDULER_JOB_LOCK, execution.getJobId(), () -> {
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

    /**
     * 尝试执行相关操作。
     *
     * <p>调度模块说明。</p>
     *
     * @param executionId execution Id。
     * @return 执行结果。
     */
    @Transactional
    public boolean dispatchDeferred(String executionId) {
        SchedulerExecutionDO execution = executionDao.selectById(executionId);
        if (execution == null || execution.getState() != ExecutionState.CREATED) {
            return false;
        }
        return distributedLockTemplate.call(SCHEDULER_JOB_LOCK, execution.getJobId(), () -> {
            SchedulerJobDO job = jobDao.selectById(execution.getJobId());
            if (job == null || job.getState() == JobState.DELETED) {
                lifecycleService.transition(executionId, ExecutionEvent.CANCEL,
                        "JOB_UNAVAILABLE", "Scheduler job is no longer available", SYSTEM_OPERATOR);
                return false;
            }
            if (executionDao.countActiveByJobId(job.getId()) > 0) {
                return false;
            }
            dispatcher.dispatch(command(job, execution));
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
