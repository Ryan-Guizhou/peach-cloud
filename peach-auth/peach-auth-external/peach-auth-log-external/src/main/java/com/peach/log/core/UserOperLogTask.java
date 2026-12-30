package com.peach.log.core;

import com.peach.common.util.desensitize.DesensitizeUtil;
import com.peach.log.vo.UserOperLogVO;
import io.micrometer.core.instrument.Metrics;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 每 5 秒异步刷库，每批最多 200 条；失败保留同一批次及稳定 ID，下一轮幂等重试。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 21:00
 */
@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class UserOperLogTask {

    /**
     * 每轮数据库批量写入上限。
     */
    private static final int BATCH_SIZE = 200;

    /**
     * 停机时限制额外刷写批次，避免无限重试。
     */
    private static final int SHUTDOWN_BATCHES = 5;

    private final IUserOperLogService userOperLogService;

    private volatile List<UserOperLogVO> pending = List.of();

    /**
     * 记录排队条数与失败待重试条数之和，避免取出失败批次后低估积压。
     */
    @PostConstruct
    void observeBacklog() {
        Metrics.gauge("peach.audit.backlog", this,
                task -> UserOperLogQueue.getInstance().size() + task.pending.size());
    }

    @Scheduled(fixedDelayString = "${peach.operation-log.flush-interval-millis:5000}")
    public void flushPendingLogs() {
        handleUserOperLog();
    }

    /**
     * 串行处理待重试批次，避免手动触发和调度并行导致重复消费。
     */
    public synchronized void handleUserOperLog() {
        if (pending.isEmpty()) {
            pending = UserOperLogQueue.getInstance().drainBatch(BATCH_SIZE);
        }

        if (pending.isEmpty()) {
            return;
        }

        try {
            userOperLogService.batchInsert(pending);
            pending = List.of();
        } catch (RuntimeException ex) {
            log.error("Operation audit batch retained for retry, count={}",
                    pending.size(), DesensitizeUtil.forLog(ex));
        }
    }

    /**
     * 停机时最多追加五批，失败后保留待写批次并报告剩余条数。
     */
    @PreDestroy
    public synchronized void flushOnShutdown() {
        UserOperLogQueue queue = UserOperLogQueue.getInstance();
        for (int batch = 0; batch < SHUTDOWN_BATCHES && (!pending.isEmpty() || queue.size() > 0); batch++) {
            handleUserOperLog();
            if (!pending.isEmpty()) {
                break;
            }
        }
        int remaining = pending.size() + queue.size();
        if (remaining > 0) {
            log.warn("Operation audit shutdown with unflushed entries, count={}", remaining);
        }
    }
}
