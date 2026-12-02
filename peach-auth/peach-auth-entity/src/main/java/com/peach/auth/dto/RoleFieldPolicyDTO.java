package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;

/**
 * 字段许可与编辑、转授许可分别配置；秘密不属于可注册字段。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Data
@Schema(description = "角色字段许可")
public class RoleFieldPolicyDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 589271304967182351L;
    @NotBlank @Size(max = 64) @Schema(description = "注册业务对象")
    private String businessCode;
    @NotBlank @Size(max = 64) @Schema(description = "注册操作")
    private String operationCode;
    @NotBlank @Size(max = 64) @Schema(description = "注册字段")
    private String fieldCode;
    @NotBlank @Pattern(regexp = "DENY|MASK|FULL") @Schema(description = "读取许可")
    private String viewMode;
    @Schema(description = "允许编辑")
    private boolean editable;
    @Schema(description = "允许委派")
    private boolean canDelegate;
    @Size(max = 19) @Schema(description = "到期时间，敏感许可必须设置")
    private String endTime;
}
