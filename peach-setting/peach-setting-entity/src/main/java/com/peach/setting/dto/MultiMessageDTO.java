package com.peach.setting.dto;

import java.io.Serial;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.setting.group.MultiMessageGroup;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * 多语言文案维护命令，新增要求 Key、语言与内容，更新只要求主键。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 21:50
 */
@Data
@Schema(description = "多语言文案维护参数")
public class MultiMessageDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 4148762014332806498L;

    @Schema(description = "消息ID")
    @NotBlank(groups = {MultiMessageGroup.UpdateGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String id;

    @Schema(description = "消息Key")
    @NotBlank(groups = {MultiMessageGroup.InsertGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String messageKey;

    @Schema(description = "语言区域")
    @NotBlank(groups = {MultiMessageGroup.InsertGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String locale;

    @Schema(description = "消息内容")
    @NotBlank(groups = {MultiMessageGroup.InsertGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String messageContent;

    @Schema(description = "模块编码")
    private String moduleCode;

    @Schema(description = "消息类型")
    private String messageType;

    @Schema(description = "使用范围")
    private String usageScope;

    @Schema(description = "描述")
    private String description;

    @Schema(description = "状态")
    private Integer status;
}
