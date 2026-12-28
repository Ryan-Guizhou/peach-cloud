package com.peach.setting.dto;

import java.io.Serial;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.setting.group.DictItemGroup;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * 字典项维护命令，新增要求完整编码与取值，更新只要求主键。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 21:50
 */
@Data
@Schema(description = "字典项维护参数")
public class DictItemDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 2408169425048421706L;

    @Schema(description = "字典项ID")
    @NotBlank(groups = {DictItemGroup.UpdateGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String id;

    @Schema(description = "字典编码")
    @NotBlank(groups = {DictItemGroup.InsertGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String dictCode;

    @Schema(description = "字典项编码")
    @NotBlank(groups = {DictItemGroup.InsertGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String itemCode;

    @Schema(description = "字典项值")
    @NotBlank(groups = {DictItemGroup.InsertGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String itemValue;

    @Schema(description = "国际化消息键")
    private String messageKey;

    @Schema(description = "排序")
    private Integer sortOrder;

    @Schema(description = "状态")
    private Integer status;
}
