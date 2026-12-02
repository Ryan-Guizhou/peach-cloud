package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;

/**
 * 将角色分配给有效成员及明确范围，机构归属不自动产生此关系。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Data
@Schema(description = "角色作用域分配")
public class RoleAssignmentDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 314706829513760487L;
    @NotBlank @Size(max = 32) @Schema(description = "用户ID")
    private String userId;
    @NotBlank @Pattern(regexp = "TENANT|ORG|ORG_SUBTREE") @Schema(description = "分配范围")
    private String scopeType;
    @NotBlank @Size(max = 32) @Schema(description = "真实租户或机构ID")
    private String scopeRef;
    @Size(max = 19) @Schema(description = "生效时间")
    private String startTime;
    @Size(max = 19) @Schema(description = "失效时间")
    private String endTime;
}
