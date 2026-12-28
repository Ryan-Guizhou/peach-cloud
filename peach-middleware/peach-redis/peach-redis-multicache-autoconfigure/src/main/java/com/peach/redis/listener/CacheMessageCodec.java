package com.peach.redis.listener;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;

import java.io.IOException;

/**
 * 多级缓存 Pub/Sub 消息编解码。
 * 缓存同步消息使用固定类型 JSON，不走 RedisTemplate 的多态 {@code @class} 序列化。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/10 00:00
 */
public final class CacheMessageCodec {

    /**
     * 编解码跨节点缓存消息的映射器。
     */
    private static final ObjectMapper OBJECT_MAPPER = JsonMapper.builder().build();

    private CacheMessageCodec() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 将缓存变更通知编码为发布数据。
     *
     * @param message 消息内容
     * @return 缓存通知字节
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    public static byte[] serialize(CacheMessage message) {
        try {
            // 同 Java 历史序列化：广播仅清除远端缓存名对应的全部 L1，不传输业务 Key。
            // 避免复杂对象键的类型丢失、反序列化不匹配或隐私信息泄漏。
            return OBJECT_MAPPER.writeValueAsBytes(new CacheMessage(message.cacheName(), null, message.sender()));
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to serialize cache message", exception);
        }
    }

    /**
     * 从发布数据还原缓存失效通知。
     *
     * @param body 消息体
     * @return 失效消息
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    public static CacheMessage deserialize(byte[] body) {
        if (body == null || body.length == 0) {
            return null;
        }
        try {
            return OBJECT_MAPPER.readValue(body, CacheMessage.class);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to deserialize cache message", exception);
        }
    }
}
