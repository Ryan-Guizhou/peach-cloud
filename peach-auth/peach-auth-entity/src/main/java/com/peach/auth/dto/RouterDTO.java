package com.peach.auth.dto;

import com.peach.common.constant.ValidationMessageKey;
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
 * 路由新增和更新入参；所属应用由服务端确定，路由编码只允许保持原值。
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
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED, groups = PeachGroup.UpdateGroup.class)
    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String routerId;

    @Schema(description = "服务端生成的路由编码；修改时仅允许原值或省略")
    @Size(max = 100, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String routerCode;

    @Schema(description = "路由名称")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Size(max = 100, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String routerName;

    @Schema(description = "路由地址")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Size(max = 100, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Pattern(regexp = "/[A-Za-z0-9_/-]*", message = ValidationMessageKey.FIELD_PATTERN, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String routerUrl;

    @Schema(description = "页面文件路径")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Size(max = 255, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Pattern(regexp = "[A-Za-z0-9_-]+(?:/[A-Za-z0-9_-]+)*", message = ValidationMessageKey.FIELD_PATTERN, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String filePath;

    @Schema(description = "是否需要授权，0 否，1 是")
    @Max(value = 1, message = ValidationMessageKey.FLAG, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Min(value = 0, message = ValidationMessageKey.FLAG, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private Integer isAuth;

    @Schema(description = "是否缓存，0 否，1 是")
    @Max(value = 1, message = ValidationMessageKey.FLAG, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Min(value = 0, message = ValidationMessageKey.FLAG, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private Integer isCache;

    @Schema(description = "模块编码")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Size(max = 10, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String moduleCode;

    @Schema(description = "路由层级")
    @Min(value = 1, message = ValidationMessageKey.FIELD_RANGE, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Max(value = 20, message = ValidationMessageKey.FIELD_RANGE, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private Integer routerLevel;

    @Schema(description = "功能编码")
    @Size(max = 128, message = ValidationMessageKey.FIELD_LENGTH, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String funcCode;
}
