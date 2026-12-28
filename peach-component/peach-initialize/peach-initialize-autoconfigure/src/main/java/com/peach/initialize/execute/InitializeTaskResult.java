package com.peach.initialize.execute;

import com.peach.initialize.base.InitializeFailurePolicy;

import java.time.Instant;

/**
 * 保存单次启动中一个任务的执行快照，仅保留失败类型。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/28 10:55
 */
public record InitializeTaskResult(String taskName, String type, int executeOrder, InitializeFailurePolicy failurePolicy,
                                   Status status, Instant startTime, Instant endTime, long durationMillis, String errorType) {

    /**
     * 区分未执行、执行中与终态，便于启动期间查询。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/28 10:55
     */
    public enum Status {
        /**
         * 已登记，等待本阶段调度。
         */
        PENDING,
        /**
         * 正在执行。
         */
        RUNNING,
        /**
         * 处理器已正常返回。
         */
        SUCCESS,
        /**
         * 处理器抛出异常。
         */
        FAILED,
        /**
         * 配置关闭或业务条件不满足。
         */
        SKIPPED
    }
}
