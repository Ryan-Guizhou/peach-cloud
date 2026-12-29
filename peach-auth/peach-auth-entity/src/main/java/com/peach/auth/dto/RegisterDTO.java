package com.peach.auth.dto;

import java.io.Serial;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.auth.group.LoginGroup;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.groups.Default;
import java.io.Serializable;

/**
 * 注册入参，校验账号、密码与确认密码后创建机构内的普通用户。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/21 20:42
 */
@Data
@Schema(description = "登录DTO")
public class RegisterDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = -4598791669753033302L;

    @Schema(description = "用户名,可以是手机号、邮箱、账号")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED, groups = {LoginGroup.Register.class})
    @Size(min = 5, max = 20, message = ValidationMessageKey.FIELD_LENGTH,
            groups = {Default.class, LoginGroup.Register.class})
    private String username;

    @Schema(description = "密码")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED,groups = {LoginGroup.Register.class})
    @Size(min = 9, max = 20, message = ValidationMessageKey.FIELD_LENGTH,
            groups = {Default.class, LoginGroup.Register.class})
    private String password;


    @Schema(description = "密码")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED,groups = {LoginGroup.Register.class})
    @Size(min = 9, max = 20, message = ValidationMessageKey.FIELD_LENGTH,
            groups = {Default.class, LoginGroup.Register.class})
    private String confirmPassword;


}
