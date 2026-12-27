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
 * 功能新增和更新入参，用于维护可授权的功能定义。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/9 16:45
 */
@Data
@Schema(description = "功能维护参数")
public class FunctionDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = -3702934397198638628L;

    @Schema(description = "功能ID")
    @NotBlank(message = "Function id must not be blank", groups = {PeachGroup.UpdateGroup.class})
    @Size(max = 32, message = "Id must not exceed 32 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String funcId;

    @Schema(description = "功能编码")
    @Size(max = 32, message = "Function code must not exceed 32 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String funcCode;

    @Schema(description = "父功能编码")
    @Size(max = 32, message = "Parent function code must not exceed 32 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String parentFuncCode;

    @Schema(description = "功能名称")
    @NotBlank(message = "Function name must not be blank", groups = {PeachGroup.InsertGroup.class})
    @Size(max = 32, message = "Function name must not exceed 32 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String funcName;

    @Schema(description = "功能描述")
    @Size(max = 32, message = "Function description must not exceed 32 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String funcDesc;

    @Schema(description = "功能URL")
    @Size(max = 128, message = "Function URL must not exceed 128 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String funcUrl;

    @Schema(description = "功能序列")
    @Size(max = 100, message = "Function sequence must not exceed 100 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String funcSeq;

    @Schema(description = "功能类型")
    @Size(max = 20, message = "Function type must not exceed 20 characters", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private String funcType;

    @Schema(description = "是否菜单")
    @Min(value = 0, message = "validation.flag", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Max(value = 1, message = "validation.flag", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private Integer isMenu;

    @Schema(description = "是否授权访问")
    @Min(value = 0, message = "validation.flag", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Max(value = 1, message = "validation.flag", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private Integer isAuthorize;


    @Schema(description = "是否禁用")
    @Min(value = 0, message = "validation.flag", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Max(value = 1, message = "validation.flag", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private Integer isDisable;

    @Schema(description = "是否删除")
    @Min(value = 0, message = "validation.flag", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    @Max(value = 1, message = "validation.flag", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
    private Integer isDelete;
}
