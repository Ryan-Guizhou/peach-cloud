package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 全局资源定义。全局归属由服务端确定，不接受租户标识。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Data
@Schema(description = "全局资源定义")
public class PlatformResourceDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 6010475200162218312L;

    @Schema(description = "资源ID")
    @Size(max = 32)
    private String resourceId;

    @Schema(description = "所属功能ID")
    @NotBlank(message = "Value is required")
    @Size(max = 32)
    private String funcId;

    @Schema(description = "资源类型")
    @NotBlank
    @Pattern(regexp = "API|BUTTON|FIELD")
    private String resourceType;

    @Schema(description = "资源编码")
    @NotBlank(message = "Value is required")
    @Size(max = 255)
    private String resourceCode;

    @Schema(description = "资源名称")
    @NotBlank(message = "Value is required")
    @Size(max = 128)
    private String resourceName;

    @Schema(description = "资源范围")
    @NotBlank
    @Pattern(regexp = "PLATFORM|TENANT|SHARED")
    private String resourceScope;

    @Schema(description = "敏感资源")
    @NotNull(message = "Flag is required")
    @Min(0)
    @Max(1)
    private Integer isPrivileged;

    @Schema(description = "允许下发租户")
    @NotNull(message = "Flag is required")
    @Min(0)
    @Max(1)
    private Integer isGrantable;

    @Schema(description = "租户必需")
    @NotNull(message = "Flag is required")
    @Min(0)
    @Max(1)
    private Integer isRequired;

    @Schema(description = "是否禁用")
    @NotNull(message = "Flag is required")
    @Min(0)
    @Max(1)
    private Integer isDisable;

    @Schema(description = "定义版本")
    @PositiveOrZero
    private Long version;
}
