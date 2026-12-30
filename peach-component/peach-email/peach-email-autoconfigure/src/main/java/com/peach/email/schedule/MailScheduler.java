package com.peach.email.schedule;

import java.time.Duration;

/**
 * 延迟投递调度契约。
 *
 * <p>定时发送必须由可持久化或至少可跨线程的调度器承接，不能在调用线程里 sleep：
 * 应用重启会丢失任务，长延迟还会占用线程。默认提供基于 JDK 调度线程池的进程内实现，
 * 多实例或需要跨重启存活的场景应替换为基于共享存储的实现（如 Redis 延迟队列）。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 17:30
 */
public interface MailScheduler extends AutoCloseable {

    /**
     * 在指定延迟后执行一次任务。
     *
     * @param taskId 任务标识，用于取消与幂等排查
     * @param delay 延迟时长，必须为正
     * @param task 到点执行的任务
     * @throws IllegalArgumentException 延迟非正或任务为空时抛出
     */
    void schedule(String taskId, Duration delay, Runnable task);

    /**
     * 尝试取消尚未执行的任务。
     *
     * @param taskId 任务标识
     * @return 成功取消返回 {@code true}；任务已执行或不存在返回 {@code false}
     */
    boolean cancel(String taskId);

    /**
     * 获取当前待执行任务数量，用于监控与排障。
     *
     * @return 待执行任务数量
     */
    int pendingCount();

    /**
     * 关闭调度器，未执行的任务不再运行。
     */
    @Override
    void close();
}
