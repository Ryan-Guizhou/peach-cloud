package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 已注册业务对象的数据范围配置，不接受任意SQL。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Data
@Schema(description = "角色数据范围")
public class RoleDataPolicyDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 340817593628472015L;
    @NotBlank @Size(max = 64) @Schema(description = "注册业务对象")
    private String businessCode;
    @NotBlank @Size(max = 64) @Schema(description = "注册操作")
    private String operationCode;
    @NotBlank @Pattern(regexp = "TENANT_ALL|ORG|ORG_AND_CHILDREN|SELF|CUSTOM") @Schema(description = "记录范围")
    private String dataScope;
    @Size(max = 64) @Schema(description = "CUSTOM策略编码")
    private String policyCode;
    @Size(max = 100) @Schema(description = "受控机构集合")
    private List<@Size(max = 32) String> organizationIds;
}
