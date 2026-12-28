package com.peach.redis.stream;

import org.springframework.data.redis.connection.stream.ObjectRecord;

/**
 * 消息消费者。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/18 16:14
 */
@FunctionalInterface
public interface MessageConsumer {

    /**
     * 处理订阅端收到的消息。
     *
     * @param message 消息内容
     */
    void accept(ObjectRecord<String, String> message);
}
