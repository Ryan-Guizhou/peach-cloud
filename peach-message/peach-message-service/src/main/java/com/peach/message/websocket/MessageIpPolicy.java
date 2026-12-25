package com.peach.message.websocket;

import com.alibaba.fastjson.JSON;
import com.peach.common.security.IpWhitelistPolicy;
import com.peach.common.util.IpNetwork;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.socket.WebSocketSession;
import java.util.List;

/**
 * 已建立连接复核当前发布的IP策略，不使用过期规则降级。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:59
 */
@Component
@RequiredArgsConstructor
public class MessageIpPolicy {
    private final StringRedisTemplate redis;
    private volatile Snapshot cached;
    /**
     * 读取当前已发布IP策略复核连接，策略缺失或无匹配规则时拒绝访问。
     * @param session 当前WebSocket连接
     * @return 当前连接是否仍被已发布策略允许
     */
    public boolean allowed(WebSocketSession session) {
        String json = redis.opsForValue().get(IpWhitelistPolicy.REDIS_KEY);
        if (json == null) {
            return false;
        }
        Snapshot snapshot = cached;
        if (snapshot == null || !snapshot.json().equals(json)) {
            IpWhitelistPolicy policy = JSON.parseObject(json, IpWhitelistPolicy.class);
            if (policy == null || policy.getRevision() < 1 || policy.getNetworks() == null) {
                return false;
            }
            snapshot = new Snapshot(json, policy.isEnabled(), policy.getNetworks().stream().map(IpNetwork::parse).toList());
            cached = snapshot;
        }
        if (!snapshot.enabled()) {
            return true;
        }
        // Same-Token过滤器保证只有受信网关能够提供该头。
        String client = session.getHandshakeInfo().getHeaders().getFirst("X-Peach-Client-IP");
        return client != null && snapshot.networks().stream().anyMatch(network -> network.contains(client));
    }
    /**
     * 解析后的策略快照。
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/12 20:59
     */
    private record Snapshot(String json, boolean enabled, List<IpNetwork> networks) {
    }
}
