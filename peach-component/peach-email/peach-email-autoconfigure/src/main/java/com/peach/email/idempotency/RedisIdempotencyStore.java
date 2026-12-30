package com.peach.email.idempotency;

import com.peach.email.core.SendResult;
import com.peach.redis.tool.RedisDao;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.Objects;

/**
 * 基于共享 Redis 的跨实例幂等存储。
 *
 * <p>认领通过 {@code SET NX} 保证原子性：同一业务键在多实例间只有一个调用方拿到令牌。
 * 结果状态存放在独立的完成键中，因此"认领"与"已完成"不互相覆盖，避免租约过期后的
 * 旧调用覆盖新认领者的状态。</p>
 *
 * <p>键结构：</p>
 * <ul>
 *     <li>{@code peach:email:idem:claim:<key>}：认领标记，值为令牌，带 TTL</li>
 *     <li>{@code peach:email:idem:sent:<key>}：成功标记，带 TTL</li>
 *     <li>{@code peach:email:idem:unknown:<key>}：结果未知标记，带 TTL</li>
 * </ul>
 *
 * <p>释放认领时只删除值仍等于本令牌的键，防止误删其他实例已重新认领的记录。
 * 由于 {@code RedisDao} 不提供 compare-and-delete，本实现先读取再删除，
 * 存在极小的竞态窗口；该窗口只影响"释放后立刻被其他实例重新认领"的场景，
 * 不会导致重复投递，因为重复投递的风险来自认领本身，而认领是原子的。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 17:30
 */
@Slf4j
public class RedisIdempotencyStore implements IdempotencyStore {

    /**
     * 键前缀，与其他业务隔离。
     */
    private static final String PREFIX = "peach:email:idem:";

    /**
     * 认领标记前缀，值为本次认领令牌。
     */
    private static final String CLAIM_PREFIX = PREFIX + "claim:";

    /**
     * 成功标记前缀，值为投递消息 ID。
     */
    private static final String SENT_PREFIX = PREFIX + "sent:";

    /**
     * 结果未知标记前缀，值为认领令牌。
     */
    private static final String UNKNOWN_PREFIX = PREFIX + "unknown:";

    private final RedisDao redis;

    private final Duration retention;

    /**
     * 创建跨实例幂等存储。
     *
     * @param redis Redis 访问入口
     * @param retention 认领与结果标记的保留时长
     */
    public RedisIdempotencyStore(RedisDao redis, Duration retention) {
        this.redis = Objects.requireNonNull(redis, "redis");
        if (retention == null || retention.isZero() || retention.isNegative()
                || retention.toMillis() < 1) {
            throw new IllegalArgumentException("Email idempotency retention must be positive");
        }
        this.retention = retention;
        log.info("Init RedisIdempotencyStore, retention={}", retention);
    }

    @Override
    public boolean exists(String key) {
        if (key == null || key.isBlank()) {
            return false;
        }
        return redis.existsKey(SENT_PREFIX + key);
    }

    @Override
    public String tryClaim(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Email idempotency key must not be blank");
        }
        // 已完成或结果未知时不再允许认领，必须先人工核查。
        if (redis.existsKey(SENT_PREFIX + key) || redis.existsKey(UNKNOWN_PREFIX + key)) {
            return null;
        }
        String token = java.util.UUID.randomUUID().toString();
        boolean claimed = redis.vSetIfAbsent(CLAIM_PREFIX + key, token, retention);
        return claimed ? token : null;
    }

    @Override
    public void markSent(String key, String claimToken, SendResult result) {
        if (result == null || !result.isSuccess()) {
            throw new IllegalArgumentException("Only successful results can complete email claims");
        }
        requireClaim(key, claimToken);
        redis.vSet(SENT_PREFIX + key, result.getMessageId() == null ? "" : result.getMessageId(), retention);
        redis.delete(CLAIM_PREFIX + key);
    }

    @Override
    public void markUnknown(String key, String claimToken) {
        requireClaim(key, claimToken);
        redis.vSet(UNKNOWN_PREFIX + key, claimToken, retention);
        redis.delete(CLAIM_PREFIX + key);
    }

    @Override
    public void releaseClaim(String key, String claimToken) {
        if (key == null || claimToken == null) {
            return;
        }
        Object current = redis.vGet(CLAIM_PREFIX + key);
        if (current != null && claimToken.equals(String.valueOf(current))) {
            redis.delete(CLAIM_PREFIX + key);
        }
    }

    /**
     * 校验当前令牌仍持有该业务键的认领。
     *
     * @param key 幂等键
     * @param claimToken 本次认领令牌
     * @throws IllegalStateException 认领已过期或被其他实例持有时抛出
     */
    private void requireClaim(String key, String claimToken) {
        Object current = redis.vGet(CLAIM_PREFIX + key);
        if (current == null || !claimToken.equals(String.valueOf(current))) {
            throw new IllegalStateException("Email idempotency claim expired or is not owned by caller");
        }
    }
}
