package com.peach.message.dto;

import java.io.Serial;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;
import com.peach.common.constant.ValidationMessageKey;

/**
 * 站内信撤回入参，仅允许撤回本人有权操作的消息。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/23 14:45
 */
@Data
@Schema(description = "站内消息撤回参数")
public class MessageRevokeDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = -947743914501346338L;

    @Schema(description = "来源类型")
    private String sourceType;

    @Schema(description = "来源编码")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    private String sourceCode;
}
