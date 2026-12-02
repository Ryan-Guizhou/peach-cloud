package com.peach.auth.launch.tenant;
import com.peach.auth.dao.TenantDao;
import com.peach.auth.dto.TenantDTO;
import com.peach.auth.entity.TenantDO;
import com.peach.auth.event.TenantUnavailableEvent;
import com.peach.auth.service.impl.TenantServiceImpl;
import com.peach.auth.service.impl.TenantInitializationService;
import com.peach.auth.service.impl.TenantOwnerInvitationService;
import com.peach.auth.service.impl.PlatformMemberService;
import com.peach.auth.service.support.AuthorizationChangeService;
import com.peach.auth.vo.TenantVO;
import com.peach.common.exception.BusinessException;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * 租户管理。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/21 18:00
 */
class TenantServiceImplTest {
    TenantDao dao;
    ApplicationEventPublisher events;
    TenantServiceImpl service;
    TenantInitializationService initialization;
    TenantOwnerInvitationService ownerInvitations;
    PlatformMemberService platform;
    @BeforeEach void setup() {
        dao = mock(TenantDao.class);
        events = mock(ApplicationEventPublisher.class);
        initialization = mock(TenantInitializationService.class);
        ownerInvitations = mock(TenantOwnerInvitationService.class);
        platform = mock(PlatformMemberService.class);
        service = new TenantServiceImpl(mock(AuthorizationChangeService.class), dao, events, initialization, ownerInvitations, platform);
        UserContext actor = new UserContext();
        actor.setUserId("admin-id"); actor.setUserCode("admin-account"); actor.setAuthDomain("PLATFORM");
        when(platform.requireSuperAdmin()).thenReturn(actor);
        when(platform.requireSuperAdminForWrite()).thenReturn(actor);
        SecurityContextHolder.set(actor);
    }
    @AfterEach void cleanup() { SecurityContextHolder.clear(); }
    TenantVO tenant(String status) {
        TenantVO tenant = new TenantVO();
        tenant.setId("id"); tenant.setTenantId("other"); tenant.setVersion(2L); tenant.setStatus(status);
        when(dao.selectById("id")).thenReturn(tenant);
        when(dao.lockByTenantId("other")).thenReturn(tenant);
        when(dao.lockByTenantId("current")).thenReturn(tenant);
        return tenant;
    }
    @Test void creationGeneratesStableIdentifiersAndServerAudit() {
        TenantDTO input = new TenantDTO(); input.setTenantCode("CODE"); input.setTenantName("Name"); input.setTenantType("ENTERPRISE");
        input.setId("client-id"); input.setVersion(999L);
        input.setOwnerUserCode("owner-account");
        when(dao.insert(any())).thenReturn(1);
        service.add(input);
        ArgumentCaptor<TenantDO> saved = ArgumentCaptor.forClass(TenantDO.class);
        verify(dao).insert(saved.capture());
        TenantDO value = saved.getValue();
        assertEquals(32, value.getId().length()); assertEquals(32, value.getTenantId().length());
        assertNotEquals(value.getId(), value.getTenantId());
        assertEquals("PENDING", value.getStatus()); assertEquals(0L, value.getVersion());
        assertEquals("admin-account", value.getCreatorCode()); assertNull(value.getActivatedTime());
        verify(ownerInvitations).registerOwner(eq(value.getTenantId()), eq("owner-account"), isNull(), eq("admin-id"), eq(value.getCreateTime()));
    }
    @Test void activationTimestampIsPreservedAcrossSuspension() {
        TenantVO tenant = tenant("PENDING");
        tenant.setInitStatus("SUCCESS");
        tenant.setRootOrgId("root");
        when(initialization.isComplete("other")).thenReturn(true);
        when(dao.updateStatus(any())).thenReturn(1);
        service.status("id", 2L, "ACTIVE");
        String first = tenant.getActivatedTime(); assertNotNull(first);
        service.status("id", 2L, "SUSPENDED");
        service.status("id", 2L, "ACTIVE");
        assertEquals(first, tenant.getActivatedTime());
        verify(events).publishEvent(any(TenantUnavailableEvent.class));
    }
    /**
     * 验证初始化步骤未全部成功时拒绝启用租户。
     */
    @Test
    void shouldRejectActivationBeforeAllInitializationStepsSucceed() {
        TenantVO tenant = tenant("PENDING");
        tenant.setInitStatus("RUNNING");
        tenant.setRootOrgId("root");
        assertThrows(BusinessException.class, () -> service.status("id", 2L, "ACTIVE"));
        verify(dao, never()).updateStatus(any());
    }

    @Test void closedTenantIsTerminal() {
        tenant("CLOSED");
        assertThrows(BusinessException.class, () -> service.status("id", 2L, "ACTIVE"));
        verify(dao, never()).updateStatus(any());
    }
    /**
     * 验证非平台治理身份不能停用或删除租户，也不会执行状态写入。
     */
    @Test void tenantIdentityCannotGovernTenants() {
        tenant("ACTIVE");
        when(platform.requirePermissionForWrite(anyString(), eq("other")))
                .thenThrow(new BusinessException("Platform administrator required"));
        assertThrows(BusinessException.class, () -> service.status("id", 2L, "SUSPENDED"));
        assertThrows(BusinessException.class, () -> service.delete("id", 2L));
        verify(dao, never()).updateStatus(any());
        verify(dao, never()).logicalDelete(any());
    }
    @Test void staleDatabaseVersionRejectsStatusAndPublishesNoEvent() {
        tenant("ACTIVE"); when(dao.updateStatus(any())).thenReturn(0);
        assertThrows(BusinessException.class, () -> service.status("id", 2L, "CLOSED"));
        verifyNoInteractions(events);
    }
    @Test void closedDeletionIsLogicalAndAudited() {
        tenant("CLOSED"); when(dao.logicalDelete(any())).thenReturn(1);
        service.delete("id", 2L);
        ArgumentCaptor<TenantDO> saved = ArgumentCaptor.forClass(TenantDO.class);
        verify(dao).logicalDelete(saved.capture());
        assertEquals("admin-id", saved.getValue().getDeleter());
        assertEquals("admin-account", saved.getValue().getModifierCode());
        assertNotNull(saved.getValue().getDeleteTime());
        verify(events).publishEvent(any(TenantUnavailableEvent.class));
    }
    @Test void activeTenantMustBeClosedBeforeDeletion() {
        tenant("ACTIVE");
        assertThrows(BusinessException.class, () -> service.delete("id", 2L));
        verify(dao, never()).logicalDelete(any());
    }
    @Test void detailUpdatePreservesTenantIdentityStatusAndActivation() {
        TenantVO tenant = tenant("ACTIVE"); tenant.setActivatedTime("original");
        when(dao.updateDetails(any())).thenReturn(1);
        TenantDTO input = new TenantDTO(); input.setId("id"); input.setVersion(2L);
        input.setTenantCode("NEW"); input.setTenantName("New name"); input.setTenantType("ENTERPRISE");
        service.update(input);
        assertEquals("other", tenant.getTenantId()); assertEquals("ACTIVE", tenant.getStatus());
        assertEquals("original", tenant.getActivatedTime()); assertEquals("admin-account", tenant.getModifierCode());
    }
    @Test void staleClientVersionRejectedBeforeWrite() {
        tenant("PENDING");
        assertThrows(BusinessException.class, () -> service.delete("id", 1L));
        verify(dao, never()).logicalDelete(any());
    }
}
