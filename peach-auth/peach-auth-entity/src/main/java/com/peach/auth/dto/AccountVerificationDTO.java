package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 一次性验证码兑换，秘密不进入对象字符串表示。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@Data
@ToString(onlyExplicitlyIncluded = true)
@Schema(description = "账号验证兑换")
public class AccountVerificationDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 6989519626864317202L;

    @Schema(description = "随机挑战ID")
    @NotBlank(message = "Challenge is required")
    @Pattern(regexp = "[A-Za-z0-9_-]{43}", message = "Invalid challenge")
    private String challengeId;

    @Schema(description = "收到的一次性验证码")
    @NotBlank(message = "Code is required")
    @Pattern(regexp = "[0-9]{6}", message = "Code must contain six digits")
    private String code;

    @Schema(description = "激活或恢复时的新密码RSA载荷")
    @Size(max = 1024, message = "Credential is too long")
    private String newPassword;
}
