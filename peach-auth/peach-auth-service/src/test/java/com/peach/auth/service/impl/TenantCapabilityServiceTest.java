package com.peach.auth.service.impl;

import com.peach.auth.dao.PlatformCatalogDao;
import com.peach.auth.dao.TenantDao;
import com.peach.auth.dao.TenantEntitlementDao;
import com.peach.auth.dto.TenantCapabilityDTO;
import com.peach.auth.service.support.AuthorizationChangeService;
import com.peach.auth.service.support.SecurityAuditService;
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
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 守住租户能力的稳定定义、版本、父子依赖以及活动会话安全边界。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
class TenantCapabilityServiceTest {

    private final PlatformMemberService platform = mock(PlatformMemberService.class);

    private final TenantDao tenantDao = mock(TenantDao.class);

    private final PlatformCatalogDao catalog = mock(PlatformCatalogDao.class);

    private final TenantEntitlementDao entitlement = mock(TenantEntitlementDao.class);

    private final AuthorizationChangeService changes = mock(AuthorizationChangeService.class);

    private final SecurityAuditService audit = mock(SecurityAuditService.class);

    private final TenantCapabilityService service = new TenantCapabilityService(changes, audit, platform, tenantDao, catalog, entitlement);

    private TenantVO tenant;

    /**
     * 建立平台治理主体、目标租户及能力目录访问依赖。
     */
    @BeforeEach
    void setUp() {
        UserContext actor = new UserContext();
        actor.setUserId("platform-user");
        actor.setAuthDomain("PLATFORM");
        when(platform.requirePermissionForWrite("tenantCapability:write", "tenant")).thenReturn(actor);
        tenant = new TenantVO();
        tenant.setTenantId("tenant");
        tenant.setStatus("PENDING");
        when(tenantDao.lockByTenantId("tenant")).thenReturn(tenant);
    }

    /**
     * 验证以稳定功能业务ID首次开启可授权的全局功能。
     */
    @Test
    void shouldEnableGrantableGlobalFunctionWithStableDefinitionId() {
        when(catalog.lockFunction("function")).thenReturn(function("function", null));
        when(entitlement.insertManualFunction(anyString(), eq("tenant"), eq("function"),
                eq("platform-user"), anyString())).thenReturn(1);

        service.changeState(command("FUNCTION", "function", "ENABLED", null));

        verify(entitlement).insertManualFunction(anyString(), eq("tenant"), eq("function"),
                eq("platform-user"), anyString());
    }

    /**
     * 验证活跃租户变更能力前先阻断旧授权世代，再写入新许可。
     */
    @Test
    void shouldEstablishBarrierBeforeChangingActiveTenantCapabilities() {
        tenant.setStatus("ACTIVE");
        tenant.setActivatedTime("2026-12-01 00:00:00");
        when(catalog.lockFunction("function")).thenReturn(function("function", null));
        when(entitlement.insertManualFunction(anyString(), eq("tenant"), eq("function"),
                eq("platform-user"), anyString())).thenReturn(1);

        service.changeState(command("FUNCTION", "function", "ENABLED", null));

        var order = inOrder(changes, entitlement);
        order.verify(changes).beginTenantChange("tenant");
        order.verify(entitlement).insertManualFunction(anyString(), eq("tenant"), eq("function"),
                eq("platform-user"), anyString());
    }

    /**
     * 验证平台专属功能不得开启给客户租户。
     */
    @Test
    void shouldRejectPlatformOnlyDefinition() {
        FunctionVO definition = function("function", null);
        definition.setFuncScope("PLATFORM");
        when(catalog.lockFunction("function")).thenReturn(definition);

        assertThatThrownBy(() -> service.changeState(command("FUNCTION", "function", "ENABLED", null)))
                .isInstanceOf(BusinessException.class);

        verify(entitlement, never()).insertManualFunction(anyString(), anyString(), anyString(), anyString(), anyString());
    }

    /**
     * 验证父功能未开启时拒绝开启子功能。
     */
    @Test
    void shouldRejectChildUntilParentIsEnabled() {
        when(catalog.lockFunction("child")).thenReturn(function("child", "parent"));
        when(catalog.lockFunction("parent")).thenReturn(function("parent", null));

        assertThatThrownBy(() -> service.changeState(command("FUNCTION", "child", "ENABLED", null)))
                .isInstanceOf(BusinessException.class);

        verify(entitlement, never()).insertManualFunction(anyString(), anyString(), anyString(), anyString(), anyString());
    }

    /**
     * 验证仍有启用依赖项的功能不得撤销。
     */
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

    /**
     * 验证必需功能不允许手动撤销。
     */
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

    /**
     * 验证重新开启历史已撤销的能力必须携带预期版本。
     */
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

    /**
     * 验证敏感资源即使标记可开通也不得经普通入口开启。
     */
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

    /**
     * 构造指定稳定ID和父功能ID的可开通功能定义。
     * @param id 功能稳定业务ID
     * @param parentId 父功能稳定业务ID
     * @return 测试全局功能定义
     */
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

    /**
     * 构造指定历史开通状态及版本的能力投影。
     * @param state 历史开通状态
     * @param version 历史记录版本
     * @return 测试租户能力投影
     */
    private TenantCapabilityVO existing(String state, long version) {
        TenantCapabilityVO value = new TenantCapabilityVO();
        value.setState(state);
        value.setVersion(version);
        value.setEntitlementDeleted(0);
        return value;
    }

    /**
     * 构造针对固定测试租户的能力变更命令。
     * @param kind 能力类型
     * @param definitionId 稳定目录业务ID
     * @param state 目标状态
     * @param version 预期历史版本
     * @return 测试能力变更命令
     */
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
