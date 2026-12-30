package com.peach.email.idempotency;

import com.peach.email.core.SendResult;

import java.util.UUID;

/**
 * 无操作幂等存储，用于未提供 Redis 时保持应用可启动。
 *
 * <p>该实现不做任何去重：{@link #tryClaim(String)} 总是返回新令牌，因此同一幂等键
 * 并发调用仍可能重复外发。仅在本地调试或明确接受重复风险的场景使用，
 * 生产环境必须提供基于共享存储的 {@link IdempotencyStore} 实现。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 18:30
 */
public class NoOpIdempotencyStore implements IdempotencyStore {

    /**
     * 判断幂等键是否已完成投递；无操作实现不记录状态。
     *
     * @param key 业务幂等键
     * @return 始终为 {@code false}
     */
    @Override
    public boolean exists(String key) {
        return false;
    }

    /**
     * 认领幂等键；无操作实现不做互斥。
     *
     * @param key 业务幂等键
     * @return 新生成的令牌
     */
    @Override
    public String tryClaim(String key) {
        return UUID.randomUUID().toString();
    }

    /**
     * 确认成功发送；无操作实现不持久化结果。
     *
     * @param key 幂等键
     * @param claimToken 本次认领令牌
     * @param result 成功投递结果
     */
    @Override
    public void markSent(String key, String claimToken, SendResult result) {
        // 无操作实现不保存结果。
    }

    /**
     * 标记结果未知；无操作实现不持久化状态。
     *
     * @param key 幂等键
     * @param claimToken 本次认领令牌
     */
    @Override
    public void markUnknown(String key, String claimToken) {
        // 无操作实现不保存状态。
    }

    /**
     * 释放认领；无操作实现无状态可释放。
     *
     * @param key 幂等键
     * @param claimToken 本次认领令牌
     */
    @Override
    public void releaseClaim(String key, String claimToken) {
        // 无操作实现无状态可释放。
    }
}
