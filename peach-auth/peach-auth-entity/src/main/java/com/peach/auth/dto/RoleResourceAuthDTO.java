package com.peach.auth.dto;

import java.io.Serial;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 角色资源授权参数。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 21:00
 */
@Data
@Schema(description = "角色资源授权参数")
public class RoleResourceAuthDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = -8983595099572971670L;

    @Schema(description = "机构ID")
    @NotBlank(message = "Organization id must not be blank")
    private String orgId;

    @Schema(description = "角色编码")
    @NotBlank(message = "Role code must not be blank")
    private String partyCode;

    @Schema(description = "资源授权列表")
    @Valid
    private List<RoleResourceItemDTO> resourceList;

    /**
     * 指定角色授权范围内的一项资源及其操作权限。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/8/13 19:15
     */
    @Data
    @Schema(description = "角色资源授权明细")
    public static class RoleResourceItemDTO implements Serializable {

        @Serial
        private static final long serialVersionUID = 2315733189978535843L;

        @Schema(description = "功能编码")
        @NotBlank(message = "Function code must not be blank")
        private String funcCode;

        @Schema(description = "操作类型，BUTTON/API")
        @NotBlank(message = "Operation type must not be blank")
        private String opType;

        @Schema(description = "资源编码")
        @NotBlank(message = "Resource code must not be blank")
        private String resourceCode;

        @Schema(description = "资源名称")
        private String resourceName;
    }
}
