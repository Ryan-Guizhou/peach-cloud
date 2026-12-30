package com.peach.email.idempotency;

import com.peach.email.core.SendResult;

/**
 * 邮件发送幂等存储契约。
 *
 * <p>外部 SMTP 调用不是可回滚操作，因此幂等必须以"先原子认领、再投递、最后按结果落状态"的方式实现。
 * 只允许认领者用同一令牌完成、标记未知或释放；这样租约过期后的旧调用不会覆盖新认领者的状态。</p>
 *
 * <p>默认实现只保证单 JVM 内原子性。多实例部署必须提供基于共享持久化存储的原子 CAS 实现，
 * 否则同键并发仍可能重复外发。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/9 15:18
 */
public interface IdempotencyStore {

    /**
     * 判断幂等键是否已完成成功投递。
     *
     * @param key 业务幂等键
     * @return 已成功投递时返回 {@code true}；不存在、在发送中或结果未知时返回 {@code false}
     */
    boolean exists(String key);

    /**
     * 原子认领待发送键。
     *
     * @param key 业务幂等键，不得为空白
     * @return 本次拥有者令牌；已发送、在发送中或状态未知时返回 {@code null}
     * @throws IllegalArgumentException 键为空白时抛出
     * @throws IllegalStateException 存储容量已满时抛出
     */
    String tryClaim(String key);

    /**
     * 确认成功发送。
     *
     * @param key 幂等键
     * @param claimToken 本次认领令牌
     * @param result 成功投递结果
     * @throws IllegalStateException 认领已过期或不归调用方持有时抛出
     */
    void markSent(String key, String claimToken, SendResult result);

    /**
     * 投递结果未知时保留保护性占用，禁止自动重发。
     *
     * @param key 幂等键
     * @param claimToken 本次认领令牌
     * @throws IllegalStateException 认领已过期或不归调用方持有时抛出
     */
    void markUnknown(String key, String claimToken);

    /**
     * 已确认未发送时释放本次认领，允许后续重新尝试。
     *
     * @param key 幂等键
     * @param claimToken 本次认领令牌
     */
    void releaseClaim(String key, String claimToken);
}
