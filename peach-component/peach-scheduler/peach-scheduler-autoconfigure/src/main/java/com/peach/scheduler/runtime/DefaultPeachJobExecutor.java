package com.peach.scheduler.runtime;

import com.peach.common.util.desensitize.DesensitizeUtil;
import com.peach.scheduler.config.PeachSchedulerProperties;
import com.peach.scheduler.core.JobContext;
import com.peach.scheduler.core.JobHandler;
import com.peach.scheduler.core.JobRegistry;
import com.peach.scheduler.core.JobResult;
import com.peach.scheduler.core.PeachJobExecutor;
import com.peach.scheduler.model.ExecutionResultStatus;
import com.peach.scheduler.transport.ExecutionLeaseClient;
import com.peach.scheduler.transport.ExecutionResultReporter;
import com.peach.scheduler.transport.JobExecutionCommand;
import com.peach.scheduler.transport.JobExecutionResultEvent;
import com.peach.virtualthread.registry.VirtualExecutorRegistry;
import java.net.InetAddress;
import java.time.Instant;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Scheduler 默认任务执行编排器。
 *
 * 执行器先使用 {@link ExecutionLeaseClient} 抢占控制面下发的 execution 租约，成功后
 * 将业务 Handler 提交到 {@code scheduler} 虚拟线程业务组执行，并把成功、失败、超时或中断
 * 结果通过 {@link ExecutionResultReporter} 回传。该类不负责 Quartz 触发、任务定义管理或
 * Handler 内部业务幂等。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
public class DefaultPeachJobExecutor implements PeachJobExecutor {
    private static final Logger log = LoggerFactory.getLogger(DefaultPeachJobExecutor.class);
    /** 运行调度任务的执行组。 */
    private static final String SCHEDULER_EXECUTOR_GROUP = "scheduler";

    private final JobRegistry registry;
    private final VirtualExecutorRegistry virtualExecutorRegistry;
    private final ExecutionLeaseClient leaseClient;
    private final ExecutionResultReporter resultReporter;
    private final PeachSchedulerProperties properties;

    /**
     * 创建默认任务执行编排器。
     *
     * @param registry Handler 注册表
     * @param virtualExecutorRegistry 虚拟线程执行器注册中心
     * @param leaseClient 执行租约客户端
     * @param resultReporter 执行结果上报器
     * @param properties Scheduler 配置属性
     */
    public DefaultPeachJobExecutor(JobRegistry registry, VirtualExecutorRegistry virtualExecutorRegistry,
                                   ExecutionLeaseClient leaseClient, ExecutionResultReporter resultReporter,
                                   PeachSchedulerProperties properties) {
        this.registry = registry;
        this.virtualExecutorRegistry = virtualExecutorRegistry;
        this.leaseClient = leaseClient;
        this.resultReporter = resultReporter;
        this.properties = properties;
        this.virtualExecutorRegistry.get(SCHEDULER_EXECUTOR_GROUP);
    }

    // 执行控制面下发的单次任务命令。
    // 该方法会同步等待 Handler 结果或超时，超时后会取消受管 Future。业务副作用是否能被
    // 取消取决于 Handler 和底层 IO 对中断的响应能力。
    @Override
    public void execute(JobExecutionCommand command) {
        validate(command);
        String instanceId = resolveInstanceId();
        if (!leaseClient.claim(command.executionId(), instanceId)) {
            log.info("Scheduler execution claim rejected, executionId={}, jobCode={}, executorInstance={}",
                    command.executionId(), command.jobCode(), instanceId);
            return;
        }
        Instant startedAt = Instant.now();
        JobExecutionResultEvent.Builder eventBuilder = JobExecutionResultEvent.builder()
                .executionId(command.executionId())
                .executorInstance(instanceId)
                .startedAt(startedAt);
        Future<JobResult> future = null;
        try {
            JobHandler handler = registry.getRequired(command.handlerName());
            log.info("Scheduler execution started, executionId={}, jobCode={}, handlerName={}, attempt={}, executorInstance={}",
                    command.executionId(), command.jobCode(), command.handlerName(), command.attempt(), instanceId);
            future = virtualExecutorRegistry.submit(SCHEDULER_EXECUTOR_GROUP, () -> handler.execute(new JobContext(
                    command.executionId(), command.jobCode(), command.applicationName(), command.parameters(),
                    Math.max(1, command.attempt()), command.traceId())));
            JobResult result = waitFor(future, command.timeoutMs());
            if (result == null || !result.isSuccess()) {
                eventBuilder.status(ExecutionResultStatus.FAILED)
                        .resultCode(result == null ? "NULL_RESULT" : result.getCode())
                        .errorMessage(DesensitizeUtil.sanitizeErrorMessage(
                                result == null ? "Handler returned null result" : result.getMessage(),
                                Math.max(64, properties.getExecutor().getMaxErrorMessageLength())));
            } else {
                eventBuilder.status(ExecutionResultStatus.SUCCEEDED)
                        .resultCode(result.getCode());
            }
        } catch (TimeoutException ex) {
            if (future != null) {
                future.cancel(true);
            }
            eventBuilder.status(ExecutionResultStatus.TIMED_OUT)
                    .resultCode("TIMEOUT")
                    .errorMessage("Execution exceeded configured timeout");
        } catch (InterruptedException ex) {
            if (future != null) {
                future.cancel(true);
            }
            Thread.currentThread().interrupt();
            eventBuilder.status(ExecutionResultStatus.FAILED)
                    .resultCode("INTERRUPTED")
                    .errorMessage("Executor thread was interrupted");
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause() == null ? ex : ex.getCause();
            eventBuilder.status(ExecutionResultStatus.FAILED)
                    .resultCode(cause.getClass().getSimpleName())
                    .errorMessage(DesensitizeUtil.sanitizeErrorMessage(cause.getMessage(),
                            Math.max(64, properties.getExecutor().getMaxErrorMessageLength())));
            log.error("Scheduler execution failed, executionId={}, jobCode={}, errorType={}",
                    command.executionId(), command.jobCode(), cause.getClass().getName());
        } catch (RejectedExecutionException ex) {
            eventBuilder.status(ExecutionResultStatus.FAILED)
                    .resultCode("SUBMISSION_REJECTED")
                    .errorMessage("Scheduler virtual thread task was rejected");
            log.warn("Scheduler execution was rejected, executionId={}, jobCode={}",
                    command.executionId(), command.jobCode());
        } catch (RuntimeException ex) {
            eventBuilder.status(ExecutionResultStatus.FAILED)
                    .resultCode(ex.getClass().getSimpleName())
                    .errorMessage(DesensitizeUtil.sanitizeErrorMessage(ex.getMessage(),
                            Math.max(64, properties.getExecutor().getMaxErrorMessageLength())));
            log.error("Scheduler execution preparation failed, executionId={}, jobCode={}, errorType={}",
                    command.executionId(), command.jobCode(), ex.getClass().getName());
        }
        JobExecutionResultEvent event = eventBuilder.finishedAt(Instant.now()).build();
        resultReporter.report(event);
        log.info("Scheduler execution finished, executionId={}, jobCode={}, status={}, executorInstance={}",
                command.executionId(), command.jobCode(), event.status(), instanceId);
    }

    /**
     * 在任务时限内等待执行完成。
     *
     * @param future 异步任务句柄
     * @param commandTimeoutMs 命令超时毫秒数
     * @return 任务执行结果
     */
    private JobResult waitFor(Future<JobResult> future, long commandTimeoutMs)
            throws InterruptedException, ExecutionException, TimeoutException {
        long timeoutMs = commandTimeoutMs > 0 ? commandTimeoutMs : properties.getExecutor().getDefaultTimeoutMs();
        if (timeoutMs <= 0) {
            return future.get();
        }
        return future.get(timeoutMs, TimeUnit.MILLISECONDS);
    }

    /**
     * 校验调度执行请求。
     *
     * @param command 执行命令
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private void validate(JobExecutionCommand command) {
        if (command == null || blank(command.executionId()) || blank(command.jobCode())
                || blank(command.applicationName()) || blank(command.handlerName())) {
            throw new IllegalArgumentException("Scheduler execution command is incomplete");
        }
        String localApp = properties.getExecutor().getApplicationName();
        if (!blank(localApp) && !localApp.equals(command.applicationName())) {
            throw new IllegalArgumentException("Scheduler command target application does not match local application");
        }
    }

    /**
     * 确定当前执行器的实例标识。
     *
     * @return 执行器实例标识
     */
    private String resolveInstanceId() {
        if (!blank(properties.getExecutor().getInstanceId())) {
            return properties.getExecutor().getInstanceId();
        }
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception ex) {
            return "unknown-instance";
        }
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
