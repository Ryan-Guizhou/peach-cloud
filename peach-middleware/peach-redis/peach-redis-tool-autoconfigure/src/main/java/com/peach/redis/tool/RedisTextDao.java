package com.peach.redis.tool;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 读写跨服务共享的原始 UTF-8 文本，避免对象模板给 JSON 再增加一层引号。
 * 与 RedisDao 共用应用连接工厂，调用方负责业务键和脚本语义。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27 00:00
 */
@RequiredArgsConstructor
public class RedisTextDao {
    /**
     * 整体替换集合内容的脚本。
     */
    private static final RedisScript<Long> REPLACE_SET = new DefaultRedisScript<>("""
            redis.call('DEL', KEYS[1])
            for i = 1, #ARGV do redis.call('SADD', KEYS[1], ARGV[i]) end
            return #ARGV
            """, Long.class);
    /**
     * 只更新已有哈希的脚本。
     */
    private static final RedisScript<Long> UPDATE_EXISTING_HASH = new DefaultRedisScript<>("""
            if redis.call('EXISTS', KEYS[1]) == 0 then return 0 end
            redis.call('HSET', KEYS[1], ARGV[1], ARGV[2])
            return 1
            """, Long.class);
    /**
     * 整体替换哈希内容的脚本。
     */
    private static final RedisScript<Long> REPLACE_HASH = new DefaultRedisScript<>("""
            redis.call('DEL', KEYS[1])
            for i = 1, #ARGV, 2 do redis.call('HSET', KEYS[1], ARGV[i], ARGV[i+1]) end
            return #ARGV
            """, Long.class);

    private final StringRedisTemplate template;

    /**
     * 删除单个精确键。
     */
    public boolean delete(String key) {
        return Boolean.TRUE.equals(template.delete(key));
    }

    /**
     * 仅更新指定字段，保留其他字段及原有过期时间。
     */
    public void putHashField(String key, String field, String value) {
        template.opsForHash().put(key, field, value);
    }

    /**
     * 原子检查哈希是否存在并更新字段，不重建已失效的缓存。
     */
    public boolean putHashFieldIfPresent(String key, String field, String value) {
        Long updated = execute(UPDATE_EXISTING_HASH, List.of(key), field, value);
        return Objects.requireNonNull(updated, "Redis hash update was not confirmed") == 1L;
    }

    /**
     * 读取单个文本字段，不存在时返回 null。
     */
    public String hashField(String key, String field) {
        return template.<String, String>opsForHash().get(key, field);
    }

    /**
     * 单键原子替换有限规模的集合，空集合删除键，非空集合不继承旧过期时间。
     */
    public void replaceSet(String key, Set<String> members) {
        replace(REPLACE_SET, key, members.toArray(String[]::new));
    }

    /**
     * 单键原子替换文本哈希，清除旧字段及旧过期时间。
     */
    public void replaceHash(String key, Map<String, String> fields) {
        String[] arguments = new String[fields.size() * 2];
        int index = 0;
        for (var field : fields.entrySet()) {
            arguments[index++] = field.getKey();
            arguments[index++] = field.getValue();
        }
        replace(REPLACE_HASH, key, arguments);
    }

    /**
     * 按文本键替换已有内容。
     *
     * @param script 脚本文本
     * @param key 业务键
     * @param arguments 脚本参数
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    private void replace(RedisScript<Long> script, String key, String[] arguments) {
        for (String argument : arguments) {
            Objects.requireNonNull(argument, "Redis text argument is required");
        }
        Long written = execute(script, List.of(key), arguments);
        if (written == null || written != arguments.length) {
            throw new IllegalStateException("Redis replacement was not confirmed");
        }
    }

    /**
     * 精确读取文本，键不存在时返回 null，不能将连接异常当成未命中。
     */
    public String get(String key) {
        return template.opsForValue().get(key);
    }

    /**
     * 发布原始文本，订阅者数量不代表业务处理完成。
     */
    public Long publish(String channel, String message) {
        return template.convertAndSend(channel, message);
    }

    /**
     * 使用统一的字符串序列化器执行应用定义的脚本，多键操作须满足集群同槽要求。
     */
    public <T> T execute(RedisScript<T> script, List<String> keys, String... arguments) {
        return template.execute(script, keys, (Object[]) arguments);
    }
}
