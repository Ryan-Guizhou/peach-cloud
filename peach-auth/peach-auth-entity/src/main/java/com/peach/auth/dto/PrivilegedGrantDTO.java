package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 按已确认角色成员显式任命敏感操作，不能从普通角色保存入口取得。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/2 09:00
 */
@Data
@Schema(description = "敏感操作任命")
public class PrivilegedGrantDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 804528663915890283L;

    @NotBlank @Size(max = 32) @Schema(description = "租户普通角色ID")
    private String roleId;
    @NotNull @Schema(description = "角色当前版本")
    private Long version;
    @NotNull @Size(min = 1, max = 100) @Schema(description = "已开通的敏感API或按钮定义ID")
    private List<@NotBlank @Size(max = 32) String> resourceIds;
    @NotBlank @Size(max = 19) @Schema(description = "任命到期时间")
    private String endTime;
    @NotBlank @Size(max = 100) @Schema(description = "租户确认依据代码，不含敏感值")
    private String authorizationReference;
}
