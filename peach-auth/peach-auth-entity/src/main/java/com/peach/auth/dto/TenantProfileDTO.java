package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;

/**
 * 企业自身允许维护的资料，不能改变状态、编码、管理员或能力上限。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 21:00
 */
@Data
@Schema(description = "企业自身资料维护")
public class TenantProfileDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 718326490112630187L;

    @Schema(description = "记录版本")
    @NotNull
    private Long version;

    @Schema(description = "企业名称")
    @NotBlank
    @Size(max = 128)
    private String tenantName;

    @Schema(description = "企业说明")
    @Size(max = 500)
    private String description;
}
