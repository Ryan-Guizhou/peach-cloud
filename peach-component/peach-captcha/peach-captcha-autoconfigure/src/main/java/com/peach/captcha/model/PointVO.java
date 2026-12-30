package com.peach.captcha.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.peach.captcha.util.JsonUtil;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;

/**
 * 验证码坐标与挑战密钥。
 *
 * @param secretKey 验证码密钥；未启用坐标加密时为空
 * @param x 横坐标
 * @param y 纵坐标
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/30 11:06
 */
@Schema(description = "验证码坐标视图对象")
public record PointVO(
        @Schema(description = "验证码密钥") String secretKey,
        @Schema(description = "横坐标") int x,
        @Schema(description = "纵坐标") int y) implements Serializable {

    @Serial
    private static final long serialVersionUID = -2118960679939189710L;

    public PointVO(int x, int y) {
        this(null, x, y);
    }

    /**
     * 序列化为 JSON 文本写入挑战缓存；反序列化入口为 {@link #parseJson(String)}。
     *
     * @return JSON 文本
     */
    @JsonIgnore
    public String toJsonString() {
        return JsonUtil.toJsonString(this);
    }

    /**
     * 从 JSON 文本恢复坐标；文本非法时返回 {@code null}，由调用方按验证码失效处理。
     *
     * @param jsonStr JSON 文本
     * @return 解析后的坐标
     */
    public static PointVO parseJson(String jsonStr) {
        return JsonUtil.parseObject(jsonStr);
    }
}
