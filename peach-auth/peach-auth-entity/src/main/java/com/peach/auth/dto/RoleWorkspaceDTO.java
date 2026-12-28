package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import com.peach.common.constant.ValidationMessageKey;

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
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 32, message = ValidationMessageKey.FIELD_LENGTH)
    private String roleId;

    @Schema(description = "授权修订号")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH)
    private String revision;

    @Schema(description = "功能编码")
    @Size(max = 10000, message = ValidationMessageKey.COLLECTION_SIZE)
    private List<@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) @Size(max = 128, message = ValidationMessageKey.FIELD_LENGTH) String> funcCodes;

    @Schema(description = "资源键")
    @Size(max = 30000, message = ValidationMessageKey.COLLECTION_SIZE)
    private List<@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) @Size(max = 500, message = ValidationMessageKey.FIELD_LENGTH) String> resourceKeys;

    @Schema(description = "用户编码")
    @Size(max = 10000, message = ValidationMessageKey.COLLECTION_SIZE)
    private List<@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) @Size(max = 50, message = ValidationMessageKey.FIELD_LENGTH) String> userCodes;

    @Schema(description = "默认跳转地址")
    @Size(max = 100, message = ValidationMessageKey.FIELD_LENGTH)
    private String skipUrl;
}
