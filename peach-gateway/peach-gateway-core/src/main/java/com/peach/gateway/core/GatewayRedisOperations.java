package com.peach.gateway.core;

import com.peach.common.constant.SaTokenConstant;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.core.script.RedisScript;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 复用网关 Lettuce 连接执行文本读取、权限集合查询和限流脚本，全程保留响应式错误信号。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27 00:00
 */
public class GatewayRedisOperations {
    private static final Jackson2JsonRedisSerializer<String> STRING_VALUE =
            new Jackson2JsonRedisSerializer<>(String.class);
    private final ReactiveStringRedisTemplate template;

    public GatewayRedisOperations(ReactiveStringRedisTemplate template) {
        this.template = template;
    }

    public Mono<String> get(String key) {
        return template.opsForValue().get(key).map(GatewayRedisOperations::decode);
    }

    public Mono<Boolean> isMember(String key, String member) {
        if (!key.startsWith(SaTokenConstant.USER_API_RESOURCE_CACHE_PREFIX)) {
            return template.opsForSet().isMember(key, member);
        }
        // 新权限按 RedisDao 的 JSON 字符串写入，历史权限为 UTF-8 原文。
        String encoded = new String(STRING_VALUE.serialize(member), StandardCharsets.UTF_8);
        return template.opsForSet().isMember(key, encoded)
                .flatMap(matched -> matched ? Mono.just(true) : template.opsForSet().isMember(key, member));
    }

    public Flux<String> members(String key) {
        Flux<String> members = template.opsForSet().members(key);
        return key.startsWith(SaTokenConstant.USER_API_RESOURCE_CACHE_PREFIX)
                ? members.map(GatewayRedisOperations::decode) : members;
    }

    private static String decode(String value) {
        return value.startsWith("\"") ? STRING_VALUE.deserialize(value.getBytes(StandardCharsets.UTF_8)) : value;
    }

    public <T> Flux<T> execute(RedisScript<T> script, List<String> keys, Object... arguments) {
        return template.execute(script, keys, arguments);
    }
}
