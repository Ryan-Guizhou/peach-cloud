package com.peach.gateway.core.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.common.util.language.PublishedJsonCache;
import com.peach.common.util.language.TranslationSnapshot;
import com.peach.gateway.core.GatewayRedisOperations;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 使用已发布的后端资源翻译网关拒绝提示与异常响应。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/26 00:00
 */
@Slf4j
@Component
public class GatewayTranslations {

    /**
     * 网关请求中保存翻译信息的键。
     */
    public static final String ATTRIBUTE = GatewayTranslations.class.getName();
    private final ObjectMapper mapper;
    private final GatewayRedisOperations redis;
    private final PublishedJsonCache<TranslationSnapshot> snapshots = new PublishedJsonCache<>();

    /**
     * 复用网关非阻塞连接，未配置时仍可返回原有安全提示。
     *
     * @param mapper 快照解析器
     * @param provider 网关连接模板
     */
    public GatewayTranslations(ObjectMapper mapper,
            ObjectProvider<GatewayRedisOperations> provider) {
        this.mapper = mapper;
        this.redis = provider.getIfAvailable();
    }

    /**
     * 仅在错误输出阶段读取快照，翻译失败时保持原有错误协议。
     *
     * @param exchange 网关请求上下文
     * @param code 原始状态码
     * @param message 安全提示
     * @return 当前语言的错误提示
     */
    public Mono<String> translate(ServerWebExchange exchange, String code, String message) {
        if (redis == null) {
            return Mono.just(message);
        }
        String requested = exchange.getRequest().getHeaders().getFirst("Accept-Language");
        return redis.get(TranslationSnapshot.REDIS_KEY)
                .map(json -> {
                    try {
                        TranslationSnapshot snapshot = snapshots.resolve(json, this::parse);
                        if (snapshot == null) {
                            return message;
                        }
                        return snapshot.translate(snapshot.resolveLocale(requested), code, message);
                    } catch (RuntimeException exception) {
                        log.warn("Cannot read gateway translation snapshot, reason={}", exception.getClass().getSimpleName());
                        return message;
                    }
                })
                .defaultIfEmpty(message)
                .onErrorReturn(message);
    }

    /**
     * 解析当前发布的语言快照。
     *
     * @param json Redis 中的快照原文
     * @return 翻译快照
     */
    private TranslationSnapshot parse(String json) {
        try {
            return mapper.readValue(json, TranslationSnapshot.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Published translation snapshot is invalid", exception);
        }
    }
}
