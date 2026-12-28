package com.peach.setting.dto;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.setting.group.ValueSetGroup;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 公共值集来源维护命令，新增要求编码与名称，更新只要求主键。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 21:50
 */
@Data
@Schema(description = "公共值集来源维护命令")
public class ValueSetDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = -2509469467596655810L;

    @Schema(description = "主键ID")
    @NotBlank(groups = {ValueSetGroup.UpdateGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String id;

    @Schema(description = "值集编码")
    @NotBlank(groups = {ValueSetGroup.InsertGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String valueSetCode;

    @Schema(description = "值集名称")
    @NotBlank(groups = {ValueSetGroup.InsertGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String valueSetName;

    @Schema(description = "模块编码")
    private String moduleCode;

    @Schema(description = "来源类型")
    private String sourceType;

    @Schema(description = "引用字典编码或受控动态来源")
    @Size(max = 64, groups = {ValueSetGroup.InsertGroup.class, ValueSetGroup.UpdateGroup.class},
            message = ValidationMessageKey.FIELD_LENGTH)
    private String sourceCode;

    @Schema(description = "描述")
    private String description;

    @Schema(description = "状态")
    private Integer status;
}
