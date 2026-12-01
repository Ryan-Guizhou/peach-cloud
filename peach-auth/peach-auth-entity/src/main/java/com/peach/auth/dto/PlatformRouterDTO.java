package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 全局路由维护；全局归属、审计与授权标记由服务端控制。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 18:51
 */
@Data
@Schema(description = "全局路由维护")
public class PlatformRouterDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = -5483176409275861307L;

    @Size(max = 64)
    @Schema(description = "路由ID")
    private String routerId;

    @Size(max = 100)
    @Schema(description = "稳定路由编码")
    @NotBlank(message = "Value is required")
    @Pattern(regexp = "[A-Za-z][A-Za-z0-9_.:-]*", message = "Invalid code")
    private String routerCode;

    @Size(max = 100)
    @Schema(description = "路由名称")
    @NotBlank(message = "Value is required")
    private String routerName;

    @Size(max = 32)
    @Schema(description = "全局功能ID")
    @NotBlank(message = "Value is required")
    private String funcId;

    @Size(max = 100)
    @Schema(description = "页面地址")
    @NotBlank(message = "Value is required")
    @Pattern(regexp = "/[A-Za-z0-9_-]+(/[A-Za-z0-9_-]+)*", message = "Invalid navigation path")
    private String routerUrl;

    @Size(max = 255)
    @Schema(description = "前端组件目录")
    @NotBlank(message = "Value is required")
    @Pattern(regexp = "[A-Za-z0-9_-]+(/[A-Za-z0-9_-]+)+", message = "Invalid component path")
    private String filePath;

    @Size(max = 10)
    @Schema(description = "模块编码")
    @NotBlank(message = "Value is required")
    private String moduleCode;

    @Min(1)
    @Max(20)
    @Schema(description = "路由层级")
    @NotNull(message = "Value is required")
    private Integer routerLevel;

    @Max(1)
    @Min(0)
    @Schema(description = "是否缓存")
    @NotNull(message = "Value is required")
    private Integer isCache;

    @Max(1)
    @Min(0)
    @Schema(description = "是否禁用")
    @NotNull(message = "Value is required")
    private Integer isDisable;

    @PositiveOrZero
    @Schema(description = "定义版本")
    private Long version;
}
