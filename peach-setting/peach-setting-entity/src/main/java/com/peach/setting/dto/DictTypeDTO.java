package com.peach.setting.dto;

import java.io.Serial;

import com.peach.setting.common.enums.DictTypeGroup;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * 字典类型DTO。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 21:57
 */
@Data
@Schema(description = "字典类型维护参数")
public class DictTypeDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 8859176844338177704L;

    @Schema(description = "字典类型ID")
    @NotBlank(groups = {DictTypeGroup.UpdatetGroup.class}, message = "字典类型ID不能为空")
    private String id;

    @Schema(description = "字典编码")
    @NotBlank(groups = {DictTypeGroup.InsertGroup.class}, message = "参数不能为空")
    private String dictCode;

    @Schema(description = "字典类型名称")
    @NotBlank(groups = {DictTypeGroup.InsertGroup.class}, message = "字典类型名称不能为空")
    private String dictName;

    @Schema(description = "模块编码")
    private String moduleCode;

    @Schema(description = "排序")
    private Integer sortOrder;

    @Schema(description = "状态")
    private Integer status;
}
