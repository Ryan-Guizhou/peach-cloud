package com.peach.auth.dto;

import com.peach.auth.group.LoginGroup;
import com.peach.common.constant.ValidationMessageKey;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 登录入参，校验账号、密码与验证码后建立会话，不接受客户端指定身份。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/24 15:36
 */
@Data
@Schema(description = "登录DTO")
public class LoginDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = -8673490179027899291L;

    @Schema(description = "用户名，可以是手机号、邮箱、账号")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED, groups = {LoginGroup.Login.class})
    @Size(max = 100, message = ValidationMessageKey.FIELD_LENGTH, groups = LoginGroup.Login.class)
    private String username;

    @Schema(description = "密码")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED, groups = {LoginGroup.Login.class})
    @Size(max = 1024, message = ValidationMessageKey.FIELD_LENGTH, groups = {LoginGroup.Login.class})
    @ToString.Exclude
    private String password;

    @Schema(description = "机构ID")
    @Size(max = 32, message = ValidationMessageKey.FIELD_LENGTH, groups = LoginGroup.Login.class)
    private String orgId;

    @Schema(description = "登录验证码二次校验凭证，启用验证码时须先通过 /auth/checkCaptcha 获取")
    @Size(max = 2048, message = ValidationMessageKey.FIELD_LENGTH, groups = {LoginGroup.Login.class})
    @ToString.Exclude
    private String captchaVerification;

    @Schema(description = "验证码客户端标识，与 getCaptcha/checkCaptcha 保持一致")
    @Size(max = 128, message = ValidationMessageKey.FIELD_LENGTH, groups = {LoginGroup.Login.class})
    private String clientUid;

    @Schema(description = "确认替换已有会话时原样提交的一次性凭证")
    @Pattern(regexp = "[0-9a-f]{32}", message = ValidationMessageKey.FIELD_PATTERN, groups = LoginGroup.Login.class)
    @ToString.Exclude
    private String confirmationId;
}
