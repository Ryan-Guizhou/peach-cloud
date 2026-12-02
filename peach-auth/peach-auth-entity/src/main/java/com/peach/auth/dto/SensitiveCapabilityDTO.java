package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.io.Serial;

/**
 * 敏感租户能力开通命令，初次任命独立于普通能力配置。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 21:00
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "受保护敏感能力开通命令")
public class SensitiveCapabilityDTO extends TenantCapabilityDTO {
    @Serial
    private static final long serialVersionUID = 718326490112630186L;

    @Schema(description = "租户确认依据编号，不填写个人敏感信息")
    @NotBlank
    @Pattern(regexp = "[A-Za-z0-9_.:-]{1,100}")
    private String reasonCode;

    @Schema(description = "明确失效时间，yyyy-MM-dd HH:mm:ss")
    @NotBlank
    @Pattern(regexp = "[0-9]{4}-[0-9]{2}-[0-9]{2} [0-9]{2}:[0-9]{2}:[0-9]{2}")
    private String endTime;
}
