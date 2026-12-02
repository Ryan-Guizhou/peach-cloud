package com.peach.satoken.internal;

import com.peach.common.constant.InternalEndpointPolicy;

import com.peach.common.security.ServiceRequestSignature;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;

/**
 * 内部服务专用入口验证受众、动作白名单、正文签名和一次性随机数。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
public class TrustedServiceFilter extends OncePerRequestFilter {

    /** 允许缓存的内部请求体最大字节数。 */
    private static final int MAX_BODY = 1024 * 1024;

    private final Environment environment;

    private final StringRedisTemplate redis;

    public TrustedServiceFilter(Environment environment, StringRedisTemplate redis) {
        this.environment = environment;
        this.redis = redis;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        TrustedServiceContext.clear();
        if (!InternalEndpointPolicy.requiresServiceIdentity(request.getRequestURI())) {
            chain.doFilter(request, response);
            return;
        }
        byte[] body = request.getInputStream().readNBytes(MAX_BODY + 1);
        if (body.length > MAX_BODY) {
            response.sendError(413, "Internal request is too large");
            return;
        }
        try {
            String caller = header(request, "Caller");
            String audience = header(request, "Audience");
            String action = header(request, "Action");
            String tenant = request.getHeader("X-Peach-Target-Tenant");
            String timestamp = header(request, "Time");
            String nonce = header(request, "Nonce");
            String signature = header(request, "Signature");
            long issuedAt = Long.parseLong(timestamp);
            long now = Instant.now().getEpochSecond();
            if (!caller.matches("[A-Za-z0-9_-]{1,64}") || !nonce.matches("[a-fA-F0-9]{32}")
                    || tenant == null || !tenant.matches("[A-Za-z0-9_-]{1,64}")
                    || !audience.equals(environment.getProperty("spring.application.name"))
                    || issuedAt < now - 60 || issuedAt > now + 60) {
                throw new SecurityException("Service identity rejected");
            }
            String key = environment.getRequiredProperty("peach.internal-service.keys." + caller);
            String grants = environment.getProperty("peach.internal-service.actions." + caller, "");
            if (Arrays.stream(grants.split(",")).map(String::trim).noneMatch(action::equals)) {
                throw new SecurityException("Service action rejected");
            }
            String path = request.getRequestURI() + (request.getQueryString() == null ? "" : "?" + request.getQueryString());
            String expected = ServiceRequestSignature.sign(key, caller, audience, action, tenant,
                    request.getMethod(), path, timestamp, nonce, body);
            if (!ServiceRequestSignature.matches(expected, signature)
                    || !Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(
                            "peach:security:service:nonce:" + caller + ":" + nonce, "1", Duration.ofSeconds(130)))) {
                throw new SecurityException("Service signature rejected");
            }
            TrustedServiceContext.set(new TrustedServiceContext.Identity(caller, audience, action, tenant));
        } catch (RuntimeException exception) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Trusted service authentication failed");
            return;
        }
        try {
            chain.doFilter(new BufferedRequest(request, body), response);
        } finally {
            TrustedServiceContext.clear();
        }
    }

    /**
     * 读取并校验服务签名请求头的存在性和长度。
     * @param request HTTP 请求
     * @param field 服务请求头字段
     * @return 合法的请求头值
     */
    private String header(HttpServletRequest request, String field) {
        String value = request.getHeader("X-Peach-Service-" + field);
        if (value == null || value.length() > 256) {
            throw new SecurityException("Service header missing");
        }
        return value;
    }

    /**
     * 仅缓存有界内部 JSON 请求，供验签后控制器重新读取。
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/1 20:00
     */
    private static final class BufferedRequest extends HttpServletRequestWrapper {

        private final byte[] body;

        private BufferedRequest(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream input = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override
                public int read() {
                    return input.read();
                }

                @Override
                public boolean isFinished() {
                    return input.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener listener) {
                    throw new IllegalStateException("Asynchronous internal request bodies are unsupported");
                }
            };
        }
    }
}
