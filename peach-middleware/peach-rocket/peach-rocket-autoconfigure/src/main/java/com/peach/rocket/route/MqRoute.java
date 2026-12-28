package com.peach.rocket.route;

/**
 * MQ路由。
 * 该模型表示一次消息发送在路由解析后的最终结果。发送端会根据这里的 topic、tag 和 key 继续构建
 * 标准消息信封，并调用 RocketMQ 原生 API 完成投递。
 *
 * @param topic 消息主题
 * @param tag 消息标签
 * @param key 业务消息键
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/26 00:00
 */
public record MqRoute(String topic, String tag, String key) {
}
