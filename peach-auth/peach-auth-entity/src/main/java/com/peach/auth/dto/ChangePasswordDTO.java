package com.peach.auth.dto;

import com.peach.common.constant.ValidationMessageKey;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 本人修改密码，仅接收 RSA 密文。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30
 */
@Getter
@Setter
public class ChangePasswordDTO {

    @Schema(description = "当前密码", accessMode = Schema.AccessMode.WRITE_ONLY)
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 1024, message = ValidationMessageKey.FIELD_LENGTH)
    private String currentPassword;

    @Schema(description = "新密码", accessMode = Schema.AccessMode.WRITE_ONLY)
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 1024, message = ValidationMessageKey.FIELD_LENGTH)
    private String newPassword;
}
