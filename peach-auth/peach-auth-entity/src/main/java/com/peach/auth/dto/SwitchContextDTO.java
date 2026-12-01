package com.peach.auth.dto;

import java.io.Serial;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.io.Serializable;

/**
 * 切换当前租户机构上下文参数。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 20:30
 */
@Data
@Schema(description = "切换当前租户机构上下文参数")
public class SwitchContextDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = -4932451809499849490L;


    @Schema(description = "租户ID")
    @Size(max = 64, message = "Tenant ID is too long")
    private String tenantId;

    @Schema(description = "机构ID")
    @Size(max = 64, message = "Organization ID is too long")
    private String orgId;

    @Pattern(regexp = "PLATFORM|TENANT", message = "Invalid authorization domain")
    @Schema(description = "目标权限域；平台切换时不填写租户和机构")
    private String authDomain;
}
