package com.peach.message.dto;

import java.io.Serial;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;
import com.peach.common.constant.ValidationMessageKey;

/**
 * 站内信已读标记入参，接收人由登录上下文确定。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/23 14:45
 */
@Data
@Schema(description = "站内消息已读确认参数")
public class MessageReadDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 2536997030690148829L;

    @Schema(description = "消息ID")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    private String messageId;

    @Schema(description = "接收人ID")
    private String receiverId;
}
