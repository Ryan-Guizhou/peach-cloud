package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 账号激活、恢复与本人联系方式验证命令。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@Data
@ToString(onlyExplicitlyIncluded = true)
@Schema(description = "账号验证请求")
public class AccountChallengeDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 6989519626864317201L;

    @Schema(description = "用途：ACTIVATE、RECOVER、CONTACT")
    @Size(max = 16, message = "Purpose is too long")
    private String purpose;

    @Schema(description = "标识类型：USER_CODE、EMAIL、MOBILE_PHONE")
    @Size(max = 20, message = "Login type is too long")
    private String loginType;

    @Schema(description = "账号或明确类型的已验证登录标识")
    @Size(max = 254, message = "Identifier is too long")
    private String username;

    @Schema(description = "本人需要验证的新联系方式")
    @Size(max = 254, message = "Contact is too long")
    private String contact;

    @Schema(description = "本人当前密码RSA载荷")
    @Size(max = 1024, message = "Credential is too long")
    private String password;

    @Schema(description = "验证码挑战回执")
    @Size(max = 2048, message = "Captcha credential is too long")
    private String captchaVerification;

    @Schema(description = "验证码客户端标识")
    @Size(max = 128, message = "Client identifier is too long")
    private String clientUid;

    @Schema(description = "验证完成后是否启用该联系方式登录")
    private boolean enableLogin;
}
