package com.peach.auth.dto;

import com.peach.common.PeachGroup;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;


/**
 * 资源新增和更新入参，用于维护可授权的接口或按钮资源。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/9 16:45
 */
@Data
@Schema(description = "资源维护参数")
public class ResourceDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 5940398568041986270L;

    @Schema(description = "资源ID")
    @NotBlank(message = "Resource id must not be blank", groups = {PeachGroup.UpdateGroup.class})
    @Size(max = 32, message = "Id must not exceed 32 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String resourceId;

    @Schema(description = "功能编码")
    @Size(max = 50, message = "Function code must not exceed 50 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String funcCode;

    @Schema(description = "资源类型")
    @NotBlank(message = "Resource type must not be blank", groups = {PeachGroup.InsertGroup.class})
    @Size(max = 20, message = "Resource type must not exceed 20 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String resourceType;

    @Schema(description = "资源编码")
    @NotBlank(message = "Resource code must not be blank", groups = {PeachGroup.InsertGroup.class})
    @Size(max = 64, message = "Resource code must not exceed 64 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String resourceCode;

    @Schema(description = "资源名称")
    @NotBlank(message = "Resource name must not be blank", groups = {PeachGroup.InsertGroup.class})
    @Size(max = 32, message = "Resource name must not exceed 32 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String resourceName;


    @Schema(description = "是否删除")
    @Min(value = 0, message = "validation.flag", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Max(value = 1, message = "validation.flag", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private Integer isDelete;
}
