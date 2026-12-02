package com.peach.setting.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;

/**
 * 租户基础配置初始化命令，仅受信服务可调用。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@Data
@Schema(description = "租户配置初始化命令")
public class TenantProvisioningDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 8731492607126030182L;

    @Schema(description = "真实租户业务ID")
    @NotBlank
    @Pattern(regexp = "[A-Za-z0-9-]{1,36}")
    private String tenantId;

    @Schema(description = "固定初始化幂等键，不含认证秘密")
    @NotBlank
    @Pattern(regexp = "TENANT:[A-Za-z0-9-]{1,36}:SETTING:v1")
    private String initKey;
}
