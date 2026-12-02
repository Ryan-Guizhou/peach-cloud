package com.peach.auth.service.impl;

import com.peach.auth.dao.RoleDao;
import com.peach.auth.dao.TenantEntitlementDao;
import com.peach.auth.entity.AuthFunctionDO;
import com.peach.auth.entity.AuthResourceDO;
import com.peach.auth.vo.FunctionVO;
import com.peach.auth.vo.ResourceVO;
import com.peach.auth.vo.RoleVO;
import com.peach.auth.vo.TenantVO;
import com.peach.common.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 守住新租户初始管理员的显式稳定角色授权，不以能力开通替代角色分配。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
class TenantEntitlementInitializationServiceTest {

    /** 初始化能力授权时使用的固定测试时间。 */
    private static final String NOW = "2026-12-01 12:00:00";

    private final TenantEntitlementDao dao = mock(TenantEntitlementDao.class);

    private final RoleDao roleDao = mock(RoleDao.class);

    private final TenantEntitlementInitializationService service = new TenantEntitlementInitializationService(dao, roleDao);

    private TenantVO tenant;

    private RoleVO role;

    private FunctionVO function;

    private ResourceVO resource;

    /**
     * 准备租户初始化的模拟依赖和默认测试数据。
     */
    @BeforeEach
    void setUp() {
        tenant = new TenantVO();
        tenant.setTenantId("tenant-a");
        tenant.setRootOrgId("root-a");
        tenant.setCreatorId("platform-admin");
        tenant.setStatus("PENDING");

        role = new RoleVO();
        role.setRoleId("admin-role-a");
        role.setRoleCode("TENANT_ADMIN");
        role.setRoleKey("TENANT_ADMIN");
        role.setRoleScope("TENANT");
        role.setRoleType("SYSTEM");
        role.setStatus("ENABLE");
        role.setIsDelete(0);
        role.setTenantId("tenant-a");
        role.setOrgId("root-a");
        when(roleDao.selectReservedRole("tenant-a", "root-a", "TENANT_ADMIN")).thenReturn(role);

        function = new FunctionVO();
        function.setFuncId("global-function-a");
        function.setFuncCode("system-role");
        function.setFuncScope("TENANT");
        function.setIsRequired(1);
        function.setIsGrantable(1);
        function.setIsDisable(0);
        resource = new ResourceVO();
        resource.setResourceId("global-resource-a");
        resource.setFuncId("global-function-a");
        resource.setFuncCode("system-role");
        resource.setResourceType("BUTTON");
        resource.setResourceCode("role:view");
        resource.setResourceName("角色查看");
        resource.setResourceScope("TENANT");
        resource.setIsRequired(1);
        resource.setIsGrantable(1);
        resource.setIsDisable(0);
        resource.setIsPrivileged(0);
        when(dao.lockRequiredFunctions()).thenReturn(List.of(function));
        when(dao.lockRequiredResources()).thenReturn(List.of(resource));
        when(dao.countEnabledFunction("tenant-a", "global-function-a", NOW)).thenReturn(1);
        when(dao.countEnabledResource("tenant-a", "global-resource-a", NOW)).thenReturn(1);
        when(dao.countInitialRoleFunction(any())).thenReturn(1);
        when(dao.countInitialRoleResource(any())).thenReturn(1);
    }

    /**
     * 验证功能与资源授权必须关联同一稳定角色。
     */
    @Test
    void shouldRegisterFunctionAndResourceOnTheSameStableRole() {
        service.initialize(tenant, NOW);

        ArgumentCaptor<AuthFunctionDO> functionGrant = ArgumentCaptor.forClass(AuthFunctionDO.class);
        ArgumentCaptor<AuthResourceDO> resourceGrant = ArgumentCaptor.forClass(AuthResourceDO.class);
        verify(dao).insertInitialRoleFunction(functionGrant.capture());
        verify(dao).insertInitialRoleResource(resourceGrant.capture());
        assertThat(functionGrant.getValue().getRoleId()).isEqualTo("admin-role-a");
        assertThat(functionGrant.getValue().getFuncId()).isEqualTo("global-function-a");
        assertThat(resourceGrant.getValue().getRoleId()).isEqualTo(functionGrant.getValue().getRoleId());
        assertThat(resourceGrant.getValue().getFuncId()).isEqualTo(functionGrant.getValue().getFuncId());
        assertThat(resourceGrant.getValue().getDefinitionResourceId()).isEqualTo("global-resource-a");
        assertThat(resourceGrant.getValue().getCanDelegate()).isZero();
        assertThat(resourceGrant.getValue().getTenantId()).isEqualTo("tenant-a");
        assertThat(resourceGrant.getValue().getOrgId()).isEqualTo("root-a");
    }

    /**
     * 验证必需资源被标记为敏感时拒绝自动创建授权。
     */
    @Test
    void shouldRejectRequiredSensitiveResourceBeforeCreatingEntitlements() {
        resource.setIsPrivileged(1);

        assertThatThrownBy(() -> service.initialize(tenant, NOW)).isInstanceOf(BusinessException.class);

        verify(dao, never()).insertInitialFunction(anyString(), anyString(), anyString(), anyString());
        verify(dao, never()).insertInitialRoleResource(any());
    }

    /**
     * 验证初始化不能使用其他租户的角色。
     */
    @Test
    void shouldRejectRoleFromAnotherTenant() {
        role.setTenantId("tenant-b");

        assertThatThrownBy(() -> service.initialize(tenant, NOW)).isInstanceOf(BusinessException.class);

        verify(dao, never()).lockRequiredFunctions();
        verify(dao, never()).insertInitialRoleFunction(any());
    }

    /**
     * 验证没有稳定角色键的历史角色不能用于初始化。
     */
    @Test
    void shouldRejectLegacyRoleWithoutStableRoleKey() {
        role.setRoleKey(null);

        assertThatThrownBy(() -> service.initialize(tenant, NOW)).isInstanceOf(BusinessException.class);

        verify(dao, never()).insertInitialRoleFunction(any());
    }

    /**
     * 验证已撤销或不一致的功能授权不会被自动恢复。
     */
    @Test
    void shouldRejectRevokedOrInconsistentFunctionGrantInsteadOfRestoringIt() {
        when(dao.countInitialRoleFunction(any())).thenReturn(0);

        assertThatThrownBy(() -> service.initialize(tenant, NOW)).isInstanceOf(BusinessException.class);

        verify(dao, never()).insertInitialRoleResource(any());
    }
}
