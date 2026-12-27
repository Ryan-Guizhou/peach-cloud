package com.peach.setting.dto;

import com.peach.common.PeachGroup;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Set;

/**
 * 管理员新增或更新业务参数的命令，不接受审计字段。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:32
 */
@Data
@Schema(description = "业务参数维护命令")
public class QuickCodeDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 813134612649802781L;
    @Schema(description = "主键")
    @NotBlank(groups = PeachGroup.UpdateGroup.class, message = "Parameter id is required")
    @Size(max = 64, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class}, message = "id is too long")
    private String id;
    @Schema(description = "参数编码")
    @NotBlank(groups = PeachGroup.InsertGroup.class, message = "code is required")
    @Size(max = 64, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class}, message = "code is too long")
    @Pattern(regexp = "[A-Z][A-Z0-9_.]{0,63}", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class}, message = "Invalid parameter code")
    private String code;
    @Schema(description = "参数名称")
    @NotBlank(groups = PeachGroup.InsertGroup.class, message = "name is required")
    @Size(max = 128, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class}, message = "name is too long")
    private String name;
    @Schema(description = "模块分类")
    @Size(max = 64, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class}, message = "moduleCode is too long")
    private String moduleCode;
    @Schema(description = "值类型")
    @NotBlank(groups = PeachGroup.InsertGroup.class, message = "valueType is required")
    @Size(max = 64, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class}, message = "valueType is too long")
    @Pattern(regexp = "STRING|BOOLEAN|NUMBER", groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class}, message = "Invalid value type")
    private String valueType;
    @Schema(description = "参数值")
    @Size(max = 2000, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class}, message = "value is too long")
    private String value;
    @Schema(description = "默认值")
    @Size(max = 2000, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class}, message = "defaultValue is too long")
    private String defaultValue;
    @Schema(description = "最小值")
    @Digits(integer = 20, fraction = 10,
            groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class}, message = "Minimum exceeds supported precision")
    private BigDecimal minValue;
    @Schema(description = "最大值")
    @Digits(integer = 20, fraction = 10,
            groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class}, message = "Maximum exceeds supported precision")
    private BigDecimal maxValue;
    @Schema(description = "明确清空的可空字段；未列出的空值表示不修改")
    @Size(max = 4, groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class}, message = "Too many fields to clear")
    private Set<@NotNull(groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class}, message = "Field to clear is required")
            @Pattern(regexp = "value|defaultValue|minValue|maxValue",
            groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class}, message = "Unsupported field to clear") String> clearFields;
    @Schema(description = "公开读取")
    private Integer publicFlag;
    @Schema(description = "启用状态")
    private Integer status;
}
