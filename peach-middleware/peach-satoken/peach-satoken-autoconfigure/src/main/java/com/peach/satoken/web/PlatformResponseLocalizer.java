package com.peach.satoken.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.common.response.Response;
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
import java.util.Map;

/**
 * 在业务响应和异常响应输出前应用当前已发布语言，保留原业务状态码。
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
    private volatile String cachedJson;
    private volatile TranslationSnapshot cached;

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
            TranslationSnapshot snapshot;
            synchronized (this) {
                if (!json.equals(cachedJson)) {
                    cached = objectMapper.readValue(json, TranslationSnapshot.class);
                    cachedJson = json;
                }
                snapshot = cached;
            }
            String locale = resolveLocale(requested, snapshot);
            Map<String, String> defaults = snapshot.getBackend().getOrDefault(snapshot.getDefaultLocale(), Map.of());
            Map<String, String> texts = snapshot.getBackend().getOrDefault(locale, defaults);
            String key = result.getMsg();
            String translated = key == null ? null : texts.getOrDefault(key, defaults.get(key));
            if (translated == null) {
                String responseKey = "response." + result.getCode();
                translated = texts.getOrDefault(responseKey, defaults.get(responseKey));
            }
            if (translated != null) {
                result.setMsg(translated);
            }
            response.getHeaders().set("Content-Language", locale.replace('_', '-'));
        } catch (JsonProcessingException | RuntimeException exception) {
            // 已有安全响应仍可返回；不使用缓存中的旧翻译冒充当前版本。
            log.warn("Published response translation is unavailable, reason={}", exception.getClass().getSimpleName());
        }
        return body;
    }

    /**
     * 在已启用语言中匹配请求语言，未匹配时回退配置默认值。
     * @param requested Accept-Language请求头
     * @param snapshot 当前已发布语言资源
     * @return 实际响应语言
     */
    private String resolveLocale(String requested, TranslationSnapshot snapshot) {
        if (requested == null || requested.isBlank()) {
            return snapshot.getDefaultLocale();
        }
        String candidate = requested.split(",")[0].split(";")[0].trim().replace('-', '_');
        return snapshot.getLocales().stream().filter(item -> item.equalsIgnoreCase(candidate)
                || (!candidate.contains("_") && item.toLowerCase(java.util.Locale.ROOT)
                    .startsWith(candidate.toLowerCase(java.util.Locale.ROOT) + "_")))
                .findFirst().orElse(snapshot.getDefaultLocale());
    }
}
