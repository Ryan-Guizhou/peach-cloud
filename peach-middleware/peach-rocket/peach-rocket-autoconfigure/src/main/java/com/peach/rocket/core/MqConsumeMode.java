package com.peach.rocket.core;

/**
 * 决定消息在消费者之间的分发方式。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/26 00:00
 */
public enum MqConsumeMode {

    /**
     * 并发消费。
     */
    CONCURRENTLY,

    /**
     * 顺序消费。
     */
    ORDERLY
}
