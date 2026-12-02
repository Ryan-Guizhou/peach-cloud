package com.peach.auth.service.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.auth.vo.LoginContextSelectionVO;
import com.peach.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Indexed;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

/**
 * 一次性登录选择票据。Redis 仅保存随机票据摘要及最小认证绑定，原子消费兼容 Redis 3.x。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 16:05
 */
@Indexed
@Component
@RequiredArgsConstructor
public class LoginTicketService {

    /** 票据有效期，超过时间必须重新认证。 */
    public static final long TTL_SECONDS = 120L;

    /** 独立于业务会话的票据命名空间。 */
    private static final String PREFIX = "peach:auth:login-ticket:";

    /** 密码学随机源。 */
    private static final SecureRandom RANDOM = new SecureRandom();

    /** Redis 3.x 原子读后删除，不能以分开的 GET 和 DEL 实现。 */
    private static final DefaultRedisScript<String> CONSUME = new DefaultRedisScript<>(
            "local v=redis.call('GET',KEYS[1]); if v then redis.call('DEL',KEYS[1]); end; return v", String.class);

    private final StringRedisTemplate redisTemplate;

    private final ObjectMapper objectMapper;

    /**
     * 签发只用于选择空间的票据，不创建业务令牌。
     * @param userId 已认证的用户业务 ID
     * @param credential 当前已验证的存储凭证
     * @param authVersion 当前已验证的账号授权版本
     * @param choices 已查询的可用租户机构
     * @return 供当前认证客户端持有的不透明票据
     */
    public String issue(String userId, String credential, long authVersion, List<LoginContextSelectionVO.Choice> choices) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String ticket = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Binding binding = new Binding(userId, digest(credential), authVersion, List.copyOf(choices));
        try {
            String value = objectMapper.writeValueAsString(binding);
            Boolean created = redisTemplate.opsForValue().setIfAbsent(PREFIX + digest(ticket), value,
                    Duration.ofSeconds(TTL_SECONDS));
            if (!Boolean.TRUE.equals(created)) {
                throw new BusinessException("Unable to create login ticket");
            }
            return ticket;
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize login ticket", exception);
        }
    }

    /**
     * 消费票据。格式错误、过期或已消费均拒绝；存储异常不得回退为登录成功。
     * @param ticket 客户端提交的随机票据
     * @return 唯一一次有效的认证绑定；无有效票据返回 null
     */
    public Binding consume(String ticket) {
        if (ticket == null || !ticket.matches("[A-Za-z0-9_-]{43}")) {
            return null;
        }
        String value = redisTemplate.execute(CONSUME, List.of(PREFIX + digest(ticket)));
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.readValue(value, Binding.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Invalid login ticket binding", exception);
        }
    }

    /**
     * 计算当前认证凭证摘要；选择空间时与签发时比较，阻止已变化的凭证继续登录。
     * @param value 不可逆密码存储值或随机票据
     * @return SHA-256 十六进制摘要
     */
    public static String digest(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    /**
     * 仅供服务端保存和解析的一次性认证绑定，旧票据缺少账号版本时拒绝兑换。
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/1 17:10
     */
    public record Binding(String userId, String credentialDigest, Long authVersion,
                          List<LoginContextSelectionVO.Choice> choices) {
    }
}
