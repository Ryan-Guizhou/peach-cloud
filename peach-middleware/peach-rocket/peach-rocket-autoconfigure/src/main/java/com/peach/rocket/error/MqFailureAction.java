package com.peach.rocket.error;

/**
 * 指示消费失败后的重试或终止策略。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/26 00:00
 */
public enum MqFailureAction {

    /**
     * 交由 RocketMQ 重试。
     */
    RETRY,

    /**
     * 跳过重试并确认消费成功。
     */
    SKIP
}
