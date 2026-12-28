package com.peach.rocket.outbox;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.util.StringUtils;
import lombok.extern.slf4j.Slf4j;

/**
 * 单 JVM 开发环境 Outbox，提供有限容量、租约认领和终态惰性回收。
 *
 * 仅是进程内 at-least-once 实现，进程退出后所有消息丢失。生产业务必须配置
 * 具备跨实例事务和认领持久性的 MqOutboxStore；容量耗尽时拒绝新消息而不丢弃未发送的消息。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/26 00:00
 */
@Slf4j
public class InMemoryMqOutboxStore implements MqOutboxStore {

    /**
     * 内存待发事件的默认容量。
     */
    private static final int DEFAULT_MAX_ENTRIES = 1024;
    /**
     * 单条待发事件默认字节上限。
     */
    private static final int DEFAULT_MAX_PAYLOAD_BYTES = 65536;
    /**
     * 扫描待发事件的单批条数上限。
     */
    private static final int MAX_BATCH_SIZE = 500;
    /**
     * 投递尝试次数上限。
     */
    private static final int MAX_ATTEMPTS = 20;
    /**
     * 已处理事件的默认保留时间。
     */
    private static final Duration DEFAULT_RETENTION = Duration.ofHours(24);
    /**
     * 认领待发事件的默认租约时长。
     */
    private static final Duration DEFAULT_LEASE = Duration.ofMinutes(5);

    private final Map<String, Entry> events = new ConcurrentHashMap<>();
    private final Object saveLock = new Object();
    private final int maxEntries;
    private final int maxPayloadBytes;
    private final Duration retention;
    private final Duration lease;
    private final Clock clock;

    public InMemoryMqOutboxStore() {
        this(DEFAULT_MAX_ENTRIES, DEFAULT_MAX_PAYLOAD_BYTES, DEFAULT_RETENTION, DEFAULT_LEASE);
    }

    public InMemoryMqOutboxStore(int maxEntries, int maxPayloadBytes, Duration retention, Duration lease) {
        this(maxEntries, maxPayloadBytes, retention, lease, Clock.systemUTC());
    }

    /**
     * 注入时钟便于确定性验证过期、重试及租约保护。
     */
    InMemoryMqOutboxStore(int maxEntries, int maxPayloadBytes, Duration retention, Duration lease, Clock clock) {
        if (maxEntries < 1 || maxPayloadBytes < 1 || retention == null || retention.isNegative()
                || retention.isZero() || lease == null || lease.isNegative() || lease.isZero()) {
            throw new IllegalArgumentException("Invalid in-memory Outbox capacity or durations");
        }
        this.maxEntries = maxEntries;
        this.maxPayloadBytes = maxPayloadBytes;
        this.retention = retention;
        this.lease = lease;
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public void saveStandalone(MqOutboxEvent event) {
        save(event);
    }

    @Override
    public void save(MqOutboxEvent event) {
        Objects.requireNonNull(event, "event");
        if (!StringUtils.hasText(event.messageId())
                || event.body() == null || event.body().length > maxPayloadBytes) {
            throw new IllegalArgumentException("Invalid in-memory Outbox ID or payload size");
        }
        Instant now = clock.instant();
        synchronized (saveLock) {
            if (events.containsKey(event.messageId())) {
                throw new IllegalStateException("Duplicate in-memory Outbox message ID");
            }
            if (events.size() >= maxEntries) {
                evictExpiredTerminal(now);
            }
            if (events.size() >= maxEntries) {
                log.warn("[mq-outbox] in-memory capacity reached. maxEntries={} retainedEntries={}",
                        maxEntries, events.size());
                throw new IllegalStateException("In-memory Outbox capacity reached; configure a durable store");
            }
            events.put(event.messageId(), new Entry(event, null, null, now, now));
        }
    }

    // 每一条消息执行一次原子状态转换，多个 Dispatcher 不会认领相同的活跃租约。
    @Override
    public List<MqOutboxClaim> claimPending(int batchSize) {
        if (batchSize <= 0) {
            throw new IllegalArgumentException("Outbox batch size must be positive");
        }
        Instant now = clock.instant();
        List<MqOutboxClaim> claims = new ArrayList<>();
        for (String id : events.keySet()) {
            if (claims.size() >= Math.min(batchSize, MAX_BATCH_SIZE)) {
                break;
            }
            AtomicReference<MqOutboxClaim> claimed = new AtomicReference<>();
            events.computeIfPresent(id, (key, previous) -> {
                if (!ready(previous, now) && !expiredLease(previous, now)) {
                    return previous;
                }
                if (expiredLease(previous, now)) {
                    int attempts = Math.min(MAX_ATTEMPTS, previous.event().retryCount()+1);
                    if (attempts >= MAX_ATTEMPTS) {
                        return new Entry(previous.event().withRetryCount(attempts).withStatus(MqOutboxStatus.FAILED), null, null, now, now);
                    }
                    previous = new Entry(previous.event().withRetryCount(attempts), previous.claimToken(), previous.claimedAt(), previous.updatedAt(), previous.nextAttemptAt());
                }
                String token = UUID.randomUUID().toString();
                MqOutboxEvent sending = previous.event().withStatus(MqOutboxStatus.SENDING);
                claimed.set(new MqOutboxClaim(sending, token));
                return new Entry(sending, token, now, now, now);
            });
            if (claimed.get() != null) {
                claims.add(claimed.get());
            }
        }
        return claims;
    }

    @Override
    public void markSent(MqOutboxClaim claim) {
        updateClaim(claim, true);
    }

    @Override
    public void markFailed(MqOutboxClaim claim) {
        updateClaim(claim, false);
    }

    /**
     * 校验持有权并更新认领状态。
     *
     * @param claim 认领凭据
     * @param sent 发送状态
     * @throws IllegalArgumentException 输入不满足操作要求
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    private void updateClaim(MqOutboxClaim claim, boolean sent) {
        Objects.requireNonNull(claim, "claim");
        if (!StringUtils.hasText(claim.claimToken())) {
            throw new IllegalArgumentException("In-memory Outbox requires a claim token");
        }
        Instant now = clock.instant();
        AtomicBoolean updated = new AtomicBoolean();
        events.computeIfPresent(claim.event().messageId(), (id, previous) -> {
            if (previous.event().status() != MqOutboxStatus.SENDING
                    || !claim.claimToken().equals(previous.claimToken())
                    || expiredLease(previous, now)) {
                return previous;
            }
            updated.set(true);
            if (sent) {
                return new Entry(previous.event().withStatus(MqOutboxStatus.SENT),
                        null, null, now, now);
            }
            int attempts = previous.event().retryCount() + 1;
            MqOutboxStatus status = attempts >= MAX_ATTEMPTS ? MqOutboxStatus.FAILED : MqOutboxStatus.RETRY;
            long seconds = Math.min(300L, 1L << Math.min(20, attempts - 1));
            return new Entry(previous.event().withRetryCount(attempts).withStatus(status),
                    null, null, now, status == MqOutboxStatus.FAILED ? now : now.plusSeconds(seconds));
        });
        if (!updated.get()) {
            throw new IllegalStateException("In-memory Outbox claim is stale");
        }
    }

    @Override
    public boolean replay(String messageId) {
        // 只允许 FAILED -> RETRY，其他状态不改变。
        AtomicBoolean replayed = new AtomicBoolean();
        Instant now = clock.instant();
        events.computeIfPresent(messageId, (key, previous) -> {
            if (previous.event().status() != MqOutboxStatus.FAILED) {
                return previous;
            }
            replayed.set(true);
            return new Entry(previous.event().withRetryCount(0).withStatus(MqOutboxStatus.RETRY),
                    null, null, now, now);
        });
        return replayed.get();
    }

    @Override
    public boolean supportsOwnerFencing() {
        return true;
    }

    @Override
    public boolean supportsLeaseRenewal() {
        return true;
    }

    @Override
    public boolean renew(MqOutboxClaim claim) {
        Instant now = clock.instant();
        AtomicBoolean renewed = new AtomicBoolean();
        events.computeIfPresent(claim.event().messageId(), (id, old) -> {
            if (old.event().status() != MqOutboxStatus.SENDING || expiredLease(old, now)
                    || !Objects.equals(old.claimToken(), claim.claimToken()) || claim.claimToken() == null) {
                return old;
            }
            renewed.set(true);
            return new Entry(old.event(), old.claimToken(), now, now, old.nextAttemptAt());
        });
        return renewed.get();
    }

    @Override
    public int cleanupTerminal(int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("Cleanup limit must be positive");
        }
        int removed = 0;
        Instant now = clock.instant();
        for (var item : events.entrySet()) {
            Entry old = item.getValue();
            if ((old.event().status() == MqOutboxStatus.SENT || old.event().status() == MqOutboxStatus.FAILED)
                    && !old.updatedAt().plus(retention).isAfter(now) && events.remove(item.getKey(), old)) {
                if (++removed >= Math.min(limit, MAX_BATCH_SIZE)) {
                    break;
                }
            }
        }
        return removed;
    }

    /**
     * 判断事件是否达到投递条件。
     *
     * @param entry 事件条目
     * @param now 当前时间
     * @return 是否可投递
     */
    private boolean ready(Entry entry, Instant now) {
        return (entry.event().status() == MqOutboxStatus.INIT
                || entry.event().status() == MqOutboxStatus.RETRY)
                && !entry.nextAttemptAt().isAfter(now);
    }

    private boolean expiredLease(Entry entry, Instant now) {
        return entry.event().status() == MqOutboxStatus.SENDING
                && entry.claimedAt() != null && !entry.claimedAt().plus(lease).isAfter(now);
    }

    /**
     * 淘汰超过保留期的终态事件。
     *
     * @param now 当前时间
     */
    private void evictExpiredTerminal(Instant now) {
        for (Map.Entry<String, Entry> item : events.entrySet()) {
            Entry entry = item.getValue();
            if ((entry.event().status() == MqOutboxStatus.SENT
                    || entry.event().status() == MqOutboxStatus.FAILED)
                    && !entry.updatedAt().plus(retention).isAfter(now)) {
                events.remove(item.getKey(), entry);
            }
        }
    }

    /**
     * 关联待发事件与本次投递的处理状态。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/6/26 16:42
     */
    private record Entry(MqOutboxEvent event, String claimToken, Instant claimedAt,
                         Instant updatedAt, Instant nextAttemptAt) {
    }
}
