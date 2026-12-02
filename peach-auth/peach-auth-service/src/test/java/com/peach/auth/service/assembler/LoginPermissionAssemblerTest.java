package com.peach.auth.service.assembler;

import com.peach.auth.dao.AuthFunctionDao;
import com.peach.auth.dao.AuthResourceDao;
import com.peach.auth.dao.MenuDao;
import com.peach.auth.dao.RouterDao;
import com.peach.auth.vo.AuthFunctionVO;
import com.peach.auth.vo.AuthResourceVO;
import com.peach.auth.vo.MenuVO;
import com.peach.auth.vo.RouterVO;
import com.peach.auth.vo.RoleVO;
import com.peach.auth.vo.UserOrgVO;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 守住稳定授权资源的快照装配，未绑定用户不计算稳定授权。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
class LoginPermissionAssemblerTest {

    private final AuthFunctionDao functionDao = mock(AuthFunctionDao.class);

    private final AuthResourceDao resourceDao = mock(AuthResourceDao.class);

    private final MenuDao menuDao = mock(MenuDao.class);

    private final RouterDao routerDao = mock(RouterDao.class);

    private final LoginPermissionAssembler assembler = new LoginPermissionAssembler(functionDao, resourceDao, menuDao, routerDao);

    /**
     * 验证权限快照只包含经已核验绑定查询返回的稳定资源。
     */
    @Test
    void shouldIncludeOnlyStableResourcesReturnedByValidatedBindingQuery() {
        UserOrgVO binding = new UserOrgVO();
        binding.setTenantId("tenant-a");
        binding.setOrgId("root-a");
        binding.setUserId("user-a");
        RoleVO role = new RoleVO();
        role.setRoleCode("TENANT_ADMIN");
        AuthResourceVO button = new AuthResourceVO();
        button.setOpType("BUTTON");
        button.setResourceCode("role:view");
        AuthResourceVO api = new AuthResourceVO();
        api.setOpType("API");
        api.setResourceCode("POST:/api/auth/role/pageList");
        when(resourceDao.selectStableByBinding(binding)).thenReturn(List.of(button, api, button));

        var result = assembler.assemble(binding, List.of(role));

        assertThat(result.getButtonResourceCodes()).containsExactly("role:view");
        assertThat(result.getApiResourceCodes()).containsExactly("POST:/api/auth/role/pageList");
        verify(menuDao, never()).selectByFuncCodes(any(), any());
    }

    /**
     * 验证绑定缺少账号业务ID时不执行稳定资源授权查询。
     */
    @Test
    void shouldNotQueryStablePermissionsForBindingWithoutUserId() {
        UserOrgVO binding = new UserOrgVO();
        binding.setTenantId("tenant-a");
        binding.setOrgId("root-a");
        RoleVO role = new RoleVO();
        role.setRoleCode("TENANT_ADMIN");

        var result = assembler.assemble(binding, List.of(role));

        assertThat(result.getApiResourceCodes()).isEmpty();
        assertThat(result.getButtonResourceCodes()).isEmpty();
        verify(resourceDao, never()).selectStableByBinding(any());
    }
    /**
     * 验证全局导航通过稳定业务ID解析，不依赖可能重复的历史编码。
     */
    @Test
    void shouldResolveGlobalNavigationByStableIdsInsteadOfLegacyCodes() {
        UserOrgVO binding = new UserOrgVO();
        binding.setTenantId("tenant-a");
        binding.setOrgId("root-a");
        binding.setUserId("user-a");
        RoleVO role = new RoleVO();
        role.setRoleCode("TENANT_ADMIN");
        AuthFunctionVO function = new AuthFunctionVO();
        function.setFuncId("global-role-function");
        function.setFuncCode("role");
        MenuVO menu = new MenuVO();
        menu.setMenuId("global-role-menu");
        menu.setFuncId("global-role-function");
        menu.setMenuUrl("/role");
        RouterVO router = new RouterVO();
        router.setRouterId("global-role-router");
        router.setFuncId("global-role-function");
        router.setRouterUrl("/role");
        when(functionDao.selectStableByBinding(binding)).thenReturn(List.of(function));
        when(menuDao.selectGlobalByFuncIds(Set.of("global-role-function"))).thenReturn(List.of(menu));
        when(routerDao.selectGlobalByFuncIds(Set.of("global-role-function"))).thenReturn(List.of(router));

        var result = assembler.assemble(binding, List.of(role));

        assertThat(result.getMenuList()).containsExactly(menu);
        assertThat(result.getRouterList()).containsExactly(router);
        verify(menuDao, never()).selectByFuncCodes(any(), any());
        verify(routerDao, never()).selectByFuncCodes(any(), any());
    }
}
