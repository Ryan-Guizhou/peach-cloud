package com.peach.gateway.core.filter;

import com.peach.gateway.core.constant.GatewayConstant;
import com.peach.common.constant.PubCommonConst;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.common.security.IpWhitelistPolicy;
import com.peach.common.util.IpNetwork;
import com.peach.common.util.language.PublishedJsonCache;
import com.peach.common.util.language.TranslationSnapshot;
import com.peach.gateway.core.GatewayRedisOperations;
import com.peach.gateway.core.ratelimit.service.TrustedProxyClientIpResolver;
import com.peach.gateway.core.support.GatewayFilterSupport;
import io.micrometer.core.instrument.Metrics;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 使用已发布版本统一执行 IPv4、IPv6 及 CIDR 白名单。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 00:00
 */
@Slf4j
@Component
public class GatewayIpWhitelistGlobalFilter implements GlobalFilter, Ordered {
    private final GatewayRedisOperations redis;
    private final TrustedProxyClientIpResolver resolver;
    private final ObjectMapper mapper;
    private volatile Snapshot cached;
    private final PublishedJsonCache<TranslationSnapshot> translations = new PublishedJsonCache<>();

    /**
     * 复用响应式Redis与可信代理解析，不在请求中创建客户端。
     *
     * @param provider 网关响应式 Redis 访问组件
     * @param resolver 可信代理解析器
     * @param mapper JSON映射器
     */
    public GatewayIpWhitelistGlobalFilter(
            ObjectProvider<GatewayRedisOperations> provider,
            TrustedProxyClientIpResolver resolver, ObjectMapper mapper) {
        this.redis = provider.getIfAvailable();
        this.resolver = resolver;
        this.mapper = mapper;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (redis == null) {
            return reject(exchange, HttpStatus.SERVICE_UNAVAILABLE);
        }
        String client = resolver.resolve(exchange);
        // 故障处理仅包住策略读取，不能捕获下游异常后再次执行过滤链。
        return redis.get(IpWhitelistPolicy.REDIS_KEY)
                .map(this::decode)
                .map(snapshot -> (!snapshot.enabled() || allowed(snapshot, client)) ? Decision.ALLOWED : Decision.DENIED)
                .defaultIfEmpty(Decision.UNAVAILABLE)
                .onErrorResume(exception -> {
                    log.warn("IP policy is unavailable, reason={}", exception.getClass().getSimpleName());
                    return Mono.just(Decision.UNAVAILABLE);
                })
                .flatMap(decision -> decision == Decision.ALLOWED ? chain.filter(exchange.mutate().request(exchange.getRequest().mutate()
                        .headers(headers -> headers.set(PubCommonConst.HEADER_PEACH_CLIENT_IP, client)).build()).build())
                        : reject(exchange, decision == Decision.DENIED ? HttpStatus.FORBIDDEN : HttpStatus.SERVICE_UNAVAILABLE));
    }

    /**
     * 按完整发布值复用解析结果，损坏策略拒绝参与判定。
     *
     * @param json Redis当前快照
     * @return 不可变匹配快照
     */
    private Snapshot decode(String json) {
        Snapshot current = cached;
        if (current != null && current.json().equals(json)) {
            return current;
        }
        try {
            IpWhitelistPolicy policy = mapper.readValue(json, IpWhitelistPolicy.class);
            if (policy.getNetworks() == null || policy.getEnabled() == null) {
                throw new IllegalArgumentException("Invalid IP policy");
            }
            Snapshot next = new Snapshot(json, policy.getEnabled(),
                    policy.getNetworks().stream().map(IpNetwork::parse).toList());
            cached = next;
            return next;
        } catch (IOException exception) {
            throw new IllegalStateException("Invalid IP policy", exception);
        }
    }

    /**
     * 对可信解析得到的客户端地址执行双栈网络匹配。
     *
     * @param snapshot 当前规则
     * @param client 客户端地址
     * @return 是否命中
     */
    private boolean allowed(Snapshot snapshot, String client) {
        if (GatewayConstant.UNKNOWN_CLIENT.equals(client)) {
            return false;
        }
        return snapshot.networks().stream().anyMatch(network -> network.contains(client));
    }

    /**
     * 使用当前发布的后端资源返回入口错误，资源不可用时按请求语言使用安全兜底。
     *
     * @param exchange 当前请求
     * @param status 拒绝或策略不可用状态
     * @return 错误响应完成信号
     */
    private Mono<Void> reject(ServerWebExchange exchange, HttpStatus status) {
        String requested = exchange.getRequest().getHeaders().getFirst(PubCommonConst.HEADER_ACCEPT_LANGUAGE);
        boolean english = "en_US".equals(TranslationSnapshot.resolveLocale(
                requested, List.of("zh_CN", "en_US"), "zh_CN"));
        boolean denied = status == HttpStatus.FORBIDDEN;
        String key = denied ? "gateway.ip.denied" : "gateway.ip.unavailable";
        // 兜底与已发布默认语言保持同一文案，避免快照不可用时切换语言出现口径差异。
        String fallback = english ? (denied ? "IP access is denied" : "IP policy is unavailable")
                : (denied ? "当前地址不在允许范围内" : "入口策略暂不可用，请稍后重试");
        Mono<String> message = redis == null ? Mono.just(fallback)
                : redis.get(TranslationSnapshot.REDIS_KEY)
                    .map(json -> translated(json, requested, key, fallback))
                    .defaultIfEmpty(fallback).onErrorReturn(fallback);
        return GatewayFilterSupport.writeLocalizedError(exchange, status, message);
    }

    /**
     * 只读取后端文案，不向拒绝响应泄露原始语言包或解析异常。
     *
     * @param json 当前语言快照
     * @param locale 请求语言
     * @param key 安全消息Key
     * @param fallback 内置兜底
     * @return 可返回客户端的文案
     */
    private String translated(String json, String locale, String key, String fallback) {
        try {
            TranslationSnapshot snapshot = translations.resolve(json, this::parseTranslations);
            if (snapshot == null) {
                return fallback;
            }
            var defaults = snapshot.getBackend().getOrDefault(snapshot.getDefaultLocale(), Map.of());
            return snapshot.getBackend().getOrDefault(snapshot.resolveLocale(locale), defaults).getOrDefault(key, defaults.getOrDefault(key, fallback));
        } catch (RuntimeException exception) {
            Metrics.counter("peach.gateway.translation.fallback").increment();
            return fallback;
        }
    }

    /**
     * 解析当前发布的语言快照。
     *
     * @param json Redis 中的快照原文
     * @return 翻译快照
     */
    private TranslationSnapshot parseTranslations(String json) {
        try {
            return mapper.readValue(json, TranslationSnapshot.class);
        } catch (IOException exception) {
            throw new IllegalStateException("Published translation snapshot is invalid", exception);
        }
    }

    @Override
    public int getOrder() {
        return GatewayConstant.IP_WHITELIST_ORDER;
    }

    /**
     * 单个不可变规则快照。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/8/12 00:00
     */
    private record Snapshot(String json, boolean enabled, List<IpNetwork> networks) {
    }

    /**
     * 区分未命中规则与当前策略不可判定，避免故障伪装成普通拒绝。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/13 01:48
     */
    private enum Decision {
        ALLOWED, DENIED, UNAVAILABLE
    }
}
