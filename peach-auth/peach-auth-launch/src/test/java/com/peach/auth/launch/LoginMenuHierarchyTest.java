package com.peach.auth.launch;

import com.peach.auth.dao.*;
import com.peach.auth.service.assembler.LoginPermissionAssembler;
import com.peach.auth.vo.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

/**
 * 验证登录导航仅由已授权稳定功能标识编译，保留已授权目录与叶子，不回退旧编码关系。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 20:00
 */
class LoginMenuHierarchyTest {
    /**
     * 已验证绑定只查询稳定功能授权，不能通过旧编码或全量目录补入未授权导航。
     */
    @Test
    void shouldCompileOnlyStableAuthorizedNavigation() {
        var functions = mock(AuthFunctionDao.class);
        var resources = mock(AuthResourceDao.class);
        var menus = mock(MenuDao.class);
        var routers = mock(RouterDao.class);
        var assembler = new LoginPermissionAssembler(functions, resources, menus, routers);
        var role = new RoleVO();
        role.setRoleCode("auditor");
        var context = new UserOrgVO();
        context.setUserId("user");
        context.setTenantId("tenant");
        context.setOrgId("org");
        var leafGrant = new AuthFunctionVO();
        leafGrant.setFuncId("login-log-function");
        var parentGrant = new AuthFunctionVO();
        parentGrant.setFuncId("audit-function");
        when(functions.selectStableByBinding(context)).thenReturn(List.of(leafGrant, parentGrant));
        var leaf = new MenuVO();
        leaf.setMenuId("leaf");
        leaf.setParentMenuId("audit");
        leaf.setIsLeaf(1);
        var parent = new MenuVO();
        parent.setMenuId("audit");
        parent.setIsLeaf(0);
        Set<String> authorized = Set.of("login-log-function", "audit-function");
        when(menus.selectGlobalByFuncIds(authorized)).thenReturn(List.of(leaf, parent));

        var snapshot = assembler.assemble(context, List.of(role));

        assertEquals(List.of("leaf", "audit"), snapshot.getMenuList().stream().map(MenuVO::getMenuId).toList());
        verify(menus).selectGlobalByFuncIds(authorized);
        verify(menus, never()).selectByFuncCodes(any(), any());
        verify(menus, never()).selectCatalogs(any());
        verify(functions, never()).selectByPartyCodes(any(), any(), any());
    }
}
