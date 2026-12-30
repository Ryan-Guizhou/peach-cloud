package com.peach.captcha.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.captcha.model.PointVO;
import com.peach.common.util.StringUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * 验证码协议对象与 JSON 文本之间的转换。
 *
 * 统一走 Jackson，不再手写字符串拼接与切分，避免字段顺序、转义和空值处理产生歧义。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/21 18:10
 */
@Slf4j
public final class JsonUtil {

    /**
     * 验证码协议专用的序列化器；忽略未知字段以兼容前后端字段增删。
     */
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private JsonUtil() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 将坐标数组解析为对象列表。
     *
     * @param text JSON 数组文本
     * @return 坐标列表；文本为空时返回空列表
     */
    public static List<PointVO> parseArray(String text) {
        if (StringUtil.isBlank(text)) {
            return List.of();
        }
        try {
            return MAPPER.readValue(text, new TypeReference<List<PointVO>>() { });
        } catch (Exception ex) {
            log.warn("Invalid captcha coordinate array, reason={}", ex.getClass().getSimpleName());
            return List.of();
        }
    }

    /**
     * 将 JSON 文本解析为坐标。
     *
     * @param text JSON 文本
     * @return 坐标对象；文本为空或非法时返回 {@code null}
     */
    public static PointVO parseObject(String text) {
        if (StringUtil.isBlank(text)) {
            return null;
        }
        try {
            return MAPPER.readValue(text, PointVO.class);
        } catch (Exception ex) {
            log.warn("Invalid captcha coordinates, reason={}", ex.getClass().getSimpleName());
            return null;
        }
    }

    /**
     * 将对象序列化为 JSON 文本。
     *
     * @param object 序列化对象
     * @return JSON 文本
     * @throws IllegalStateException 序列化失败
     */
    public static String toJsonString(Object object) {
        try {
            return MAPPER.writeValueAsString(object);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize captcha payload", ex);
        }
    }
}
