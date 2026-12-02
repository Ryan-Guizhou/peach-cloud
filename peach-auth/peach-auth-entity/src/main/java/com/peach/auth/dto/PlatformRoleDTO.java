package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 平台普通角色完整配置；资源和可管理租户分别显式指定。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Data
@Schema(description = "平台普通角色配置")
public class PlatformRoleDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 81794061235098527L;
    @Size(max = 32) @Schema(description = "更新角色ID，新建为空")
    private String roleId;
    @Schema(description = "更新角色版本")
    private Long version;
    @NotBlank @Size(max = 64) @Schema(description = "角色名称")
    private String roleName;
    @NotNull @Size(max = 500) @Schema(description = "明确普通全局资源ID")
    private List<@NotBlank @Size(max = 32) String> resourceIds;
    @NotNull @Size(max = 100) @Schema(description = "受任命已有全局用户ID")
    private List<@NotBlank @Size(max = 32) String> userIds;
    @NotNull @Size(max = 100) @Schema(description = "明确可治理真实租户，空不表示全租户")
    private List<@NotBlank @Size(max = 32) String> targetTenantIds;
}
