package com.peach.setting.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 受控值集候选项。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:36
 */
@Data
@Schema(description = "受控候选项")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SettingOptionVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 293183671649802751L;

    @Schema(description = "候选编码")
    private String value;

    @Schema(description = "显示名称")
    private String label;

    @Schema(description = "机构ID")
    private String orgId;

    @Schema(description = "选项国际化Key")
    private String messageKey;
}
