package com.peach.setting.qo;

import com.peach.common.PeachEntity;
import com.peach.common.constant.ValidationMessageKey;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 业务字段候选解析条件，动态来源按当前身份过滤。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:48
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "候选值集解析条件")
public class ValueSetResolveQO extends PeachEntity implements Serializable {

    @Serial
    private static final long serialVersionUID = 593183671649802751L;

    @Schema(description = "值集编码")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH)
    private String valueSetCode;

    @Schema(description = "候选检索词")
    @Size(max = 100, message = ValidationMessageKey.KEYWORD_LENGTH)
    private String keyword;

    @Schema(description = "机构条件，只允许当前机构")
    private String orgId;
}
