package com.peach.gateway.core;

import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * 复用网关 Lettuce 连接执行文本读取、权限集合查询和限流脚本，全程保留响应式错误信号。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27 00:00
 */
public class GatewayRedisOperations {
    private final ReactiveStringRedisTemplate template;

    public GatewayRedisOperations(ReactiveStringRedisTemplate template) {
        this.template = template;
    }

    public Mono<String> get(String key) {
        return template.opsForValue().get(key);
    }

    public Mono<Boolean> isMember(String key, String member) {
        return template.opsForSet().isMember(key, member);
    }

    public Flux<String> members(String key) {
        return template.opsForSet().members(key);
    }

    public <T> Flux<T> execute(RedisScript<T> script, List<String> keys, Object... arguments) {
        return template.execute(script, keys, arguments);
    }
}
