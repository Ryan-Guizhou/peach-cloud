package com.peach.scheduler.quickstart.example;

import com.peach.scheduler.core.PeachJobExecutor;
import com.peach.scheduler.model.ExecutionResultStatus;
import com.peach.scheduler.quickstart.config.DemoExecutionLeaseClient;
import com.peach.scheduler.quickstart.config.DemoExecutionResultReporter;
import com.peach.scheduler.quickstart.job.DemoCleanupJob;
import com.peach.scheduler.transport.JobExecutionCommand;
import com.peach.scheduler.transport.JobExecutionResultEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/**
 * 走完整执行侧：{@code command -> PeachJobExecutor -> claim -> handler -> reporter}。
 *
 * 不投递真实 MQ；Consumer 仅在 {@code peach.rocket.enabled=true} 时作为生产接线样例存在。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 19:00
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "peach.scheduler.quickstart.local-mode", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class ExecutorOrchestrationExample {

    /**
     * 编排示例的执行时限（毫秒）。
     */
    private static final long TIMEOUT_MS = 5_000L;

    private final PeachJobExecutor peachJobExecutor;
    private final DemoCleanupJob demoCleanupJob;
    private final DemoExecutionLeaseClient leaseClient;
    private final DemoExecutionResultReporter resultReporter;

    /**
     * Claim 成功后执行 Handler 并上报结果。
     *
     * @param executionId 演示用执行标识
     * @return 编排观察结果
     */
    public OrchestrationObservation runWhenClaimed(String executionId) {
        return execute(executionId, true);
    }

    /**
     * Claim 失败时丢弃命令：Handler 不执行，也不上报结果。
     *
     * @param executionId 演示用执行标识
     * @return 编排观察结果
     */
    public OrchestrationObservation skipWhenClaimRejected(String executionId) {
        return execute(executionId, false);
    }

    /**
     * 执行一次任务认领与处理流程。
     *
     * @param executionId 执行实例标识
     * @param allowClaim 是否允许认领
     * @return 任务编排观测值
     */
    private OrchestrationObservation execute(String executionId, boolean allowClaim) {
        leaseClient.setAllow(allowClaim);
        demoCleanupJob.reset();
        resultReporter.reset();
        peachJobExecutor.execute(command(executionId));
        JobExecutionResultEvent event = resultReporter.lastEvent();
        OrchestrationObservation observed = new OrchestrationObservation(
                demoCleanupJob.executeCount(),
                demoCleanupJob.lastExecutionId(),
                resultReporter.events().size(),
                event == null ? null : event.status(),
                event == null ? null : event.resultCode());
        log.info("executor orchestration, executionId={}, claimed={}, handlerRuns={}, reports={}, status={}",
                executionId, allowClaim, observed.getHandlerRuns(), observed.getReportCount(), observed.getStatus());
        return observed;
    }

    /**
     * 创建示例任务执行命令。
     *
     * @param executionId 执行实例标识
     * @return 执行命令
     */
    private static JobExecutionCommand command(String executionId) {
        return new JobExecutionCommand(
                executionId,
                DemoCleanupJob.HANDLER_NAME,
                JobHandlerExecuteExample.APPLICATION_NAME,
                DemoCleanupJob.HANDLER_NAME,
                "{}",
                TIMEOUT_MS,
                1,
                "qs-executor-trace");
    }

    /**
     * {@link PeachJobExecutor#execute} 后的 Handler / 上报观察结果。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/11 19:00
     */
    public static final class OrchestrationObservation {

        private final int handlerRuns;
        private final String lastExecutionId;
        private final int reportCount;
        private final ExecutionResultStatus status;
        private final String resultCode;

        /**
         * 保存编排过程的观测数据。
         *
         * @param handlerRuns 处理器执行次数
         * @param lastExecutionId 最近执行标识
         * @param reportCount 上报次数
         * @param status 当前状态
         * @param resultCode 结果编码
         */
        public OrchestrationObservation(int handlerRuns, String lastExecutionId, int reportCount,
                                        ExecutionResultStatus status, String resultCode) {
            this.handlerRuns = handlerRuns;
            this.lastExecutionId = lastExecutionId;
            this.reportCount = reportCount;
            this.status = status;
            this.resultCode = resultCode;
        }

        public int getHandlerRuns() {
            return handlerRuns;
        }

        public String getLastExecutionId() {
            return lastExecutionId;
        }

        public int getReportCount() {
            return reportCount;
        }

        public ExecutionResultStatus getStatus() {
            return status;
        }

        public String getResultCode() {
            return resultCode;
        }
    }
}
