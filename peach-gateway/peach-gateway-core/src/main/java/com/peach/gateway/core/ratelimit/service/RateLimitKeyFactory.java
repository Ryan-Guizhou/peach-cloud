package com.peach.gateway.core.ratelimit.service;

import com.peach.gateway.core.ratelimit.constant.GatewayRateLimitConstants;
import com.peach.gateway.core.ratelimit.model.MatchedRateLimitRule;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * 生成有界长度、不可逆的限流 Redis Key。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/5 00:00
 */
@Component
public class RateLimitKeyFactory {

    /**
     * 根据规则和请求作用域生成限流键。
     *
     * @param matched 匹配的规则
     * @param clientIp 客户端地址
     * @param method 调用方法
     * @param path 路径
     * @return 限流存储键
     */
    public String create(MatchedRateLimitRule matched, String clientIp, String method, String path) {
        var rule = matched.rule();
        String uriIdentity = matched.matchedPathPattern() == null || matched.matchedPathPattern().isBlank()
                ? normalizePath(path) : matched.matchedPathPattern();
        String identity = switch (rule.scope()) {
            case GLOBAL -> "global";
            case IP -> "ip:" + hash(clientIp);
            case URI -> "uri:" + hash(rule.id() + ':' + method + ':' + uriIdentity);
            case IP_URI -> "ip-uri:" + hash(clientIp + ':' + method + ':' + uriIdentity);
        };
        return GatewayRateLimitConstants.REDIS_KEY_PREFIX + rule.id() + ':'
                + rule.algorithm().getConfigKey() + ':' + identity;
    }

    /**
     * 统一路径用于构造限流键。
     *
     * @param path 路径
     * @return 标准化路径
     */
    private String normalizePath(String path) {
        if (path == null || path.isBlank()) {
            return "/";
        }
        String normalized = path.trim();
        return normalized.startsWith("/") ? normalized : "/" + normalized;
    }

    /**
     * 将键中的动态标识转为固定长度摘要。
     *
     * @param value 待处理的值
     * @return 键标识摘要
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    private String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(String.valueOf(value).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
