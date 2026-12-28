package com.peach.auth.launch;

import com.peach.auth.dao.*;
import com.peach.auth.dto.RoleWorkspaceDTO;
import com.peach.auth.service.impl.RoleWorkspaceService;
import com.peach.auth.service.support.*;
import com.peach.auth.vo.*;
import com.peach.common.exception.BusinessException;
import com.peach.satoken.context.*;
import org.junit.jupiter.api.*;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 角色工作区的机构隔离、默认菜单和事务后缓存刷新回归。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 21:00
 */
class RoleWorkspaceSecurityTest {
    RoleDao roles; RoleWorkspaceDao dao; FunctionDao functions; ResourceDao resources;
    LoginPermissionCacheRefresher refresh; RoleWorkspaceService service; RoleVO role;

    /**
     * 准备角色工作台授权场景。
     */
    @BeforeEach void setup() {
        roles=mock(RoleDao.class);dao=mock(RoleWorkspaceDao.class);functions=mock(FunctionDao.class);resources=mock(ResourceDao.class);refresh=mock(LoginPermissionCacheRefresher.class);
        service=new RoleWorkspaceService(roles,dao,functions,resources,refresh,mock(AuthLogSupport.class));
        UserContext actor=new UserContext();actor.setOrgId("org");actor.setUserId("user");SecurityContextHolder.set(actor);
        role=new RoleVO();role.setRoleId("id");role.setRoleCode("ROLE");role.setOrgId("org");
    }

    /**
     * 释放当前线程上的登录身份及事务同步回调，避免污染后续用例。
     */
    @AfterEach
    void clear() {
        SecurityContextHolder.clear();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
    void allow() {
        when(roles.selectById("id")).thenReturn(role);when(dao.lockRole(eq("id"),any())).thenReturn(role);
        var f=new FunctionVO();f.setFuncCode("VALID");when(functions.selectByQO(any())).thenReturn(List.of(f));
    }

    @Test void authorisedViewerCannotReadAnotherOrganization() {
        allow();role.setOrgId("other");assertThrows(BusinessException.class,()->service.get("id"));
        verifyNoInteractions(functions,resources);
    }

    @Test void unknownNewFunctionCannotBeGrantedAndNoRowsAreDeleted() {
        allow();var current=service.get("id");RoleWorkspaceDTO command=new RoleWorkspaceDTO();command.setRoleId("id");command.setRevision(current.getRevision());command.setFuncCodes(List.of("UNKNOWN_FUNCTION"));command.setResourceKeys(List.of());
        assertThrows(BusinessException.class,()->service.saveGrants(command));verify(dao,never()).deleteFunctions(any());verify(dao,never()).deleteResources(any());
    }

    /**
     * 验证外部地址及未授权页面不能用作默认菜单。
     */
    @Test void defaultMenuRejectsExternalAndUnassignedPages() {
        allow();var menu=new MenuVO();menu.setMenuUrl("/allowed");when(dao.menus(any())).thenReturn(List.of(menu));
        var current=service.get("id");RoleWorkspaceDTO command=new RoleWorkspaceDTO();command.setRoleId("id");command.setRevision(current.getRevision());
        command.setSkipUrl("//external");assertThrows(BusinessException.class,()->service.saveDefault(command));
        command.setSkipUrl("/not-granted");assertThrows(BusinessException.class,()->service.saveDefault(command));
        verify(dao,never()).updateDefault(any(),anyString());
        command.setSkipUrl("/allowed");service.saveDefault(command);verify(dao).updateDefault(role,"/allowed");
    }

    /**
     * 验证权限缓存刷新延至事务提交后。
     */
    @Test void cacheRefreshWaitsForCommit() {
        allow();var current=service.get("id");RoleWorkspaceDTO command=new RoleWorkspaceDTO();command.setRoleId("id");command.setRevision(current.getRevision());command.setFuncCodes(List.of("VALID"));command.setResourceKeys(List.of());
        TransactionSynchronizationManager.initSynchronization();service.saveGrants(command);verifyNoInteractions(refresh);
        TransactionSynchronizationManager.getSynchronizations().forEach(callback->callback.afterCommit());
        verify(refresh).refreshUsersByRole("org","ROLE");
    }

    /**
     * 验证仅单角色可使用已授权的本地默认页。
     */
    @Test void loginDefaultIsOnlyUsedForASingleRoleAndAnAuthorisedLocalPage() {
        var snapshot=new LoginPermissionSnapshotVO();var one=new RoleVO();one.setSkipUrl("/allowed");var menu=new MenuVO();menu.setMenuUrl("/allowed");var route=new RouterVO();route.setRouterUrl("/allowed");
        snapshot.setRoleList(List.of(one));snapshot.setMenuList(List.of(menu));snapshot.setRouterList(List.of(route));assertEquals("/allowed",RoleDefaultRouteSupport.resolve(snapshot));
        snapshot.setRoleList(List.of(one,new RoleVO()));assertEquals("/workspace",RoleDefaultRouteSupport.resolve(snapshot));
        snapshot.setRoleList(List.of(one));snapshot.setRouterList(List.of());assertEquals("/workspace",RoleDefaultRouteSupport.resolve(snapshot));
        one.setSkipUrl("//external");assertEquals("/workspace",RoleDefaultRouteSupport.resolve(snapshot));
    }
}
