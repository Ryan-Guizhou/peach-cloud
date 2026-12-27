package com.peach.redis.tool;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import java.util.List;

/**
 * 读写跨服务共享的原始 UTF-8 文本，避免对象模板给 JSON 再增加一层引号。
 * 与 RedisDao 共用应用连接工厂，调用方负责业务键和脚本语义。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27
 */
@RequiredArgsConstructor
public class RedisTextDao {
    private final StringRedisTemplate template;

    /** 精确读取文本，键不存在时返回 null，不能将连接异常当成未命中。 */
    public String get(String key) {
        return template.opsForValue().get(key);
    }

    /** 发布原始文本，订阅者数量不代表业务处理完成。 */
    public Long publish(String channel, String message) {
        return template.convertAndSend(channel, message);
    }

    /** 使用统一的字符串序列化器执行应用定义的脚本，多键操作须满足集群同槽要求。 */
    public <T> T execute(RedisScript<T> script, List<String> keys, String... arguments) {
        return template.execute(script, keys, (Object[]) arguments);
    }
}
