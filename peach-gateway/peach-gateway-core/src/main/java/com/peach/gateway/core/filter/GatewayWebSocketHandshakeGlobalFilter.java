package com.peach.gateway.core.filter;

import com.peach.gateway.core.constant.GatewayConstant;
import com.peach.common.constant.PubCommonConst;
import com.peach.common.constant.MessageApiConstant;

import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 仅在消息WebSocket握手时将浏览器查询凭证转交现有登录校验链。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:59
 */
@Component
public class GatewayWebSocketHandshakeGlobalFilter implements GlobalFilter, Ordered {
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (MessageApiConstant.WEBSOCKET_ENDPOINT.equals(exchange.getRequest().getPath().value())
                && PubCommonConst.UPGRADE_WEBSOCKET.equalsIgnoreCase(exchange.getRequest().getHeaders().getUpgrade())) {
            String token = exchange.getRequest().getQueryParams().getFirst(PubCommonConst.HEADER_AUTHORIZATION);
            if (token != null && !token.isBlank() && token.length() <= GatewayConstant.MAX_WEBSOCKET_TOKEN_LENGTH) {
                var request = exchange.getRequest().mutate().headers(headers -> headers.set(PubCommonConst.HEADER_AUTHORIZATION, token)).build();
                return chain.filter(exchange.mutate().request(request).build());
            }
        }
        return chain.filter(exchange);
    }
    @Override
    public int getOrder() {
        return GatewayConstant.WEBSOCKET_ORDER;
    }
}
