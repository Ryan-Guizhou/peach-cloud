package com.peach.auth.qo;

import com.peach.common.PeachEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;

/**
 * 租户能力目录分页条件。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "租户能力目录查询")
public class TenantCapabilityQO extends PeachEntity implements Serializable {

    @Serial
    private static final long serialVersionUID = 6832491754105627802L;

    @NotBlank(message = "Tenant ID is required")
    @Size(max = 32, message = "Tenant ID is too long")
    @Schema(description = "真实租户业务ID")
    private String tenantId;

    @NotBlank(message = "Capability kind is required")
    @Pattern(regexp = "FUNCTION|RESOURCE", message = "Invalid capability kind")
    @Schema(description = "能力类别")
    private String kind;

    @Size(max = 128, message = "Keyword is too long")
    @Schema(description = "编码或名称关键词")
    private String keyword;
}
