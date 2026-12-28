package com.peach.setting.dto;

import java.io.Serial;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.setting.group.DictTypeGroup;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * 字典类型维护命令，新增要求完整编码与名称，更新只要求主键。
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
    @NotBlank(groups = {DictTypeGroup.UpdateGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String id;

    @Schema(description = "字典编码")
    @NotBlank(groups = {DictTypeGroup.InsertGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String dictCode;

    @Schema(description = "字典类型名称")
    @NotBlank(groups = {DictTypeGroup.InsertGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String dictName;

    @Schema(description = "模块编码")
    private String moduleCode;

    @Schema(description = "排序")
    private Integer sortOrder;

    @Schema(description = "状态")
    private Integer status;
}
