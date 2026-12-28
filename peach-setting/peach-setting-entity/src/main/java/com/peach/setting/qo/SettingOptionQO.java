package com.peach.setting.qo;

import com.peach.common.PeachEntity;
import com.peach.common.constant.ValidationMessageKey;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 公告分发候选的受控分页查询，机构仍由服务端验证授权范围。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/13 02:11
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "公告分发候选分页条件")
public class SettingOptionQO extends PeachEntity implements Serializable {

    @Serial
    private static final long serialVersionUID = 4867262132419701051L;

    @Schema(description = "候选类型")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Pattern(regexp = "ROLE|USER", message = ValidationMessageKey.FIELD_PATTERN)
    private String kind;

    @Schema(description = "待验证的目标机构ID")
    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 32, message = ValidationMessageKey.FIELD_LENGTH)
    private String orgId;

    @Schema(description = "角色或用户检索词")
    @Size(max = 100, message = ValidationMessageKey.KEYWORD_LENGTH)
    private String keyword;
}
