package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;

/**
 * 组织移动或状态变更命令，预览修订号由服务端计算。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 21:00
 */
@Data
@Schema(description = "组织结构变更命令")
public class OrganizationChangeDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 718326490112630183L;

    @Schema(description = "目标机构ID")
    @NotBlank
    @Size(max = 32)
    private String orgId;

    @Schema(description = "记录版本")
    @NotNull
    private Long version;

    @Schema(description = "移动的目标父机构ID")
    @Size(max = 32)
    private String parentOrgId;

    @Schema(description = "显式确认权限影响")
    private boolean confirmed;

    @Schema(description = "服务端影响预览修订号")
    @Size(max = 64)
    private String revision;

    @Schema(description = "目标状态ENABLE或DISABLE")
    @Size(max = 16)
    private String status;
}
