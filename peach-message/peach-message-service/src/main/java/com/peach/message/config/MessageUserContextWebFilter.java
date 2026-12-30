package com.peach.message.config;

import com.peach.common.constant.MessageApiConstant;

import cn.dev33.satoken.stp.StpUtil;
import com.peach.common.constant.SaTokenConstant;
import com.peach.satoken.context.UserContext;
import com.peach.satoken.support.UserContextSupport;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * 从本次请求凭证恢复消息 REST 接口的用户及机构上下文，禁止使用请求参数声明机构。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 19:30
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class MessageUserContextWebFilter implements WebFilter {

    private final UserContextSupport contextSupport;

    /**
     * 注入用户缓存读取入口，并保证线程上下文访问器先于请求注册。
     *
     * @param contextSupport 用户上下文读取入口
     * @param accessor 响应式上下文访问器
     */
    public MessageUserContextWebFilter(UserContextSupport contextSupport, MessageUserContextAccessor accessor) {
        this.contextSupport = contextSupport;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        // WebSocket 握手由已有 Handler 校验凭证；这里只处理同步业务 REST 控制器。
        if (!path.startsWith(MessageApiConstant.ROOT + "/")) {
            return chain.filter(exchange);
        }
        String token = exchange.getRequest().getHeaders().getFirst(StpUtil.getTokenName());
        if (token == null || token.isBlank()) {
            token = exchange.getRequest().getHeaders().getFirst("Authorization");
        }
        String requestToken = token != null && token.startsWith("Bearer ") ? token.substring(7) : token;
        return Mono.fromCallable(() -> loadContext(requestToken))
                .subscribeOn(Schedulers.boundedElastic())
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login context required")))
                .flatMap(actor -> chain.filter(exchange).contextWrite(context -> context.put(MessageUserContextAccessor.KEY, actor)));
    }

    /**
     * 凭证 Session 是机构范围的事实来源；用户缓存仅补充身份，不能替代凭证机构。
     *
     * @param token 当前请求凭证
     * @return 完整上下文，凭证或身份缓存缺失时返回空
     */
    public UserContext loadContext(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        var logic = StpUtil.getStpLogic();
        Object loginId = logic.getLoginIdByToken(token);
        if (loginId == null) {
            return null;
        }
        var session = logic.getTokenSessionByToken(token, false);
        if (session == null) {
            return null;
        }
        String orgId = session.getString(SaTokenConstant.TOKEN_SESSION_ORG_ID);
        if (orgId == null || orgId.isBlank()) {
            return null;
        }
        UserContext actor = contextSupport.getUserContextByUserId(String.valueOf(loginId));
        if (actor == null) {
            return null;
        }
        if (!orgId.equals(actor.getOrgId())) {
            actor.setOrgCode(null);
            actor.setOrgName(null);
        }
        actor.setOrgId(orgId);
        return actor;
    }
}
