package com.peach.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 当前用户修改密码命令，账号身份由服务端认证上下文确定。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 17:10
 */
@Data
@Schema(description = "当前用户修改密码")
public class ChangePasswordDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = -727483015916854327L;

    @NotBlank(message = "Current password must not be blank")
    @Size(max = 1024, message = "Current password ciphertext must not exceed 1024 characters")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(description = "当前密码RSA密文", accessMode = Schema.AccessMode.WRITE_ONLY)
    @ToString.Exclude
    private String oldPassword;

    @NotBlank(message = "New password must not be blank")
    @Size(max = 1024, message = "New password ciphertext must not exceed 1024 characters")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(description = "新密码RSA密文", accessMode = Schema.AccessMode.WRITE_ONLY)
    @ToString.Exclude
    private String newPassword;

    @Size(max = 2048, message = "Captcha credential must not exceed 2048 characters")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(description = "启用验证码时的一次性验证回执", accessMode = Schema.AccessMode.WRITE_ONLY)
    @ToString.Exclude
    private String captchaVerification;

    @Size(max = 128, message = "Client uid must not exceed 128 characters")
    @Schema(description = "验证码客户端标识")
    private String clientUid;
}
