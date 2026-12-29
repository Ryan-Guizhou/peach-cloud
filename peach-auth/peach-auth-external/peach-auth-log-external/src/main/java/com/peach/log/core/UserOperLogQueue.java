package com.peach.log.core;

import com.peach.common.util.desensitize.DesensitizeUtil;
import com.peach.log.vo.UserOperLogVO;
import io.micrometer.core.instrument.Metrics;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 按请求顺序暂存操作审计记录，限定单进程积压和请求线程等待时间。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/3/15 0:27
 */
@Slf4j
public class UserOperLogQueue {

    /**
     * 单进程最多暂存五十个常规批次，待重试批次由消费任务单独持有。
     */
    private static final int CAPACITY = 10_000;

    /**
     * 业务线程在队列满时的最大额外等待毫秒数。
     */
    private static final long OFFER_MILLIS = 20;

    /**
     * 单例在告警间隔初始化后创建，确保启动时首次入队失败即可告警。
     */
    private static final UserOperLogQueue INSTANCE = new UserOperLogQueue();

    /**
     * 持续饱和时限制告警频次，指标仍逐条记录。
     */
    private static final long WARN_INTERVAL_NANOS = TimeUnit.SECONDS.toNanos(30);

    private final BlockingQueue<UserOperLogVO> operLogQueue = new LinkedBlockingQueue<>(CAPACITY);

    private final AtomicLong lastWarning = new AtomicLong(System.nanoTime() - WARN_INTERVAL_NANOS);

    private final AtomicLong missed = new AtomicLong();

    private UserOperLogQueue() {
    }

    public static UserOperLogQueue getInstance() {
        return INSTANCE;
    }

    /**
     * 短时等待入队，超时或中断仅记录未入队数量，保持业务请求可继续处理。
     *
     * @param userOperLog 已脱敏的操作审计记录
     */
    public void addOperLogQueue(UserOperLogVO userOperLog) {
        try {
            if (!operLogQueue.offer(userOperLog, OFFER_MILLIS, TimeUnit.MILLISECONDS)) {
                recordMiss("full");
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            recordMiss("interrupted");
        }
    }

    /**
     * 逐条统计未入队记录并合并告警，避免持续拥塞时输出大量重复日志。
     *
     * @param reason 固定的拒绝原因，区分满载和中断
     */
    private void recordMiss(String reason) {
        long count = missed.incrementAndGet();
        RuntimeException metricFailure = null;
        try {
            Metrics.counter("peach.audit.not.enqueued", "reason", reason).increment();
        } catch (RuntimeException failure) {
            metricFailure = failure;
        }
        long previous = lastWarning.get();
        long now = System.nanoTime();
        if (now - previous >= WARN_INTERVAL_NANOS && lastWarning.compareAndSet(previous, now)) {
            if (metricFailure != null) {
                log.warn("Operation audit enqueue and metric update failed, reason={}, queueSize={}, totalMissed={}",
                        reason, operLogQueue.size(), count, DesensitizeUtil.forLog(metricFailure));
                return;
            }
            log.warn("Operation audit enqueue failed, reason={}, queueSize={}, totalMissed={}",
                    reason, operLogQueue.size(), count);
        }
    }

    /**
     * 取走当前队列中的全部记录，保留消费者手中的重试批次。
     *
     * @return 本次排出的记录
     */
    public List<UserOperLogVO> getAllUserOperLog() {
        List<UserOperLogVO> resultList = new ArrayList<>();
        operLogQueue.drainTo(resultList);
        return resultList;
    }

    /**
     * 按队列顺序取出一个批次，失败重试由消费者负责。
     *
     * @param maximum 最多取出条数
     * @return 已从队列移除的记录
     */
    public List<UserOperLogVO> drainBatch(int maximum) {
        List<UserOperLogVO> rows = new ArrayList<>();
        operLogQueue.drainTo(rows, maximum);
        return rows;
    }

    public int size() {
        return operLogQueue.size();
    }
}
