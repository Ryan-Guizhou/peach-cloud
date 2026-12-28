package com.peach.auth.dto;

import java.io.Serial;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;
import com.peach.common.constant.ValidationMessageKey;

/**
 * 切换当前机构上下文参数。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 20:30
 */
@Data
@Schema(description = "切换当前机构上下文参数")
public class SwitchContextDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = -4932451809499849490L;

    @Schema(description = "机构ID")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    private String orgId;
}
