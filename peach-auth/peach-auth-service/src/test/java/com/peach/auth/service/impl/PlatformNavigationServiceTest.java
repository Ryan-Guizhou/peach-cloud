package com.peach.auth.service.impl;

import com.peach.auth.dao.MenuDao;
import com.peach.auth.dao.PlatformCatalogDao;
import com.peach.auth.dao.RouterDao;
import com.peach.auth.dto.PlatformMenuDTO;
import com.peach.auth.dto.PlatformRouterDTO;
import com.peach.auth.vo.FunctionVO;
import com.peach.auth.vo.MenuVO;
import com.peach.auth.vo.RouterVO;
import com.peach.common.exception.BusinessException;
import com.peach.satoken.context.UserContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 守住全局导航的治理身份、版本、功能和引用关系边界。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 18:51
 */
class PlatformNavigationServiceTest {

    private final PlatformMemberService platform = mock(PlatformMemberService.class);
    private final PlatformCatalogDao catalog = mock(PlatformCatalogDao.class);
    private final MenuDao menus = mock(MenuDao.class);
    private final RouterDao routes = mock(RouterDao.class);
    private final PlatformNavigationService service = new PlatformNavigationService(platform, catalog, menus, routes);

    /**
     * 建立可信平台超管上下文及用于写入导航目录的模拟依赖。
     */
    @BeforeEach
    void setUp() {
        UserContext actor = new UserContext();
        actor.setUserId("platform");
        when(platform.requireSuperAdminForWrite()).thenReturn(actor);
    }

    /**
     * 验证租户身份在任何平台导航查询前被拒绝。
     */
    @Test
    void shouldRejectTenantActorBeforeNavigationLookup() {
        when(platform.requirePermission("platformCatalog:view", null))
                .thenThrow(new BusinessException("Platform administrator context is required"));

        assertThatThrownBy(() -> service.selectMenu("menu")).isInstanceOf(BusinessException.class);

        verifyNoInteractions(menus, routes);
    }

    /**
     * 验证菜单版本已变更时拒绝删除。
     */
    @Test
    void shouldRejectStaleVersionBeforeMenuDeletion() {
        MenuVO row = new MenuVO();
        row.setVersion(3L);
        when(menus.lockGlobalById("menu")).thenReturn(row);

        assertThatThrownBy(() -> service.deleteMenu("menu", 2L)).isInstanceOf(BusinessException.class);

        verify(menus, never()).updateGlobal(any());
    }

    /**
     * 验证存在子菜单的父菜单不能直接删除。
     */
    @Test
    void shouldRejectDeletingParentWithChildren() {
        MenuVO row = new MenuVO();
        row.setVersion(3L);
        when(menus.lockGlobalById("menu")).thenReturn(row);
        when(menus.countGlobalChildren("menu")).thenReturn(1);

        assertThatThrownBy(() -> service.deleteMenu("menu", 3L)).isInstanceOf(BusinessException.class);

        verify(menus, never()).updateGlobal(any());
    }

    /**
     * 验证仍被菜单引用的路由不能删除。
     */
    @Test
    void shouldRejectRouteDeletionWhileMenuReferencesIt() {
        RouterVO row = new RouterVO();
        row.setVersion(1L);
        row.setFuncId("function");
        row.setRouterUrl("/user");
        when(routes.lockGlobalById("route")).thenReturn(row);
        when(menus.countGlobalRouteReferences("function", "/user")).thenReturn(1);

        assertThatThrownBy(() -> service.deleteRouter("route", 1L)).isInstanceOf(BusinessException.class);

        verify(routes, never()).updateGlobal(any());
    }

    /**
     * 验证保留的平台路由不能被普通目录定义占用。
     */
    @Test
    void shouldRejectReservedPlatformRoute() {
        FunctionVO function = new FunctionVO();
        function.setFuncScope("TENANT");
        function.setIsDisable(0);
        when(catalog.lockFunction("function")).thenReturn(function);
        PlatformRouterDTO input = new PlatformRouterDTO();
        input.setFuncId("function");
        input.setRouterUrl("/platform-members");
        input.setFilePath("system/platform-member");

        assertThatThrownBy(() -> service.addRouter(input)).isInstanceOf(BusinessException.class);

        verify(routes, never()).insertGlobal(any());
    }

    /**
     * 验证菜单不能绑定与其功能不一致的路由。
     */
    @Test
    void shouldRejectMenuBindingToAnotherFunction() {
        FunctionVO function = new FunctionVO();
        function.setFuncScope("TENANT");
        function.setIsDisable(0);
        function.setFuncCode("users");
        when(catalog.lockFunction("function")).thenReturn(function);
        RouterVO route = new RouterVO();
        route.setFuncId("another-function");
        route.setFuncCode("roles");
        route.setIsAuth(1);
        route.setIsDisable(0);
        when(routes.lockGlobalByUrl("/role")).thenReturn(route);
        PlatformMenuDTO input = new PlatformMenuDTO();
        input.setFuncId("function");
        input.setMenuUrl("/role");
        input.setIsLeaf(1);

        assertThatThrownBy(() -> service.addMenu(input)).isInstanceOf(BusinessException.class);

        verify(menus, never()).insertGlobal(any());
    }
}
