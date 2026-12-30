package com.peach.redis.manager;

import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.ArrayList;

import java.util.UUID;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * 失效意图随业务提交。成功后批量删除记录，进程退出或重试超时后由同应用实例再次领取。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 12:00
 */
@Slf4j
public final class CacheInvalidations {
    private final JdbcTemplate jdbc;
    private final ArrayBlockingQueue<String> completed = new ArrayBlockingQueue<>(4096);

    public CacheInvalidations(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    void enqueue(String app, String scope, String key, BiConsumer<String, String> action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()
                || !TransactionSynchronizationManager.hasResource(jdbc.getDataSource())
                || TransactionSynchronizationManager.isCurrentTransactionReadOnly()) {
            throw new IllegalStateException("Cache invalidation requires the active business JDBC transaction");
        }
        Batch batch = null;
        for (TransactionSynchronization sync : TransactionSynchronizationManager.getSynchronizations()) {
            if (sync instanceof Batch candidate && candidate.owner() == this) {
                batch = candidate;
                break;
            }
        }
        if (batch == null) {
            batch = new Batch(action);
            TransactionSynchronizationManager.registerSynchronization(batch);
        }
        batch.register(app, scope, key);
    }

    /**
     * 按实际事务归并重复操作。独立事务挂起外层同步器，保存点回滚时丢弃未提交的登记。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/30 12:00
     */
    private final class Batch implements TransactionSynchronization {
        private final BiConsumer<String, String> action;
        private final Map<String, String[]> entries = new LinkedHashMap<>();
        private final Map<Object, Integer> checkpoints = new java.util.IdentityHashMap<>();

        private Batch(BiConsumer<String, String> action) {
            this.action = action;
        }

        private CacheInvalidations owner() {
            return CacheInvalidations.this;
        }

        @Override
        public int getOrder() {
            return Integer.MAX_VALUE - 1;
        }

        @Override
        public void savepoint(Object savepoint) {
            checkpoints.put(savepoint, entries.size());
        }

        @Override
        public void savepointRollback(Object savepoint) {
            int keep = checkpoints.getOrDefault(savepoint, 0);
            entries.keySet().stream().skip(keep).toList().forEach(entries::remove);
        }

        private void register(String app, String scope, String key) {
            String address = scope + ":" + Objects.toString(key, "");
            if (entries.containsKey(address) || entries.containsKey(scope + ":")) {
                return;
            }
            String id = UUID.randomUUID().toString();
            jdbc.update("""
                    INSERT INTO PEACH_CACHE_INVALIDATION (ID, APPLICATION_NAME, CACHE_SCOPE, CACHE_KEY, NEXT_RETRY_TIME)
                    VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP(3) + INTERVAL 5 SECOND)
                    """, id, app, scope, key);
            entries.put(address, new String[]{id, scope, key});
        }

        @Override
        public void afterCommit() {
            for (String[] event : entries.values()) {
                deliver(event[0], event[1], event[2], action);
            }
        }
    }

    private void deliver(String id, String scope, String key, BiConsumer<String, String> action) {
        try {
            action.accept(scope, key);
            // 提交回调仍持有原事务连接。确认队列饱和或实例退出时，数据库记录允许重新失效。
            if (!completed.offer(id)) {
                log.warn("Cache acknowledgement deferred, event={}", id);
            }
        } catch (RuntimeException failure) {
            log.warn("Cache invalidation pending, event={}, reason={}", id, failure.getClass().getSimpleName());
        }
    }

    void retry(String app, BiConsumer<String, String> action) {
        var ids = new ArrayList<String>();
        completed.drainTo(ids);
        if (!ids.isEmpty()) {
            jdbc.batchUpdate("DELETE FROM PEACH_CACHE_INVALIDATION WHERE ID = ?", ids, 128,
                    (statement, id) -> statement.setString(1, id));
        }
        var due = jdbc.query("""
                SELECT ID, CACHE_SCOPE, CACHE_KEY FROM PEACH_CACHE_INVALIDATION
                WHERE APPLICATION_NAME = ? AND IS_DELETE = 0 AND NEXT_RETRY_TIME <= CURRENT_TIMESTAMP(3)
                ORDER BY NEXT_RETRY_TIME LIMIT 64
                """, (rs, row) -> new String[]{rs.getString(1), rs.getString(2), rs.getString(3)}, app);
        for (String[] event : due) {
            int claimed = jdbc.update("""
                    UPDATE PEACH_CACHE_INVALIDATION SET NEXT_RETRY_TIME = TIMESTAMPADD(SECOND,
                    LEAST(300, 10 * (RETRY_COUNT + 1)), CURRENT_TIMESTAMP(3)), RETRY_COUNT = RETRY_COUNT + 1
                    WHERE ID = ? AND IS_DELETE = 0 AND NEXT_RETRY_TIME <= CURRENT_TIMESTAMP(3)
                    """, event[0]);
            if (claimed == 1) {
                deliver(event[0], event[1], event[2], action);
            }
        }
    }
}
