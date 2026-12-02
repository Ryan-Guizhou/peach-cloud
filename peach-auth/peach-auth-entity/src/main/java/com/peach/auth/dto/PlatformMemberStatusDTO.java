package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 独立平台成员状态变更命令。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 18:10
 */
@Data
@Schema(description = "平台成员状态变更")
public class PlatformMemberStatusDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7715082319661208421L;

    @NotBlank(message = "Target user ID is required")
    @Size(max = 32, message = "Target user ID is too long")
    @Schema(description = "目标全局用户业务ID")
    private String userId;

    @NotNull(message = "Member version is required")
    @PositiveOrZero(message = "Member version must be nonnegative")
    @Schema(description = "成员版本")
    private Long version;

    @NotNull(message = "Target member state is required")
    @Schema(description = "是否启用平台身份")
    private Boolean enabled;
}
