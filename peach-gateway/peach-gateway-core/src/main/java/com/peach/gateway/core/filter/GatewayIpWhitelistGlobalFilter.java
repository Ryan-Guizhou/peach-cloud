package com.peach.gateway.core.filter;

import com.peach.gateway.core.GatewayRateLimitRedisConfiguration;
import com.peach.gateway.core.constant.GatewayConstant;
import com.peach.gateway.core.support.GatewayFilterSupport;
import com.peach.gateway.core.security.GatewayTokenContextResolver;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Indexed;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 网关IpWhitelistGlobal过滤器。
 * <p>匿名入口应用平台策略；已认证入口还应用租户及工作机构策略的交集。
 * READY 空规则表示无附加限制，缺失、阻断或加载失败均拒绝。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 00:00
 */
@Slf4j
@Indexed
@Component
public class GatewayIpWhitelistGlobalFilter implements GlobalFilter, Ordered {

    private final ReactiveStringRedisTemplate redisTemplate;

    private final GatewayTokenContextResolver contexts;

    private final ObjectMapper mapper;

    public GatewayIpWhitelistGlobalFilter(
            @Qualifier(GatewayRateLimitRedisConfiguration.REACTIVE_STRING_REDIS_TEMPLATE_BEAN_NAME)
            ObjectProvider<ReactiveStringRedisTemplate> redisTemplateProvider) {
        this(redisTemplateProvider, new GatewayTokenContextResolver(), new ObjectMapper());
    }

    /**
     * 初始化网关白名单检查依赖并获取可用的响应式 Redis 客户端。
     * @param redisTemplateProvider Redis 客户端提供器
     * @param contexts 令牌上下文解析器
     * @param mapper 策略 JSON 解析器
     */
    @Autowired
    public GatewayIpWhitelistGlobalFilter(
            @Qualifier(GatewayRateLimitRedisConfiguration.REACTIVE_STRING_REDIS_TEMPLATE_BEAN_NAME)
            ObjectProvider<ReactiveStringRedisTemplate> redisTemplateProvider,
            GatewayTokenContextResolver contexts, ObjectMapper mapper) {
        this.redisTemplate = redisTemplateProvider.getIfAvailable();
        this.contexts = contexts;
        this.mapper = mapper;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String client = GatewayFilterSupport.clientAddress(exchange);
        String method = exchange.getRequest().getMethod().name();
        String path = exchange.getRequest().getURI().getRawPath();
        if (redisTemplate == null || isBlank(client) || "unknown".equals(client)) {
            return GatewayFilterSupport.writeError(exchange, HttpStatus.SERVICE_UNAVAILABLE, "IP policy is unavailable");
        }
        return policyAllows("PLATFORM", "PLATFORM", null, client)
                .flatMap(platformAllowed -> !platformAllowed ? Mono.just(false)
                        : contexts.resolve(exchange).flatMap(context -> context.isPlatform() ? Mono.just(true)
                            : policyAllows("TENANT:" + context.tenantId(), "TENANT", context.orgId(), client))
                            .defaultIfEmpty(true))
                .flatMap(allowed -> allowed ? chain.filter(exchange) : reject(exchange, method, path, client))
                .onErrorResume(e -> {
                    log.warn("Gateway IP whitelist check failed, method={}, path={}, reason={}",
                            method, path, e.getClass().getSimpleName());
                    return GatewayFilterSupport.writeError(exchange, HttpStatus.SERVICE_UNAVAILABLE, "IP policy is unavailable");
                });
    }

    /**
     * 读取授权域内就绪的白名单策略，并校验作用域和机构限制。
     * @param domain 授权域
     * @param scope 策略作用域
     * @param orgId 机构标识
     * @param client 客户端地址
     * @return 异步白名单判定结果
     */
    private Mono<Boolean> policyAllows(String domain, String scope, String orgId, String client) {
        return redisTemplate.opsForValue().get("peach:security:ip-policy:" + domain)
                .map(raw -> {
                    try {
                        JsonNode policy = mapper.readTree(raw);
                        JsonNode scopes = policy.path("scopes");
                        if (!"READY".equals(policy.path("state").asText()) || !scopes.isObject()) {
                            return false;
                        }
                        return matches(scopes.get(scope), client)
                                && (orgId == null || matches(scopes.get("ORG:" + orgId), client));
                    } catch (Exception exception) {
                        return false;
                    }
                }).defaultIfEmpty(false);
    }

    /**
     * 匹配指定作用域的客户端地址列表，拒绝非法列表。
     * @param allowed 允许访问的地址列表
     * @param client 客户端地址
     * @return 客户端是否符合白名单限制
     */
    private boolean matches(JsonNode allowed, String client) {
        if (allowed == null) {
            return true;
        }
        if (!allowed.isArray() || allowed.size() == 0 || allowed.size() > 10000) {
            return false;
        }
        for (JsonNode ip : allowed) {
            if (ip.isTextual() && ip.asText().equals(client)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 拒绝未命中白名单的请求。
     *
     * @param exchange 当前网关交换上下文
     * @param method 请求方法
     * @param path 请求路径
     * @param client 客户端地址
     * @return 响应写入完成信号
     */
    private Mono<Void> reject(ServerWebExchange exchange, String method, String path, String client) {
        String requestId = exchange.getRequest().getHeaders().getFirst(GatewayConstant.REQUEST_ID_HEADER);
        log.warn("Gateway IP whitelist rejected request, requestId={}, method={}, path={}, client={}",
                requestId, method, path, client);
        return GatewayFilterSupport.writeError(exchange, HttpStatus.FORBIDDEN,
                "Request blocked by gateway IP whitelist");
    }

    /**
     * 判断字符串是否为空。
     *
     * @param value 待检查字符串
     * @return 为空时返回 {@code true}
     */
    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    @Override
    public int getOrder() {
        return -290;
    }
}
