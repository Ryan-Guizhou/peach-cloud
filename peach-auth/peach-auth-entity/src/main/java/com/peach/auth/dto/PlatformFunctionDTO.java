package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 全局功能定义。全局归属由服务端确定，不接受租户标识。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Data
@Schema(description = "全局功能定义")
public class PlatformFunctionDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 6010475200162218311L;

    @Schema(description = "功能ID")
    @Size(max = 32)
    private String funcId;

    @Schema(description = "稳定功能编码")
    @NotBlank(message = "Value is required")
    @Size(max = 128)
    private String funcCode;

    @Schema(description = "功能名称")
    @NotBlank(message = "Value is required")
    @Size(max = 128)
    private String funcName;

    @Schema(description = "功能描述")
    @Size(max = 500)
    private String funcDesc;

    @Schema(description = "父功能ID")
    @Size(max = 32)
    private String parentFuncId;

    @Schema(description = "功能范围")
    @NotBlank
    @Pattern(regexp = "PLATFORM|TENANT|SHARED")
    private String funcScope;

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
