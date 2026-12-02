package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 平台对待激活租户的能力状态变更命令；不包含角色授权。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Data
@Schema(description = "租户能力配置命令")
public class TenantCapabilityDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 6832491754105627801L;

    @NotBlank(message = "Tenant ID is required")
    @Size(max = 32, message = "Tenant ID is too long")
    @Schema(description = "真实租户业务ID")
    private String tenantId;

    @NotBlank(message = "Capability kind is required")
    @Pattern(regexp = "FUNCTION|RESOURCE", message = "Invalid capability kind")
    @Schema(description = "能力类别：FUNCTION、RESOURCE")
    private String kind;

    @NotBlank(message = "Definition ID is required")
    @Size(max = 32, message = "Definition ID is too long")
    @Schema(description = "全局定义业务ID")
    private String definitionId;

    @NotBlank(message = "Target state is required")
    @Pattern(regexp = "ENABLED|DISABLED|REVOKED", message = "Invalid entitlement state")
    @Schema(description = "目标状态")
    private String state;

    @PositiveOrZero(message = "Version must be nonnegative")
    @Schema(description = "当前授权记录版本；首次开通为空")
    private Long version;
}
