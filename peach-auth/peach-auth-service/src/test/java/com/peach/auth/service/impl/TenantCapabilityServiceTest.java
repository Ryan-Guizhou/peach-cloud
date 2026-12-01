package com.peach.auth.service.impl;

import com.peach.auth.dao.PlatformCatalogDao;
import com.peach.auth.dao.TenantDao;
import com.peach.auth.dao.TenantEntitlementDao;
import com.peach.auth.dto.TenantCapabilityDTO;
import com.peach.auth.vo.FunctionVO;
import com.peach.auth.vo.ResourceVO;
import com.peach.auth.vo.TenantCapabilityVO;
import com.peach.auth.vo.TenantVO;
import com.peach.common.exception.BusinessException;
import com.peach.satoken.context.UserContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 守住租户能力的稳定定义、版本、父子依赖以及活动会话安全边界。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1
 */
class TenantCapabilityServiceTest {

    private final PlatformMemberService platform = mock(PlatformMemberService.class);

    private final TenantDao tenantDao = mock(TenantDao.class);

    private final PlatformCatalogDao catalog = mock(PlatformCatalogDao.class);

    private final TenantEntitlementDao entitlement = mock(TenantEntitlementDao.class);

    private final TenantCapabilityService service = new TenantCapabilityService(platform, tenantDao, catalog, entitlement);

    private TenantVO tenant;

    @BeforeEach
    void setUp() {
        UserContext actor = new UserContext();
        actor.setUserId("platform-user");
        actor.setAuthDomain("PLATFORM");
        when(platform.requireSuperAdminForWrite()).thenReturn(actor);
        tenant = new TenantVO();
        tenant.setTenantId("tenant");
        tenant.setStatus("PENDING");
        when(tenantDao.lockByTenantId("tenant")).thenReturn(tenant);
    }

    @Test
    void shouldEnableGrantableGlobalFunctionWithStableDefinitionId() {
        when(catalog.lockFunction("function")).thenReturn(function("function", null));
        when(entitlement.insertManualFunction(anyString(), eq("tenant"), eq("function"),
                eq("platform-user"), anyString())).thenReturn(1);

        service.changeState(command("FUNCTION", "function", "ENABLED", null));

        verify(entitlement).insertManualFunction(anyString(), eq("tenant"), eq("function"),
                eq("platform-user"), anyString());
    }

    @Test
    void shouldRejectActiveTenantBeforeReadingDefinitions() {
        tenant.setStatus("ACTIVE");

        assertThatThrownBy(() -> service.changeState(command("FUNCTION", "function", "ENABLED", null)))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(catalog, entitlement);
    }

    @Test
    void shouldRejectPlatformOnlyDefinition() {
        FunctionVO definition = function("function", null);
        definition.setFuncScope("PLATFORM");
        when(catalog.lockFunction("function")).thenReturn(definition);

        assertThatThrownBy(() -> service.changeState(command("FUNCTION", "function", "ENABLED", null)))
                .isInstanceOf(BusinessException.class);

        verify(entitlement, never()).insertManualFunction(anyString(), anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void shouldRejectChildUntilParentIsEnabled() {
        when(catalog.lockFunction("child")).thenReturn(function("child", "parent"));
        when(catalog.lockFunction("parent")).thenReturn(function("parent", null));

        assertThatThrownBy(() -> service.changeState(command("FUNCTION", "child", "ENABLED", null)))
                .isInstanceOf(BusinessException.class);

        verify(entitlement, never()).insertManualFunction(anyString(), anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void shouldRejectRevokingFunctionWithEnabledDependents() {
        when(catalog.lockFunction("function")).thenReturn(function("function", null));
        when(entitlement.lockFunctionEntitlement("tenant", "function")).thenReturn(existing("ENABLED", 3L));
        when(entitlement.countEnabledDependents("tenant", "function")).thenReturn(1);

        assertThatThrownBy(() -> service.changeState(command("FUNCTION", "function", "REVOKED", 3L)))
                .isInstanceOf(BusinessException.class);

        verify(entitlement, never()).updateFunctionEntitlement(eq("tenant"), eq("function"), eq(3L),
                anyString(), anyString(), anyString());
    }

    @Test
    void shouldRejectRevocationOfRequiredFunction() {
        FunctionVO definition = function("function", null);
        definition.setIsRequired(1);
        when(catalog.lockFunction("function")).thenReturn(definition);
        when(entitlement.lockFunctionEntitlement("tenant", "function")).thenReturn(existing("ENABLED", 3L));

        assertThatThrownBy(() -> service.changeState(command("FUNCTION", "function", "REVOKED", 3L)))
                .isInstanceOf(BusinessException.class);

        verify(entitlement, never()).updateFunctionEntitlement(eq("tenant"), eq("function"), eq(3L),
                anyString(), anyString(), anyString());
    }

    @Test
    void shouldRequireVersionForExplicitRegrant() {
        when(catalog.lockFunction("function")).thenReturn(function("function", null));
        when(entitlement.lockFunctionEntitlement("tenant", "function")).thenReturn(existing("REVOKED", 4L));

        assertThatThrownBy(() -> service.changeState(command("FUNCTION", "function", "ENABLED", 3L)))
                .isInstanceOf(BusinessException.class);
        verify(entitlement, never()).updateFunctionEntitlement(eq("tenant"), eq("function"), eq(3L),
                anyString(), anyString(), anyString());

        when(entitlement.updateFunctionEntitlement(eq("tenant"), eq("function"), eq(4L),
                eq("ENABLED"), eq("platform-user"), anyString())).thenReturn(1);

        service.changeState(command("FUNCTION", "function", "ENABLED", 4L));

        verify(entitlement).updateFunctionEntitlement(eq("tenant"), eq("function"), eq(4L),
                eq("ENABLED"), eq("platform-user"), anyString());
    }

    @Test
    void shouldRejectSensitiveResourceEvenIfCatalogMarksItGrantable() {
        ResourceVO resource = new ResourceVO();
        resource.setResourceId("resource");
        resource.setFuncId("function");
        resource.setFuncCode("function");
        resource.setResourceScope("TENANT");
        resource.setResourceType("API");
        resource.setIsGrantable(1);
        resource.setIsDisable(0);
        resource.setIsPrivileged(1);
        when(catalog.selectResource("resource")).thenReturn(resource);
        when(catalog.lockResource("resource")).thenReturn(resource);
        when(catalog.lockFunction("function")).thenReturn(function("function", null));

        assertThatThrownBy(() -> service.changeState(command("RESOURCE", "resource", "ENABLED", null)))
                .isInstanceOf(BusinessException.class);

        verify(entitlement, never()).insertManualResource(anyString(), anyString(), anyString(), anyString(), anyString());
    }

    private FunctionVO function(String id, String parentId) {
        FunctionVO definition = new FunctionVO();
        definition.setFuncId(id);
        definition.setFuncCode(id);
        definition.setParentFuncId(parentId);
        definition.setFuncScope("TENANT");
        definition.setIsGrantable(1);
        definition.setIsRequired(0);
        definition.setIsDisable(0);
        return definition;
    }

    private TenantCapabilityVO existing(String state, long version) {
        TenantCapabilityVO value = new TenantCapabilityVO();
        value.setState(state);
        value.setVersion(version);
        value.setEntitlementDeleted(0);
        return value;
    }

    private TenantCapabilityDTO command(String kind, String definitionId, String state, Long version) {
        TenantCapabilityDTO input = new TenantCapabilityDTO();
        input.setTenantId("tenant");
        input.setKind(kind);
        input.setDefinitionId(definitionId);
        input.setState(state);
        input.setVersion(version);
        return input;
    }
}
