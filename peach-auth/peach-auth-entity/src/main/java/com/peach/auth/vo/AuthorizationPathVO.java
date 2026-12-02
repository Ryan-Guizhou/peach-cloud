package com.peach.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;

/**
 * 数据库编译的单个完整角色授权路径，不包含业务敏感数据。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Data
@Schema(description = "完整角色授权路径")
public class AuthorizationPathVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 781935702436198251L;
    @Schema(description = "分配ID")
    private String assignmentId;
    @Schema(description = "角色ID")
    private String roleId;
    @Schema(description = "租户ID")
    private String tenantId;
    @Schema(description = "用户ID")
    private String userId;
    @Schema(description = "分配范围")
    private String scopeType;
    @Schema(description = "范围锚点")
    private String scopeRef;
    @Schema(description = "机构路径")
    private String anchorPath;
    @Schema(description = "数据范围")
    private String dataScope;
    @Schema(description = "当前工作机构路径")
    private String workOrgPath;
    @Schema(description = "受控策略")
    private String policyCode;
    @Schema(description = "策略结构化配置")
    private String policyConfig;
    @Schema(description = "允许委派")
    private Integer canDelegate;

    @Schema(description = "完整授权路径最迟有效时间")
    private String expiresAt;
}
