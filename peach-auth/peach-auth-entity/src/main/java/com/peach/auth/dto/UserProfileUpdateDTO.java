package com.peach.auth.dto;

import java.io.Serial;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import com.peach.common.constant.ValidationMessageKey;

/**
 * 个人资料更新参数。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
@Data
@Schema(description = "个人资料更新参数")
public class UserProfileUpdateDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = -2319857262756514426L;

    @Schema(description = "用户名称")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 50, message = ValidationMessageKey.FIELD_LENGTH)
    private String userName;

    @Schema(description = "手机号")
    @Size(max = 20, message = ValidationMessageKey.FIELD_LENGTH)
    private String mobilePhone;

    @Schema(description = "邮箱")
    @Email(message = ValidationMessageKey.FIELD_PATTERN)
    @Size(max = 100, message = ValidationMessageKey.FIELD_LENGTH)
    private String email;
}
