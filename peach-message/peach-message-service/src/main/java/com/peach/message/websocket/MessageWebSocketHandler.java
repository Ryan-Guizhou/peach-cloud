package com.peach.message.websocket;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.SaTokenException;
import cn.dev33.satoken.stp.StpUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.peach.message.common.MessageConst;
import com.peach.message.common.enums.MessageEnum;
import com.peach.message.config.MessageUserContextWebFilter;
import com.peach.message.dto.WebSocketMessageDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.socket.CloseStatus;
import org.springframework.web.reactive.socket.WebSocketHandler;
import org.springframework.web.reactive.socket.WebSocketMessage;
import org.springframework.web.reactive.socket.WebSocketSession;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.Serial;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;

/**
 * 响应式 WebSocket 处理器。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/23 14:45
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MessageWebSocketHandler implements WebSocketHandler {

    /**
     * 服务端心跳间隔，单位秒。
     */
    private static final int PING_INTERVAL_SECONDS = 30;

    /**
     * 已建立连接的凭证和IP策略复核间隔，单位秒。
     */
    private static final int TOKEN_CHECK_INTERVAL_SECONDS = 1;

    /**
     * 关闭前预留控制事件写入出站流的时间。
     */
    private static final Duration FORCE_LOGOUT_FLUSH_DELAY = Duration.ofMillis(200);

    /**
     * 凭证或连接范围失效时使用的关闭状态。
     */
    private static final CloseStatus CLOSE_TOKEN_INVALID = new CloseStatus(4001, "token invalid or expired");

    private final WebSocketSessionManager sessionManager;

    private final MessageUserContextWebFilter contextLoader;

    private final MessageIpPolicy ipPolicy;

    @Override
    public Mono<Void> handle(WebSocketSession session) {
        String token = extractToken(session);
        if (StringUtils.isBlank(token)) {
            log.warn("WebSocket missing token, sessionId={}", session.getId());
            return session.close(CLOSE_TOKEN_INVALID);
        }
        return Mono.fromCallable(() -> contextLoader.loadContext(token))
                .subscribeOn(Schedulers.boundedElastic())
                .switchIfEmpty(Mono.defer(() -> session.close(CLOSE_TOKEN_INVALID).then(Mono.empty())))
                .flatMap(actor -> {
                    if (actor == null) {
                        log.warn("WebSocket token not found, sessionId={}", session.getId());
                        return session.close(CLOSE_TOKEN_INVALID);
                    }
                    return doHandle(session, actor.getUserId(), actor.getOrgId(), token);
                })
                .onErrorResume(SaTokenException.class, e -> {
                    log.warn("WebSocket token validation failed, sessionId={}, msg={}", session.getId(), e.getClass().getSimpleName());
                    return session.close(CLOSE_TOKEN_INVALID);
                });
    }

    /**
     * 注册机构内连接并合并收发与凭证复核流，连接结束后统一释放会话。
     *
     * @param session 当前WebSocket连接
     * @param userId 已认证用户ID
     * @param orgId 凭证确认的机构ID
     * @param token 当前连接凭证
     * @return 连接生命周期完成信号
     */
    private Mono<Void> doHandle(WebSocketSession session, String userId, String orgId, String token) {
        try {
            sessionManager.register(userId, orgId, session);
        } catch (IllegalStateException exception) {
            log.warn("WebSocket session rejected, sessionId={}, reason={}", session.getId(), exception.getClass().getSimpleName());
            return session.close();
        }
        Flux<WebSocketMessage> pingFlux = Flux.interval(Duration.ofSeconds(PING_INTERVAL_SECONDS))
                .map(tick -> session.pingMessage(bufferFactory -> bufferFactory.wrap(new byte[0])));
        Flux<WebSocketMessage> textFlux = sessionManager.outbound(session.getId())
                .map(session::textMessage);
        Mono<Void> send = session.send(Flux.merge(pingFlux, textFlux));
        Mono<Void> receive = session.receive()
                .doOnNext(message -> {
                    if (WebSocketMessage.Type.TEXT.equals(message.getType())) {
                        handleInboundText(session.getId(), userId, message.getPayloadAsText());
                    }
                })
                .then();
        Mono<Void> tokenGuard = Flux.interval(Duration.ofSeconds(TOKEN_CHECK_INTERVAL_SECONDS))
                .concatMap(tick -> Mono.fromCallable(() -> {
                            var current = contextLoader.loadContext(token);
                            if (current == null) {
                                String state = StpUtil.getStpLogic().getLoginIdNotHandle(token);
                                throw new TokenExpiredException(NotLoginException.BE_REPLACED.equals(state));
                            }
                            if (!orgId.equals(current.getOrgId()) || !ipPolicy.allowed(session)) {
                                throw new ConnectionRecheckException();
                            }
                            return current;
                        })
                        .subscribeOn(Schedulers.boundedElastic())
                        .then()
                        .onErrorResume(e -> forceLogout(session, e)))
                .then();
        return Mono.firstWithSignal(send, receive, tokenGuard)
                .doFinally(signal -> sessionManager.remove(userId, session.getId()))
                .onErrorResume(e -> e instanceof TokenExpiredException || e instanceof SaTokenException
                                || e instanceof ConnectionRecheckException,
                        e -> Mono.empty());
    }

    /**
     * 先发送失效或策略复核事件，再关闭连接并传播原始失败原因。
     *
     * @param session 当前WebSocket连接
     * @param cause 触发关闭的失败原因
     * @return 关闭连接后携带原始异常的完成信号
     */
    private Mono<Void> forceLogout(WebSocketSession session, Throwable cause) {
        WebSocketMessageDTO message = new WebSocketMessageDTO();
        message.setMode(MessageEnum.WsPushMode.SINGLE);
        boolean replaced = cause instanceof TokenExpiredException expired && expired.replaced
                || cause instanceof NotLoginException failure && NotLoginException.BE_REPLACED.equals(failure.getType());
        if (replaced) {
            message.setType(MessageEnum.WebSocketEventType.KICK_OUT.getCode());
        } else if (cause instanceof TokenExpiredException || cause instanceof SaTokenException) {
            message.setType("SESSION_EXPIRED");
        } else {
            message.setType("CONNECTION_RECHECK");
        }
        message.setTimestamp(System.currentTimeMillis());
        sessionManager.pushToSession(session.getId(), JSON.toJSONString(message));
        return Mono.delay(FORCE_LOGOUT_FLUSH_DELAY)
                .then(session.close(CLOSE_TOKEN_INVALID))
                .then(Mono.error(cause));
    }

    /**
     * 解析订阅请求并过滤允许的频道，无效文本仅忽略且不输出原始报文。
     *
     * @param sessionId 已登记连接ID
     * @param userId 已认证用户ID
     * @param payload 客户端文本消息
     */
    private void handleInboundText(String sessionId, String userId, String payload) {
        if (StringUtils.isBlank(payload)) {
            return;
        }
        try {
            JSONObject root = JSON.parseObject(payload);
            if (root == null) {
                return;
            }
            String action = root.getString("action");
            JSONArray channels = root.getJSONArray("channels");
            if (StringUtils.isBlank(action) || channels == null || channels.isEmpty()) {
                return;
            }
            Set<String> allowed = filterAllowedChannels(userId, channels);
            if (allowed.isEmpty()) {
                return;
            }
            if ("subscribe".equalsIgnoreCase(action)) {
                sessionManager.subscribe(sessionId, allowed);
            } else if ("unsubscribe".equalsIgnoreCase(action)) {
                sessionManager.unsubscribe(sessionId, allowed);
            }
        } catch (Exception e) {
            log.debug("Ignore WebSocket inbound text, userId={}, err={}", userId, e.getClass().getSimpleName());
        }
    }

    /**
     * 仅接受当前用户私有频道和已约定的公共消息频道。
     *
     * @param userId 已认证用户ID
     * @param channels 待处理的频道集合
     * @return 当前连接可以订阅的频道集合
     */
    private Set<String> filterAllowedChannels(String userId, JSONArray channels) {
        Set<String> allowed = new HashSet<String>();
        for (int i = 0; i < channels.size(); i++) {
            String channel = channels.getString(i);
            if (StringUtils.isBlank(channel)) {
                continue;
            }
            channel = channel.trim();
            if (channel.startsWith("user:")) {
                String idPart = channel.substring("user:".length());
                if (userId.equals(idPart)) {
                    allowed.add(channel);
                }
            } else if (channel.startsWith(MessageConst.DEFAULT_WEBSOCKET_CHANNEL + ":")) {
                allowed.add(channel);
            }
        }
        return allowed;
    }

    /**
     * 按兼容顺序读取握手凭证，缺失时返回空，不记录凭证值。
     *
     * @param session 当前WebSocket连接
     * @return 当前握手携带的凭证；缺失时为空
     */
    private String extractToken(WebSocketSession session) {
        MultiValueMap<String, String> params = UriComponentsBuilder
                .fromUri(session.getHandshakeInfo().getUri())
                .build()
                .getQueryParams();
        String token = params.getFirst("satoken");
        if (StringUtils.isBlank(token)) {
            token = params.getFirst("token");
        }
        if (StringUtils.isBlank(token)) {
            token = params.getFirst("Authorization");
        }
        if (StringUtils.isBlank(token)) {
            token = session.getHandshakeInfo().getHeaders().getFirst("satoken");
        }
        if (StringUtils.isBlank(token)) {
            token = session.getHandshakeInfo().getHeaders().getFirst("Authorization");
        }
        if (StringUtils.isBlank(token)) {
            token = session.getHandshakeInfo().getHeaders().getFirst("Sec-WebSocket-Protocol");
        }
        return StringUtils.trimToNull(token);
    }

    /**
     * 区分凭证过期与被其他登录替换。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/20 16:58
     */

    private static class TokenExpiredException extends RuntimeException {
        private static final long serialVersionUID = -8480920349214423575L;

        private final boolean replaced;

        TokenExpiredException(boolean replaced) {
            super("Token is no longer valid");
            this.replaced = replaced;
        }
    }

    /**
     * 机构或入口策略变化时只重建连接，不清除仍然有效的登录凭证。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/13 01:25
     */
    private static class ConnectionRecheckException extends RuntimeException {
        @Serial
        private static final long serialVersionUID = 793183671649802751L;
    }
}
