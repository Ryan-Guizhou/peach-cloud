package com.peach.setting.dto;

import com.peach.common.constant.ValidationMessageKey;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.io.Serial;
import java.io.Serializable;

/**
 * 平台管理员一次提交完整的品牌与版权配置。
 * 所有字段可留空以清除对应展示项；地址字段只接受 http/https 绝对地址或站内绝对路径，
 * 不接受 javascript、data 等可执行伪协议。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 21:12
 */
@Schema(description = "全平台品牌与版权设置")
public record BrandPolicyDTO(
        @Schema(description = "浅色主题品牌标识地址")
        @Size(max = 512, message = ValidationMessageKey.FIELD_LENGTH)
        @Pattern(regexp = "^$|^https?://.*$|^/.*$", message = ValidationMessageKey.FIELD_PATTERN)
        String logoUrl,

        @Schema(description = "深色主题品牌标识地址，留空回退到浅色标识")
        @Size(max = 512, message = ValidationMessageKey.FIELD_LENGTH)
        @Pattern(regexp = "^$|^https?://.*$|^/.*$", message = ValidationMessageKey.FIELD_PATTERN)
        String logoDarkUrl,

        @Schema(description = "浏览器页签图标地址")
        @Size(max = 512, message = ValidationMessageKey.FIELD_LENGTH)
        @Pattern(regexp = "^$|^https?://.*$|^/.*$", message = ValidationMessageKey.FIELD_PATTERN)
        String faviconUrl,

        @Schema(description = "页脚版权文本")
        @Size(max = 256, message = ValidationMessageKey.FIELD_LENGTH)
        String copyrightText,

        @Schema(description = "备案号等合规标识")
        @Size(max = 128, message = ValidationMessageKey.FIELD_LENGTH)
        String icpLicense) implements Serializable {

    @Serial
    private static final long serialVersionUID = 4481209376615084127L;
}
