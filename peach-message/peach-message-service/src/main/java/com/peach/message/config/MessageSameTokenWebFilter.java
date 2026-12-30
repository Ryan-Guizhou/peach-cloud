package com.peach.message.config;

import cn.dev33.satoken.same.SaSameUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * 消息Same令牌Web过滤器。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@ConditionalOnProperty(prefix = "peach.message.same-token", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MessageSameTokenWebFilter implements WebFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        if (isWhiteList(path)) {
            return chain.filter(exchange);
        }
        String sameToken = exchange.getRequest().getHeaders().getFirst(SaSameUtil.SAME_TOKEN);
        if (StringUtils.isBlank(sameToken)) {
            sameToken = exchange.getRequest().getQueryParams().getFirst(SaSameUtil.SAME_TOKEN);
        }
        try {
            SaSameUtil.checkToken(sameToken);
            return chain.filter(exchange);
        } catch (Exception e) {
            log.warn("Message service SameToken check failed, path={}, errorType={}", path, e.getClass().getSimpleName());
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
    }

    /**
     * 判断请求路径是否免于同源令牌检查。
     *
     * @param path 路径
     * @return 是否允许免检
     */
    private boolean isWhiteList(String path) {
        return path != null
                && (path.contains("health")
                || path.contains("/actuator")
                || path.contains("/doc.html")
                || path.contains("/webjars")
                || path.contains("/swagger-resources")
                || path.contains("/v3/api-docs")
                || path.contains("/v2/api-docs"));
    }
}
