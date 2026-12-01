package com.peach.auth.dto;

import com.peach.common.PeachGroup;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 路由新增和更新入参；所属租户和应用由服务端确定，路由编码只允许保持原值。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 21:00
 */
@Data
@Schema(description = "路由维护参数")
public class RouterDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 9182736450918273645L;

    @Schema(description = "路由ID")
    @NotBlank(message = "Router id must not be blank", groups = PeachGroup.UpdateGroup.class)
    @Size(max = 64, message = "Router id must not exceed 64 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String routerId;

    @Schema(description = "服务端生成的路由编码；修改时仅允许原值或省略")
    @Size(max = 100, message = "Router code must not exceed 100 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String routerCode;

    @Schema(description = "路由名称")
    @NotBlank(message = "Router name must not be blank", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Size(max = 100, message = "Router name must not exceed 100 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String routerName;

    @Schema(description = "路由地址")
    @NotBlank(message = "Router URL must not be blank", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Size(max = 100, message = "Router URL must not exceed 100 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Pattern(regexp = "/[A-Za-z0-9_/-]*", message = "Router URL must start with a slash", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String routerUrl;

    @Schema(description = "页面文件路径")
    @NotBlank(message = "File path must not be blank", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Size(max = 255, message = "File path must not exceed 255 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Pattern(regexp = "[A-Za-z0-9_-]+(?:/[A-Za-z0-9_-]+)*", message = "File path contains unsupported characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String filePath;

    @Schema(description = "是否需要授权，0 否，1 是")
    @Max(value = 1, message = "Auth flag must be 0 or 1", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Min(value = 0, message = "Auth flag must be 0 or 1", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private Integer isAuth;

    @Schema(description = "是否缓存，0 否，1 是")
    @Max(value = 1, message = "Cache flag must be 0 or 1", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Min(value = 0, message = "Cache flag must be 0 or 1", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private Integer isCache;

    @Schema(description = "模块编码")
    @NotBlank(message = "Module code must not be blank", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Size(max = 10, message = "Module code must not exceed 10 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String moduleCode;

    @Schema(description = "路由层级")
    @Min(value = 1, message = "Router level must be between 1 and 20", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Max(value = 20, message = "Router level must be between 1 and 20", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private Integer routerLevel;

    @Schema(description = "功能编码")
    @Size(max = 128, message = "Function code must not exceed 128 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String funcCode;
}
