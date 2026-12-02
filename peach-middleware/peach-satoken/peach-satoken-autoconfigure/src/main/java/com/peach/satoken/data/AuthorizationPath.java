package com.peach.satoken.data;

import java.io.Serializable;
import java.util.List;
import java.util.Objects;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/**
 * 不可跨路径拼接的角色分配、操作、记录和字段许可。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
public record AuthorizationPath(String assignmentId, String roleId, String tenantId, String userId,
                                String scopeType, String scopeRef, String anchorPath,
                                String dataScope, String workOrgId, String workOrgPath,
                                String policyCode, List<String> policyReferences,
                                List<FieldGrant> fields, boolean delegable, String expiresAt) implements Serializable {

    /** 兼容无期限路径的本地注册与测试构造。 */
    public AuthorizationPath(String assignmentId, String roleId, String tenantId, String userId,
                             String scopeType, String scopeRef, String anchorPath, String dataScope,
                             String workOrgId, String workOrgPath, String policyCode, List<String> policyReferences,
                             List<FieldGrant> fields, boolean delegable) {
        this(assignmentId, roleId, tenantId, userId, scopeType, scopeRef, anchorPath, dataScope,
                workOrgId, workOrgPath, policyCode, policyReferences, fields, delegable, null);
    }

    /**
     * 对同一条完整路径分别求分配范围和业务数据范围的交集。
     * @param record 数据库中真实记录归属
     * @return 是否允许访问该记录
     */
    public boolean allows(RecordOwnership record) {
        if (expiresAt != null) {
            try {
                if (!LocalDateTime.now().isBefore(LocalDateTime.parse(expiresAt,
                        DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss").withResolverStyle(ResolverStyle.STRICT)))) {
                    return false;
                }
            } catch (DateTimeParseException exception) {
                return false;
            }
        }
        if (record == null || tenantId == null || !Objects.equals(tenantId, record.tenantId())) {
            return false;
        }
        boolean assigned = switch (Objects.toString(scopeType, "")) {
            case "TENANT" -> Objects.equals(scopeRef, tenantId);
            case "ORG" -> Objects.equals(scopeRef, record.orgId());
            case "ORG_SUBTREE" -> descendant(anchorPath, record.orgPath());
            default -> false;
        };
        if (!assigned) {
            return false;
        }
        return switch (Objects.toString(dataScope, "")) {
            case "TENANT_ALL" -> true;
            case "ORG" -> Objects.equals("TENANT".equals(scopeType) ? workOrgId : scopeRef, record.orgId())
                    && record.orgId() != null;
            case "ORG_AND_CHILDREN" -> descendant("TENANT".equals(scopeType) ? workOrgPath : anchorPath, record.orgPath());
            case "SELF" -> userId != null && Objects.equals(userId, record.ownerId());
            case "CUSTOM" -> "ORG_SET".equals(policyCode) && record.orgId() != null
                    && policyReferences != null && policyReferences.contains(record.orgId());
            default -> false;
        };
    }

    private static boolean descendant(String anchor, String path) {
        return anchor != null && anchor.startsWith("/") && anchor.endsWith("/")
                && path != null && path.startsWith(anchor);
    }
}
