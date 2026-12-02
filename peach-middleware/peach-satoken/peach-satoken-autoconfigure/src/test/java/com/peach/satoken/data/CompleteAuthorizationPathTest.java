package com.peach.satoken.data;

import com.peach.common.exception.BusinessException;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 完整角色路径不能借其他角色的记录范围拼接字段许可。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/2 09:00
 */
class CompleteAuthorizationPathTest {

    /**
     * 验证其他机构的字段授权不会揭示当前可读记录的字段。
     */
    @Test
    void fieldGrantOnAnotherOrganizationDoesNotRevealReadableRecord() {
        AuthorizationPath readable = path("research", "ORG", List.of());
        AuthorizationPath revealOtherDepartment = path("sales", "ORG", List.of(new FieldGrant("WORK_EMAIL", "FULL", true, false)));
        DataAuthorization authorization = new DataAuthorization("MEMBER", "DETAIL", List.of(readable, revealOtherDepartment));
        RecordOwnership record = new RecordOwnership("tenant-a", "research", "/root/research/", "another-user");

        authorization.requireRecord(record);
        assertEquals("DENY", authorization.fieldMode(record, "WORK_EMAIL"));
        assertThrows(BusinessException.class, () -> authorization.requireEditable(record, "WORK_EMAIL"));
    }

    /**
     * 验证另一授权路径的显式拒绝不会覆盖独立完整的允许路径。
     */
    @Test
    void explicitOtherPathDenyDoesNotOverrideACompleteAllowedPath() {
        DataAuthorization authorization = new DataAuthorization("MEMBER", "DETAIL", List.of(
                path("research", "ORG", List.of(new FieldGrant("WORK_EMAIL", "MASK", false, false))),
                path("research", "ORG", List.of(new FieldGrant("WORK_EMAIL", "DENY", false, false)))));
        assertEquals("MASK", authorization.fieldMode(new RecordOwnership("tenant-a", "research", "/root/research/", "u"), "WORK_EMAIL"));
    }

    /**
     * 验证作用域按交集约束且缺少机构锚点不会扩展至整个租户。
     */
    @Test
    void scopeIsIntersectionAndMissingAnchorNeverMeansWholeTenant() {
        AuthorizationPath self = path("research", "SELF", List.of());
        assertTrue(self.allows(new RecordOwnership("tenant-a", "research", "/root/research/", "actor")));
        assertFalse(self.allows(new RecordOwnership("tenant-a", "sales", "/root/sales/", "actor")));
        assertFalse(self.allows(new RecordOwnership("tenant-b", "research", "/root/research/", "actor")));
        AuthorizationPath noAnchor = new AuthorizationPath("a", "r", "tenant-a", "actor", "TENANT", "tenant-a", null,
                "ORG_AND_CHILDREN", null, null, null, List.of(), List.of(), false);
        assertFalse(noAnchor.allows(new RecordOwnership("tenant-a", "research", "/root/research/", "actor")));
    }

    /**
     * 验证授权路径编译后远程授权过期即不可使用。
     */
    @Test
    void expiredRemotePathCannotBeUsedAfterCompilation() {
        AuthorizationPath expired = new AuthorizationPath("a", "r", "tenant-a", "actor", "TENANT", "tenant-a", null,
                "TENANT_ALL", null, null, null, List.of(), List.of(), false, "2000-01-01 00:00:00");
        assertFalse(expired.allows(new RecordOwnership("tenant-a", null, null, "actor")));
    }

    private AuthorizationPath path(String org, String dataScope, List<FieldGrant> fields) {
        return new AuthorizationPath("assignment-" + org, "role-" + org, "tenant-a", "actor", "ORG", org,
                "/root/" + org + "/", dataScope, org, "/root/" + org + "/", null, List.of(), fields, false);
    }
}
