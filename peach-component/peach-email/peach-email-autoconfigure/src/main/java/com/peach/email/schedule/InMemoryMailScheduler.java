package com.peach.email.schedule;

import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * 基于 JDK 调度线程池的进程内延迟投递实现。
 *
 * <p>任务保存在内存中，应用重启后丢失；仅适合单实例或可接受重发补偿的场景。
 * 多实例部署应提供基于共享存储的 {@link MailScheduler} 实现，否则每个实例都会独立执行自己的任务。</p>
 *
 * <p>到点执行的是投递动作本身，执行异常记录后吞掉，避免调度线程因单个任务失败而终止。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 17:30
 */
@Slf4j
public class InMemoryMailScheduler implements MailScheduler {

    /**
     * 调度线程数量。投递任务本身会阻塞在网络 IO 上，因此不共用业务线程池。
     */
    private static final int SCHEDULER_THREADS = 2;

    private final ScheduledThreadPoolExecutor executor;

    private final ConcurrentMap<String, ScheduledFuture<?>> tasks = new ConcurrentHashMap<>();

    /**
     * 使用默认线程数创建调度器。
     */
    public InMemoryMailScheduler() {
        this.executor = new ScheduledThreadPoolExecutor(SCHEDULER_THREADS, runnable -> {
            Thread thread = new Thread(runnable, "peach-mail-scheduler");
            thread.setDaemon(true);
            return thread;
        });
        // 任务被取消后立即从队列移除，避免长期堆积。
        this.executor.setRemoveOnCancelPolicy(true);
    }

    @Override
    public void schedule(String taskId, Duration delay, Runnable task) {
        Objects.requireNonNull(taskId, "taskId");
        Objects.requireNonNull(task, "task");
        if (delay == null || delay.isNegative() || delay.isZero()) {
            throw new IllegalArgumentException("Email schedule delay must be positive");
        }
        ScheduledFuture<?> future = executor.schedule(() -> {
            tasks.remove(taskId);
            try {
                task.run();
            } catch (RuntimeException exception) {
                log.error("Scheduled email task failed, taskId={}", taskId, exception);
            }
        }, delay.toMillis(), TimeUnit.MILLISECONDS);
        ScheduledFuture<?> previous = tasks.put(taskId, future);
        if (previous != null) {
            previous.cancel(false);
        }
    }

    @Override
    public boolean cancel(String taskId) {
        ScheduledFuture<?> future = tasks.remove(taskId);
        return future != null && future.cancel(false);
    }

    @Override
    public int pendingCount() {
        return tasks.size();
    }

    @Override
    public void close() {
        tasks.clear();
        executor.shutdownNow();
    }
}
