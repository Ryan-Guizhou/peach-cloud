package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 安全流程数据库专用投影，不作为接口响应。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@Getter
@Setter
@Schema(description = "账号安全内部投影", hidden = true)
public class AccountSecurityVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7843926705584106231L;

    @Schema(description = "用户业务ID")
    private String userId;
    @Schema(description = "用户账号")
    private String userCode;
    @Schema(description = "账号状态")
    private String status;
    @JsonIgnore
    @Schema(description = "存储的密码凭证", hidden = true)
    private String password;
    @JsonIgnore
    @Schema(description = "账号绑定邮箱密文", hidden = true)
    private String email;
    @JsonIgnore
    @Schema(description = "账号绑定手机号密文", hidden = true)
    private String mobilePhone;
    @JsonIgnore
    @Schema(description = "账号授权版本", hidden = true)
    private Long authVersion;
    @Schema(description = "邮箱是否已验证")
    private Integer emailVerified;
    @Schema(description = "手机号是否已验证")
    private Integer mobileVerified;
    @Schema(description = "是否允许邮箱登录")
    private Integer emailLoginEnabled;
    @Schema(description = "是否允许手机号登录")
    private Integer mobileLoginEnabled;
}
