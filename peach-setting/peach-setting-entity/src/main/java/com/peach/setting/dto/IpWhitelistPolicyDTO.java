package com.peach.setting.dto;

import com.peach.common.constant.ValidationMessageKey;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 白名单启用命令，规则为空时启用会拒绝受保护访问。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:54
 */
@Data
@Schema(description = "白名单启用命令")
public class IpWhitelistPolicyDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 693183671649802751L;

    @Schema(description = "是否启用白名单")
    @NotNull(message = ValidationMessageKey.FIELD_REQUIRED)
    private Boolean enabled;
}
