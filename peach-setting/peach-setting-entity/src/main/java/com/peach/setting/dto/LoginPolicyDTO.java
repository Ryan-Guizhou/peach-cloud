package com.peach.setting.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.io.Serial;
import java.io.Serializable;

/**
 * 平台管理员一次提交完整的登录验证码策略。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27 17:57
 */
@Schema(description = "全平台登录验证码设置")
public record LoginPolicyDTO(
        @Schema(description = "是否启用登录验证码")
        @NotNull Boolean enabled,
        @Schema(description = "验证码类型")
        @NotBlank @Pattern(regexp = "BLOCKPUZZLE|CLICKWORD") String type) implements Serializable {

    @Serial
    private static final long serialVersionUID = 7126843916653130482L;
}
