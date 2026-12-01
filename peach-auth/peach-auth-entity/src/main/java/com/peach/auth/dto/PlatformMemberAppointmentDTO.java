package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 受保护的平台超管任命命令；目标账号必须已存在。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 18:10
 */
@Data
@Schema(description = "平台超管任命")
public class PlatformMemberAppointmentDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7925461920011682543L;

    @NotBlank(message = "Target account is required")
    @Size(max = 32, message = "Target account is too long")
    @Schema(description = "被任命的现有账号")
    private String username;
}
