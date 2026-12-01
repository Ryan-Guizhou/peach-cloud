package com.peach.auth.dto;

import java.io.Serial;

import com.peach.auth.group.LoginGroup;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serializable;

/**
 * 登录DTO。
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
    @NotBlank(message = "Username must not be blank", groups = {LoginGroup.Register.class})
    @Size(min = 5, max = 20, message = "Username length must be 5-20 characters")
    private String username;

    @Schema(description = "密码")
    @NotBlank(message = "Confirm password must not be blank",groups = {LoginGroup.Register.class})
    @Size(min = 9, max = 20, message = "Password length must be 9-20 characters")
    private String password;


    @Schema(description = "密码")
    @NotBlank(message = "Confirm password must not be blank",groups = {LoginGroup.Register.class})
    @Size(min = 9, max = 20, message = "Password length must be 9-20 characters")
    private String confirmPassword;


}
