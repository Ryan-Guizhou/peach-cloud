package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 平台普通角色、显式资源及固定治理目标配置。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Data
@Schema(description = "平台角色工作区")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PlatformRoleWorkspaceVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 67289145093180742L;
    @Schema(description = "角色")
    private RoleVO role;
    @Schema(description = "普通可授予平台资源")
    private List<ResourceVO> resources;
    @Schema(description = "明确资源ID")
    private List<String> resourceIds;
    @Schema(description = "受任命全局用户ID")
    private List<String> userIds;
    @Schema(description = "明确可管理租户")
    private List<String> targetTenantIds;
}
