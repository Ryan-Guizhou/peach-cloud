package com.peach.auth.dto;

import java.io.Serial;

import com.peach.auth.group.LoginGroup;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.ToString;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serializable;

/**
 * 登录DTO。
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

    @Schema(description = "全局登录账号；联系方式登录仅在验证索引能力启用后开放")
    @NotBlank(message = "Username must not be blank", groups = {LoginGroup.Login.class})
    @Size(min = 1, max = 254, message = "Identifier length must be 1-254 characters", groups = {LoginGroup.Login.class})
    private String username;

    @Schema(description = "登录标识类型：USER_CODE、EMAIL、MOBILE_PHONE")
    private String loginType;

    @Schema(description = "密码")
    @NotBlank(message = "Password must not be blank", groups = {LoginGroup.Login.class})
    @Size(max = 1024, message = "Password ciphertext must not exceed 1024 characters", groups = {LoginGroup.Login.class})
    @ToString.Exclude
    private String password;


    @Schema(description = "租户ID")
    private String tenantId;

    @Schema(description = "机构ID")
    private String orgId;

    @Schema(description = "滑块验证码二次校验凭证，启用验证码时须先通过 /auth/checkCaptcha 获取")
    @Size(max = 2048, message = "Captcha credential must not exceed 2048 characters", groups = {LoginGroup.Login.class})
    @ToString.Exclude
    private String captchaVerification;

    @Schema(description = "验证码客户端标识，与 getCaptcha/checkCaptcha 保持一致")
    @Size(max = 128, message = "Client uid must not exceed 128 characters", groups = {LoginGroup.Login.class})
    private String clientUid;
}
