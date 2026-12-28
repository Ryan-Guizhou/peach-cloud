package com.peach.satoken.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.common.response.Response;
import com.peach.common.util.language.PublishedJsonCache;
import com.peach.common.util.language.TranslationSnapshot;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * 在业务响应和异常响应输出前应用当前已发布语言，保留原业务状态码。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:44
 */
@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class PlatformResponseLocalizer implements ResponseBodyAdvice<Object> {
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final PublishedJsonCache<TranslationSnapshot> snapshots = new PublishedJsonCache<>();

    @Override
    public boolean supports(MethodParameter method, Class<? extends HttpMessageConverter<?>> converter) {
        return Response.class.isAssignableFrom(method.getParameterType());
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter method, MediaType mediaType,
            Class<? extends HttpMessageConverter<?>> converter, ServerHttpRequest request, ServerHttpResponse response) {
        if (!(body instanceof Response result)) {
            return body;
        }
        String requested = request.getHeaders().getFirst("Accept-Language");
        try {
            String json = redis.opsForValue().get(TranslationSnapshot.REDIS_KEY);
            if (json == null) {
                return body;
            }
            TranslationSnapshot snapshot = snapshots.resolve(json, this::parse);
            if (snapshot == null) {
                return body;
            }
            String locale = snapshot.resolveLocale(requested);
            result.setMsg(snapshot.translate(locale, result.getCode(), result.getMsg()));
            response.getHeaders().set("Content-Language", locale.replace('_', '-'));
        } catch (RuntimeException exception) {
            // 已有安全响应仍可返回；不使用缓存中的旧翻译冒充当前版本。
            log.warn("Published response translation is unavailable, reason={}", exception.getClass().getSimpleName());
        }
        return body;
    }

    /**
     * 解析当前发布的语言快照。
     *
     * @param json Redis 中的快照原文
     * @return 翻译快照
     */
    private TranslationSnapshot parse(String json) {
        try {
            return objectMapper.readValue(json, TranslationSnapshot.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Published translation snapshot is invalid", exception);
        }
    }
}
