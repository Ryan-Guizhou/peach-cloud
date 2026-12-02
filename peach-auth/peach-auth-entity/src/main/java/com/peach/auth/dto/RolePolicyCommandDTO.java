package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 原子替换角色策略或分配，使用持久版本防止并发覆盖。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Data
@Schema(description = "角色策略变更")
public class RolePolicyCommandDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 70945268130495827L;
    @NotBlank @Size(max = 32) @Schema(description = "角色ID")
    private String roleId;
    @NotNull @Schema(description = "角色当前版本")
    private Long version;
    @Valid @Size(max = 200) @Schema(description = "完整数据策略，空列表明确清空")
    private List<RoleDataPolicyDTO> dataPolicies;
    @Valid @Size(max = 200) @Schema(description = "完整字段策略，空列表明确清空")
    private List<RoleFieldPolicyDTO> fieldPolicies;
    @Valid @Size(max = 1000) @Schema(description = "完整角色分配，空列表明确清空")
    private List<RoleAssignmentDTO> assignments;
    @Size(max = 200) @Schema(description = "敏感任命的租户确认依据，不包含敏感值")
    private String authorizationReference;
}
