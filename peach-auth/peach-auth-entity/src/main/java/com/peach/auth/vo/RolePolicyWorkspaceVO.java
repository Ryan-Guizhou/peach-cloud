package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.peach.auth.dto.RoleDataPolicyDTO;
import com.peach.auth.dto.RoleFieldPolicyDTO;
import com.peach.auth.dto.RoleAssignmentDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 角色作用域、数据与字段工作区，注册目录与当前配置来自服务端。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Data
@Schema(description = "角色策略工作区")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RolePolicyWorkspaceVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 92473150832647915L;
    @Schema(description = "角色及当前版本")
    private RoleVO role;
    @Schema(description = "数据策略")
    private List<RoleDataPolicyDTO> dataPolicies;
    @Schema(description = "字段策略")
    private List<RoleFieldPolicyDTO> fieldPolicies;
    @Schema(description = "角色分配")
    private List<RoleAssignmentDTO> assignments;
    @Schema(description = "已注册业务操作及资源")
    private Map<String, Map<String, List<String>>> operations;
    @Schema(description = "已注册业务字段")
    private Map<String, Set<String>> fields;
}
