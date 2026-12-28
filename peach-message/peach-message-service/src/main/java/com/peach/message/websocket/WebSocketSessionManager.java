package com.peach.message.websocket;

import io.micrometer.core.instrument.Metrics;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.socket.WebSocketSession;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;
import reactor.util.concurrent.Queues;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * WebSocket 本实例连接管理器。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/23 14:45
 */
@Slf4j
@Component
public class WebSocketSessionManager {

    /**
     * 单个连接允许登记的最大频道数。
     */
    private static final int MAX_CHANNELS_PER_SESSION = 5;
    /**
     * 单实例允许登记的最大连接数，防止泄漏时内存无界增长。
     */
    static final int MAX_SESSIONS = 10_000;
    /**
     * 单连接出站缓冲上限，超出后丢弃新消息并记录失败。
     */
    private static final int MAX_OUTBOUND_BUFFER = 256;
    private final ConcurrentHashMap<String, String> sessionOrganizations = new ConcurrentHashMap<>();

    /**
     * 使用凭证Session中的机构绑定连接，禁止由客户端订阅消息声明机构。
     */
    public synchronized void register(String userId, String orgId, WebSocketSession session) {
        if (orgId == null || orgId.isBlank()) {
            throw new IllegalStateException("Missing WebSocket organization");
        }
        register(userId, session);
        sessionOrganizations.put(session.getId(), orgId);
    }

    /**
     * 公告事件只进入相同机构的用户连接。
     */
    public void pushToUserInOrg(String userId, String orgId, String json) {
        var sessions = userSessions.get(userId);
        if (sessions == null) {
            return;
        }
        for (var session : sessions) {
            if (orgId.equals(sessionOrganizations.get(session.getId()))) {
                pushToSession(session.getId(), json);
            }
        }
    }

    private final ConcurrentHashMap<String, CopyOnWriteArraySet<WebSocketSession>> userSessions =
            new ConcurrentHashMap<String, CopyOnWriteArraySet<WebSocketSession>>();

    private final ConcurrentHashMap<String, Sinks.Many<String>> sessionSinks =
            new ConcurrentHashMap<String, Sinks.Many<String>>();

    private final ConcurrentHashMap<String, WebSocketSession> sessionMap =
            new ConcurrentHashMap<String, WebSocketSession>();

    private final ConcurrentHashMap<String, CopyOnWriteArraySet<String>> sessionChannels =
            new ConcurrentHashMap<String, CopyOnWriteArraySet<String>>();

    private final ConcurrentHashMap<String, CopyOnWriteArraySet<String>> channelSessions =
            new ConcurrentHashMap<String, CopyOnWriteArraySet<String>>();

    /**
     * 登记用户连接与独立出站缓冲区，兼容无需声明机构的旧消息调用。
     *
     * @param userId 已认证用户ID
     * @param session 当前WebSocket连接
     */
    public synchronized void register(String userId, WebSocketSession session) {
        if (sessionMap.size() >= MAX_SESSIONS || sessionMap.containsKey(session.getId())) {
            Metrics.counter("peach.websocket.rejected").increment();
            throw new IllegalStateException("WebSocket session limit reached");
        }
        userSessions.compute(userId, (key, sessions) -> {
            if (sessions == null) {
                sessions = new CopyOnWriteArraySet<WebSocketSession>();
            }
            sessions.add(session);
            return sessions;
        });
        sessionSinks.put(session.getId(),
                Sinks.many().unicast().onBackpressureBuffer(Queues.<String>get(MAX_OUTBOUND_BUFFER).get()));
        sessionMap.put(session.getId(), session);
        log.info("WebSocket session registered, userId={}, sessionId={}, totalSessions={}",
                userId, session.getId(), countAll());
    }

    /**
     * 移除连接、完成出站流并清理所有频道绑定，避免断线后残留订阅。
     *
     * @param userId 已认证用户ID
     * @param sessionId 已登记连接ID
     */
    public synchronized void remove(String userId, String sessionId) {
        if (sessionMap.remove(sessionId) == null) {
            return;
        }
        sessionOrganizations.remove(sessionId);
        userSessions.compute(userId, (key, sessions) -> {
            if (sessions == null) {
                return null;
            }
            sessions.removeIf(session -> session.getId().equals(sessionId));
            return sessions.isEmpty() ? null : sessions;
        });
        Sinks.Many<String> sink = sessionSinks.remove(sessionId);
        if (sink != null) {
            sink.tryEmitComplete();
        }
        unsubscribeAll(sessionId);
        log.info("WebSocket session removed, userId={}, sessionId={}, totalSessions={}",
                userId, sessionId, countAll());
    }

    public Flux<String> outbound(String sessionId) {
        Sinks.Many<String> sink = sessionSinks.get(sessionId);
        return sink == null ? Flux.<String>empty() : sink.asFlux();
    }

    /**
     * 判断用户是否仍有已登记连接，空用户标识视为离线。
     *
     * @param userId 已认证用户ID
     * @return 是否存在已登记的用户连接
     */
    public boolean hasOnlineSessions(String userId) {
        if (StringUtils.isBlank(userId)) {
            return false;
        }
        CopyOnWriteArraySet<WebSocketSession> sessions = userSessions.get(userId);
        return sessions != null && !sessions.isEmpty();
    }

    /**
     * 向用户所有已登记连接发送消息，离线或空消息时不创建连接。
     *
     * @param userId 已认证用户ID
     * @param jsonMsg 已经序列化的在线消息
     */
    public void pushToUser(String userId, String jsonMsg) {
        if (StringUtils.isBlank(userId) || jsonMsg == null) {
            return;
        }
        CopyOnWriteArraySet<WebSocketSession> sessions = userSessions.get(userId);
        if (sessions == null || sessions.isEmpty()) {
            return;
        }
        for (WebSocketSession session : sessions) {
            pushToSession(session.getId(), jsonMsg);
        }
    }

    /**
     * 向当前所有连接的出站缓冲区广播，空消息直接忽略。
     *
     * @param jsonMsg 已经序列化的在线消息
     */
    public void broadcastAll(String jsonMsg) {
        if (jsonMsg == null || sessionSinks.isEmpty()) {
            return;
        }
        sessionSinks.forEach((sessionId, sink) -> emit(sessionId, sink, jsonMsg));
    }

    /**
     * 仅向已存在连接的出站缓冲区投递，连接缺失时忽略。
     *
     * @param sessionId 已登记连接ID
     * @param jsonMsg 已经序列化的在线消息
     */
    public void pushToSession(String sessionId, String jsonMsg) {
        Sinks.Many<String> sink = sessionSinks.get(sessionId);
        if (sink == null || jsonMsg == null) {
            return;
        }
        emit(sessionId, sink, jsonMsg);
    }

    /**
     * 向当前频道已登记的连接发送提醒，不隐式添加订阅。
     *
     * @param channel 目标频道
     * @param jsonMsg 已经序列化的在线消息
     */
    public void pushToChannel(String channel, String jsonMsg) {
        if (StringUtils.isBlank(channel) || jsonMsg == null) {
            return;
        }
        CopyOnWriteArraySet<String> sessionIds = channelSessions.get(channel);
        if (sessionIds == null || sessionIds.isEmpty()) {
            return;
        }
        for (String sessionId : sessionIds) {
            pushToSession(sessionId, jsonMsg);
        }
    }

    /**
     * 登记经过调用方授权的频道，达到单连接频道上限后停止追加。
     *
     * @param sessionId 已登记连接ID
     * @param channels 待处理的频道集合
     */
    public void subscribe(String sessionId, Set<String> channels) {
        if (StringUtils.isBlank(sessionId) || channels == null || channels.isEmpty()) {
            return;
        }
        CopyOnWriteArraySet<String> owned = sessionChannels.computeIfAbsent(sessionId, key -> new CopyOnWriteArraySet<String>());
        for (String channel : channels.stream().filter(StringUtils::isNotBlank).toList()) {
            if (owned.size() >= MAX_CHANNELS_PER_SESSION) {
                log.warn("WebSocket channel limit reached, sessionId={}", sessionId);
                break;
            }
            if (owned.add(channel)) {
                channelSessions.computeIfAbsent(channel, key -> new CopyOnWriteArraySet<String>()).add(sessionId);
            }
        }
    }

    /**
     * 移除当前连接指定的频道绑定，不影响其他连接的订阅。
     *
     * @param sessionId 已登记连接ID
     * @param channels 待处理的频道集合
     */
    public void unsubscribe(String sessionId, Set<String> channels) {
        if (StringUtils.isBlank(sessionId) || channels == null || channels.isEmpty()) {
            return;
        }
        CopyOnWriteArraySet<String> owned = sessionChannels.get(sessionId);
        if (owned == null) {
            return;
        }
        for (String channel : channels.stream().filter(StringUtils::isNotBlank).toList()) {
            removeOwnedChannel(sessionId, owned, channel);
        }
    }

    /**
     * 同时移除连接与频道的双向索引，清理不再有连接的频道。
     *
     * @param sessionId 已登记连接ID
     * @param owned 连接当前拥有的频道集合
     * @param channel 目标频道
     */
    private void removeOwnedChannel(String sessionId, CopyOnWriteArraySet<String> owned, String channel) {
        if (owned.remove(channel)) {
            channelSessions.compute(channel, (key, sessionIds) -> {
                if (sessionIds == null) {
                    return null;
                }
                sessionIds.remove(sessionId);
                return sessionIds.isEmpty() ? null : sessionIds;
            });
        }
    }

    public int countAll() {
        return sessionMap.size();
    }

    /**
     * 连接关闭时清理其全部频道反向索引，避免继续收到推送。
     *
     * @param sessionId 已登记连接ID
     */
    private void unsubscribeAll(String sessionId) {
        CopyOnWriteArraySet<String> owned = sessionChannels.remove(sessionId);
        if (owned == null) {
            return;
        }
        for (String channel : owned) {
            channelSessions.compute(channel, (key, sessionIds) -> {
                if (sessionIds == null) {
                    return null;
                }
                sessionIds.remove(sessionId);
                return sessionIds.isEmpty() ? null : sessionIds;
            });
        }
    }

    /**
     * 尝试投递到指定出站流，失败记录结果类别但不记录消息正文。
     *
     * @param sessionId 已登记连接ID
     * @param sink 当前连接的出站缓冲区
     * @param jsonMsg 已经序列化的在线消息
     */
    private void emit(String sessionId, Sinks.Many<String> sink, String jsonMsg) {
        Sinks.EmitResult result = sink.tryEmitNext(jsonMsg);
        if (result.isFailure()) {
            Metrics.counter("peach.websocket.send.failure", "reason", result.name()).increment();
            log.warn("WebSocket push failed, sessionId={}, result={}", sessionId, result);
        }
    }
}
