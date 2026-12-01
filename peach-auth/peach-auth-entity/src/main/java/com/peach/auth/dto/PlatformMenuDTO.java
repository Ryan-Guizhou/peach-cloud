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
 * 全局菜单维护；全局归属、审计与授权标记由服务端控制。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 18:51
 */
@Data
@Schema(description = "全局菜单维护")
public class PlatformMenuDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7194936508230974151L;

    @Size(max = 32)
    @Schema(description = "菜单ID")
    private String menuId;

    @Size(max = 128)
    @Schema(description = "稳定菜单编码")
    @NotBlank(message = "Value is required")
    @Pattern(regexp = "[A-Za-z][A-Za-z0-9_.:-]*", message = "Invalid code")
    private String menuCode;

    @Size(max = 40)
    @Schema(description = "菜单名称")
    @NotBlank(message = "Value is required")
    private String menuName;

    @Size(max = 32)
    @Schema(description = "全局功能ID")
    @NotBlank(message = "Value is required")
    private String funcId;

    @Size(max = 32)
    @Schema(description = "父菜单ID")
    private String parentMenuId;

    @Size(max = 100)
    @Schema(description = "菜单地址，目录不填写")
    private String menuUrl;

    @Max(1)
    @Min(0)
    @Schema(description = "叶子菜单")
    @NotNull(message = "Value is required")
    private Integer isLeaf;

    @Min(0)
    @Max(999)
    @Schema(description = "显示顺序")
    @NotNull(message = "Value is required")
    private Integer sortNo;

    @Max(1)
    @Min(0)
    @Schema(description = "是否显示")
    @NotNull(message = "Value is required")
    private Integer isShow;

    @Max(1)
    @Min(0)
    @Schema(description = "是否禁用")
    @NotNull(message = "Value is required")
    private Integer isDisable;

    @Size(max = 200)
    @Schema(description = "菜单图标")
    private String menuIcon;

    @PositiveOrZero
    @Schema(description = "定义版本")
    private Long version;
}
