package com.peach.setting.dto;

import java.io.Serial;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.setting.group.ValueSetItemGroup;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * 值集项维护命令，新增要求编码与取值，更新只要求主键。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 21:50
 */
@Data
@Schema(description = "值集项维护参数")
public class ValueSetItemDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 4465070466254386799L;

    @Schema(description = "主键ID")
    @NotBlank(groups = {ValueSetItemGroup.UpdateGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String id;

    @Schema(description = "值集编码")
    @NotBlank(groups = {ValueSetItemGroup.InsertGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String valueSetCode;

    @Schema(description = "项编码")
    @NotBlank(groups = {ValueSetItemGroup.InsertGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String itemCode;

    @Schema(description = "项值")
    @NotBlank(groups = {ValueSetItemGroup.InsertGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String itemValue;

    @Schema(description = "国际化消息Key")
    private String messageKey;

    @Schema(description = "来源类型")
    private String sourceType;

    @Schema(description = "排序号")
    private Integer sortOrder;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "可见标志")
    private Integer visibleFlag;

    @Schema(description = "扩展JSON")
    private String extraJson;
}
