package com.peach.setting.dto;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.setting.group.LanguageGroup;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;

/**
 * 公共语言维护命令，新增要求编码与名称，更新只要求主键。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 21:50
 */
@Data
@Schema(description = "公共语言维护命令")
public class LanguageDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 2069058615113074759L;

    @Schema(description = "语言ID")
    @NotBlank(groups = {LanguageGroup.UpdateGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String id;

    @Schema(description = "语言编码")
    @NotBlank(groups = {LanguageGroup.InsertGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String languageCode;

    @Schema(description = "语言名称")
    @NotBlank(groups = {LanguageGroup.InsertGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String languageName;

    @Schema(description = "本地化名称")
    private String nativeName;

    @Schema(description = "图标")
    private String icon;

    @Schema(description = "状态")
    @Min(value = 0, groups = {LanguageGroup.InsertGroup.class, LanguageGroup.UpdateGroup.class},
            message = ValidationMessageKey.FLAG)
    @Max(value = 1, groups = {LanguageGroup.InsertGroup.class, LanguageGroup.UpdateGroup.class},
            message = ValidationMessageKey.FLAG)
    private Integer status;

    @Schema(description = "默认标记")
    @Min(value = 0, groups = {LanguageGroup.InsertGroup.class, LanguageGroup.UpdateGroup.class},
            message = ValidationMessageKey.FLAG)
    @Max(value = 1, groups = {LanguageGroup.InsertGroup.class, LanguageGroup.UpdateGroup.class},
            message = ValidationMessageKey.FLAG)
    private Integer defaultFlag;

    @Schema(description = "排序")
    private Integer sortOrder;
}
