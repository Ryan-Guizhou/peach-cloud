package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 角色工作区保存命令；作用域由服务端确定，revision 防止覆盖他人的授权变更。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 21:00
 */
@Data
@Schema(description = "角色工作区命令")
public class RoleWorkspaceDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 3074619285307461928L;

    @Schema(description = "角色ID")
    @NotBlank(message = "Role id must not be blank")
    @Size(max = 32, message = "Role id must not exceed 32 characters")
    private String roleId;

    @Schema(description = "授权修订号")
    @NotBlank(message = "Revision must not be blank")
    @Size(max = 64, message = "Revision must not exceed 64 characters")
    private String revision;

    @Schema(description = "功能编码")
    @Size(max = 10000, message = "Function codes must not exceed 10000 items")
    private List<@NotBlank(message = "Function code must not be blank") @Size(max = 128, message = "Function code must not exceed 128 characters") String> funcCodes;

    @Schema(description = "资源键")
    @Size(max = 30000, message = "Resource keys must not exceed 30000 items")
    private List<@NotBlank(message = "Resource key must not be blank") @Size(max = 500, message = "Resource key must not exceed 500 characters") String> resourceKeys;

    @Schema(description = "用户编码")
    @Size(max = 10000, message = "User codes must not exceed 10000 items")
    private List<@NotBlank(message = "User code must not be blank") @Size(max = 50, message = "User code must not exceed 50 characters") String> userCodes;

    @Schema(description = "默认跳转地址")
    @Size(max = 100, message = "Skip URL must not exceed 100 characters")
    private String skipUrl;
}
