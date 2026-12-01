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
 * 密码认证后的一次性租户机构选择请求。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 16:05
 */
@Data
@Schema(description = "选择已认证账号的登录空间")
public class SelectContextDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1986385014479632012L;

    @ToString.Exclude
    @NotBlank(message = "Login ticket is required")
    @Pattern(regexp = "[A-Za-z0-9_-]{43}", message = "Login ticket format is invalid")
    @Schema(description = "短时一次性登录票据")
    private String ticket;

    @Size(max = 64, message = "Tenant ID is too long")
    @Schema(description = "租户业务ID")
    private String tenantId;

    @Size(max = 64, message = "Organization ID is too long")
    @Schema(description = "机构业务ID")
    private String orgId;

    @Pattern(regexp = "PLATFORM|TENANT", message = "Invalid authorization domain")
    @Schema(description = "目标权限域；平台选择时不填写租户和机构")
    private String authDomain;

    @Schema(description = "明确接受票据绑定的管理员邀请；普通工作空间登录不填写或为false")
    private Boolean acceptInvitation;
}
