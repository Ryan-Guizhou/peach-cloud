package com.peach.auth.launch;

import com.peach.auth.dao.*;
import com.peach.auth.dto.RoleWorkspaceDTO;
import com.peach.auth.service.impl.RoleWorkspaceService;
import com.peach.auth.service.support.*;
import com.peach.auth.vo.*;
import com.peach.common.exception.BusinessException;
import com.peach.satoken.context.*;
import org.junit.jupiter.api.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

/**
 * 角色工作区的服务端权限、租户隔离、默认菜单和事务后缓存刷新回归。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 21:00
 */
class RoleWorkspaceSecurityTest {
    RoleDao roles; RoleWorkspaceDao dao; FunctionDao functions; ResourceDao resources;
    LoginPermissionCacheRefresher refresh; RoleWorkspaceService service; RoleVO role;
    AuthorizationChangeService changes;
    @BeforeEach void setup() {
        roles=mock(RoleDao.class);dao=mock(RoleWorkspaceDao.class);functions=mock(FunctionDao.class);resources=mock(ResourceDao.class);refresh=mock(LoginPermissionCacheRefresher.class);
        changes = mock(AuthorizationChangeService.class);
        service = new RoleWorkspaceService(roles, dao, functions, resources, refresh, mock(AuthLogSupport.class), changes);
        UserContext actor=new UserContext();actor.setAuthDomain("TENANT");actor.setTenantId("tenant");actor.setOrgId("org");actor.setUserId("user");SecurityContextHolder.set(actor);
        role=new RoleVO();role.setRoleId("id");role.setRoleCode("ROLE");role.setTenantId("tenant");role.setOrgId("org");role.setRoleType("CUSTOM");role.setRoleScope("ORG");
    }
    @AfterEach void clear() { SecurityContextHolder.clear(); }
    /**
     * 构造租户授权和角色已存在的测试前置条件，允许随后单独覆盖能力上限。
     */
    void allow() {
        when(dao.lockTenantAuthority("tenant")).thenReturn("tenant");when(dao.hasPermission(any(),anyString())).thenReturn(1);when(roles.selectById("id")).thenReturn(role);when(dao.lockRole(eq("id"),any())).thenReturn(role);
        var f = new FunctionVO();
        f.setFuncId("valid-function-id");
        f.setFuncCode("VALID");
        when(dao.availableFunctions("tenant")).thenReturn(List.of(f));
    }
    @Test void missingPermissionStopsBeforeReadingRoleData() {
        assertThrows(BusinessException.class,()->service.get("id"));verifyNoInteractions(roles,functions,resources);
    }
    @Test void authorisedViewerCannotReadAnotherTenantOrOrganization() {
        allow();role.setTenantId("other");assertThrows(BusinessException.class,()->service.get("id"));
        role.setTenantId("tenant");role.setOrgId("other");assertThrows(BusinessException.class,()->service.get("id"));
        verifyNoInteractions(functions,resources);
    }
    @Test void unknownNewFunctionCannotBeGrantedAndNoRowsAreDeleted() {
        allow();var current=service.get("id");RoleWorkspaceDTO command=new RoleWorkspaceDTO();command.setRoleId("id");command.setRevision(current.getRevision());command.setFuncCodes(List.of("OTHER_TENANT_FUNCTION"));command.setResourceKeys(List.of());
        assertThrows(BusinessException.class,()->service.saveGrants(command));verify(dao,never()).deleteFunction(any(),anyString());verify(dao,never()).deleteResource(any(),any());
    }
    /**
     * 验证拟授功能超出已开通能力时，在任何授权写入前拒绝。
     */
    @Test
    void shouldRejectFunctionOutsideTenantEntitlementBeforeWriting() {
        allow();
        when(dao.availableFunctions("tenant")).thenReturn(List.of());
        when(dao.delegableFunctionCodes(any())).thenReturn(List.of("VALID"));
        var current = service.get("id");
        var command = new RoleWorkspaceDTO();
        command.setRoleId("id");
        command.setRevision(current.getRevision());
        command.setFuncCodes(List.of("VALID"));
        command.setResourceKeys(List.of());
        assertThrows(BusinessException.class, () -> service.saveGrants(command));
        verify(dao, never()).deleteFunction(any(), anyString());
        verify(dao, never()).deleteResource(any(), any());
    }

    @Test void defaultMenuRejectsExternalAndUnassignedPages() {
        allow();var menu=new MenuVO();menu.setMenuUrl("/allowed");when(dao.menus(any())).thenReturn(List.of(menu));
        var current=service.get("id");RoleWorkspaceDTO command=new RoleWorkspaceDTO();command.setRoleId("id");command.setRevision(current.getRevision());
        command.setSkipUrl("//external");assertThrows(BusinessException.class,()->service.saveDefault(command));
        command.setSkipUrl("/not-granted");assertThrows(BusinessException.class,()->service.saveDefault(command));
        verify(dao,never()).updateDefault(any(),anyString());
        command.setSkipUrl("/allowed");service.saveDefault(command);verify(dao).updateDefault(role,"/allowed");
    }
    /**
     * 验证新增角色授权在持久授权屏障建立后才写入，不再依赖旧的逐用户缓存刷新。
     */
    @Test
    void shouldEstablishBarrierBeforeWritingRoleGrant() {
        allow();
        when(dao.delegableFunctionCodes(any())).thenReturn(List.of("VALID"));
        RoleWorkspaceDTO command = new RoleWorkspaceDTO();
        command.setRoleId("id");
        command.setRevision(service.get("id").getRevision());
        command.setFuncCodes(List.of("VALID"));
        command.setResourceKeys(List.of());

        service.saveGrants(command);

        var order = inOrder(changes, dao);
        order.verify(changes).beginTenantChange("tenant");
        order.verify(dao).lockTenantAuthority("tenant");
        order.verify(dao).insertFunction(any());
        verifyNoInteractions(refresh);
    }
    /**
     * 验证仅持有按钮权限及租户能力并不具备转授权。
     */
    @Test
    void buttonPermissionAndEntitlementDoNotAllowDelegation() {
        allow();
        var current = service.get("id");
        RoleWorkspaceDTO command = new RoleWorkspaceDTO();
        command.setRoleId("id");
        command.setRevision(current.getRevision());
        command.setFuncCodes(List.of("VALID"));
        command.setResourceKeys(List.of());
        assertThrows(BusinessException.class, () -> service.saveGrants(command));
        verify(dao, never()).insertFunction(any());
    }

    /**
     * 验证即使可转授功能存在，也不能增加当前操作者自己的角色权限。
     */
    @Test
    void cannotIncreaseOwnRoleEvenWithDelegableFunction() {
        allow();
        when(dao.delegableFunctionCodes(any())).thenReturn(List.of("VALID"));
        when(dao.actorAssigned(eq(role), eq("user"))).thenReturn(1);
        RoleWorkspaceDTO command = new RoleWorkspaceDTO();
        command.setRoleId("id");
        command.setRevision(service.get("id").getRevision());
        command.setFuncCodes(List.of("VALID"));
        command.setResourceKeys(List.of());
        assertThrows(BusinessException.class, () -> service.saveGrants(command));
        verify(dao, never()).insertFunction(any());
    }

    /**
     * 验证未发生变化的已有功能授权保留原记录，不删除后重建。
     */
    @Test
    void retainedGrantIsNotDeletedOrReinserted() {
        allow();
        when(dao.functions(role)).thenReturn(List.of("VALID"));
        RoleWorkspaceDTO command = new RoleWorkspaceDTO();
        command.setRoleId("id");
        command.setRevision(service.get("id").getRevision());
        command.setFuncCodes(List.of("VALID"));
        command.setResourceKeys(List.of());
        service.saveGrants(command);
        verify(dao, never()).deleteFunction(any(), anyString());
        verify(dao, never()).insertFunction(any());
    }

    @Test void loginDefaultIsOnlyUsedForASingleRoleAndAnAuthorisedLocalPage() {
        var snapshot=new LoginPermissionSnapshotVO();var one=new RoleVO();one.setSkipUrl("/allowed");var menu=new MenuVO();menu.setMenuUrl("/allowed");var route=new RouterVO();route.setRouterUrl("/allowed");
        snapshot.setRoleList(List.of(one));snapshot.setMenuList(List.of(menu));snapshot.setRouterList(List.of(route));assertEquals("/allowed",RoleDefaultRouteSupport.resolve(snapshot));
        snapshot.setRoleList(List.of(one,new RoleVO()));assertEquals("/workspace",RoleDefaultRouteSupport.resolve(snapshot));
        snapshot.setRoleList(List.of(one));snapshot.setRouterList(List.of());assertEquals("/workspace",RoleDefaultRouteSupport.resolve(snapshot));
        one.setSkipUrl("//external");assertEquals("/workspace",RoleDefaultRouteSupport.resolve(snapshot));
    }
}
