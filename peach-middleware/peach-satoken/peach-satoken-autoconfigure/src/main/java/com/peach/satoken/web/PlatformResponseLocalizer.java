package com.peach.satoken.web;

import com.peach.common.constant.PubCommonConst;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Set;
import java.util.function.UnaryOperator;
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
import com.peach.redis.tool.RedisDao;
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
    private static final Set<String> TEXT_FIELDS = Set.of("title", "summary", "description", "example");
    private static final Set<String> MAP_FIELDS = Set.of("properties", "schemas", "paths", "responses",
            "headers", "examples", "links", "callbacks", "securitySchemes", "requestBodies", "content");
    private final RedisDao redis;
    private final ObjectMapper objectMapper;
    private final PublishedJsonCache<TranslationSnapshot> snapshots = new PublishedJsonCache<>();

    @Override
    public boolean supports(MethodParameter method, Class<? extends HttpMessageConverter<?>> converter) {
        return Response.class.isAssignableFrom(method.getParameterType())
                || isDocument(method);
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter method, MediaType mediaType,
            Class<? extends HttpMessageConverter<?>> converter, ServerHttpRequest request, ServerHttpResponse response) {
        if (!(body instanceof Response) && !(body instanceof byte[] && isDocument(method))) {
            return body;
        }
        String requested = request.getHeaders().getFirst(PubCommonConst.HEADER_ACCEPT_LANGUAGE);
        try {
            String json = (String) redis.vGet(TranslationSnapshot.REDIS_KEY);
            if (json == null) {
                return body;
            }
            TranslationSnapshot snapshot = snapshots.resolve(json, this::parse);
            if (snapshot == null) {
                return body;
            }
            String locale = snapshot.resolveLocale(requested);
            if (body instanceof Response result) {
                result.setMsg(snapshot.translate(locale, result.getCode(), result.getMsg()));
            } else {
                JsonNode document = objectMapper.readTree((byte[]) body);
                localize(document, "", snapshot, locale);
                body = objectMapper.writeValueAsBytes(document);
                response.getHeaders().remove("Content-Length");
                response.getHeaders().add("Vary", PubCommonConst.HEADER_ACCEPT_LANGUAGE);
            }
            response.getHeaders().set("Content-Language", locale.replace('_', '-'));
        } catch (java.io.IOException | RuntimeException exception) {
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

    private boolean isDocument(MethodParameter method) {
        return method.getParameterType() == byte[].class
                && method.getContainingClass().getName().startsWith("org.springdoc.")
                && method.getMethod() != null && method.getMethod().getName().equals("openapiJson");
    }

    /** 仅处理本次响应的副本，避免污染不同语言共用的 OpenAPI 模型。 */
    private void localize(JsonNode node, String context, TranslationSnapshot snapshot, String locale) {
        if (node instanceof ArrayNode array) {
            for (int index = 0; index < array.size(); index++) {
                JsonNode item = array.get(index);
                if ("tags".equals(context) && item.isTextual()) {
                    array.set(index, array.textNode(snapshot.presentation(locale, item.textValue())));
                } else {
                    localize(item, context, snapshot, locale);
                }
            }
        } else if (node instanceof ObjectNode object) {
            object.fields().forEachRemaining(entry -> {
                String field = entry.getKey();
                JsonNode value = entry.getValue();
                if (MAP_FIELDS.contains(context)) {
                    localize(value, "", snapshot, locale);
                } else if (value.isTextual() && (TEXT_FIELDS.contains(field)
                        || ("tags".equals(context) && "name".equals(field)))) {
                    object.put(field, snapshot.presentation(locale, value.textValue()));
                } else if (!"example".equals(field) && !"value".equals(field) && !"default".equals(field)
                        && !"enum".equals(field) && !field.startsWith("x-")) {
                    localize(value, field, snapshot, locale);
                }
            });
        }
    }

    /** 为同一页的展示字段复用一份语言快照，发布服务故障时保留原文。 */
    public UnaryOperator<String> labels(String requested) {
        try {
            TranslationSnapshot snapshot = snapshots.resolve((String) redis.vGet(TranslationSnapshot.REDIS_KEY), this::parse);
            if (snapshot != null) {
                String locale = snapshot.resolveLocale(requested);
                return source -> snapshot.presentation(locale, source);
            }
        } catch (RuntimeException ex) {
            log.warn("Published labels unavailable, reason={}", ex.getClass().getSimpleName());
        }
        return UnaryOperator.identity();
    }
}
