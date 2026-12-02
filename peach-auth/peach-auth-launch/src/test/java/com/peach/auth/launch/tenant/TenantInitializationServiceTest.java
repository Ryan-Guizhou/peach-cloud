package com.peach.auth.launch.tenant;

import com.peach.auth.dao.OrganizationDao;
import com.peach.auth.dao.RoleDao;
import com.peach.auth.entity.RoleDO;
import com.peach.auth.vo.OrganizationVO;
import com.peach.auth.dao.TenantDao;
import com.peach.auth.dao.TenantInitTaskDao;
import com.peach.auth.entity.OrganizationDO;
import com.peach.auth.service.impl.TenantInitializationService;
import com.peach.auth.service.impl.TenantEntitlementInitializationService;
import com.peach.auth.service.impl.TenantSettingInitializationService;
import com.peach.auth.vo.TenantInitTaskVO;
import com.peach.auth.vo.TenantVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import com.peach.common.exception.BusinessException;
import static org.mockito.Mockito.doThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TenantInitializationServiceTest {

    private final TenantDao tenantDao = mock(TenantDao.class);
    private final OrganizationDao organizationDao = mock(OrganizationDao.class);
    private final TenantInitTaskDao taskDao = mock(TenantInitTaskDao.class);
    private final RoleDao roleDao = mock(RoleDao.class);
    private final TenantSettingInitializationService settings = mock(TenantSettingInitializationService.class);
    private final TenantInitializationService service = new TenantInitializationService(tenantDao, organizationDao, taskDao, roleDao,
            mock(TenantEntitlementInitializationService.class), settings, List.of());

    private TenantVO tenant;
    private TenantInitTaskVO task;

    @BeforeEach
    void setUp() {
        tenant = new TenantVO();
        tenant.setTenantId("tenant");
        tenant.setTenantName("Example");
        tenant.setStatus("PENDING");
        tenant.setInitStatus("PENDING");
        task = new TenantInitTaskVO();
        task.setTenantId("tenant");
        task.setTaskCode("AUTH_ROOT");
        task.setRetryCount(0);
        task.setMaxRetry(3);
        task.setVersion(0L);
        when(tenantDao.lockByTenantId("tenant")).thenReturn(tenant);
    }

    @Test
    void registersExactlyTheRequiredStepsAndDoesNotPretendTheyHaveCompleted() {
        when(taskDao.insertStep(any(), eq("actor"), eq("2026-12-01 00:00:00"))).thenReturn(1);
        service.register("tenant", "actor", "2026-12-01 00:00:00");
        ArgumentCaptor<TenantInitTaskVO> rows = ArgumentCaptor.forClass(TenantInitTaskVO.class);
        verify(taskDao, times(8)).insertStep(rows.capture(), eq("actor"), eq("2026-12-01 00:00:00"));
        assertEquals(List.of("AUTH_ROOT", "AUTH_ROLE", "AUTH_OWNER", "ENTITLEMENT", "SETTING", "CODE_RULE", "MODULE_CHECK", "ACTIVATE"),
                rows.getAllValues().stream().map(TenantInitTaskVO::getTaskCode).toList());
        verifyNoInteractions(organizationDao);
        when(taskDao.selectByTenantId("tenant")).thenReturn(List.of(task));
        task.setStatus("SUCCESS");
        assertFalse(service.isComplete("tenant"));
    }

    @Test
    void createsRootAndRecordsTaskCompletionUsingTheGeneratedId() {
        when(taskDao.lockRunnableStep(eq(task), anyString())).thenReturn(task);
        when(taskDao.claimStep(eq(task), anyString(), anyString(), anyString())).thenReturn(1);
        when(tenantDao.recordRoot(eq("tenant"), anyString(), anyString())).thenReturn(1);
        when(taskDao.completeStep(eq(task), anyString(), anyString())).thenReturn(1);
        service.initializeStep(task);
        ArgumentCaptor<OrganizationDO> root = ArgumentCaptor.forClass(OrganizationDO.class);
        verify(organizationDao).insert(root.capture());
        OrganizationDO row = root.getValue();
        assertEquals(32, row.getOrgId().length());
        assertEquals("tenant", row.getTenantId());
        assertEquals("ROOT", row.getOrgType());
        assertEquals("/" + row.getOrgId() + "/", row.getOrgPath());
        assertEquals(0, row.getOrgLevel());
        assertNull(row.getParentOrgId());
        verify(tenantDao).recordRoot(eq("tenant"), eq(row.getOrgId()), anyString());
        verify(taskDao).completeStep(eq(task), anyString(), anyString());
    }

    @Test
    void closedTenantAndStaleCandidateCannotCreateRoots() {
        tenant.setStatus("CLOSED");
        service.initializeStep(task);
        verifyNoInteractions(taskDao, organizationDao);
        tenant.setStatus("PENDING");
        when(taskDao.lockRunnableStep(eq(task), anyString())).thenReturn(null);
        service.initializeStep(task);
        verifyNoInteractions(organizationDao);
        verify(taskDao, never()).claimStep(any(), anyString(), anyString(), anyString());
    }

    @Test
    void shouldCreateOnlyReservedRolesForTenantWithNoOrganizationMode() {
        tenant.setOrgMode("NONE");
        tenant.setRootOrgId("root");
        task.setTaskCode("AUTH_ROLE");
        OrganizationVO root = new OrganizationVO();
        root.setOrgId("root");
        root.setTenantId("tenant");
        root.setOrgType("ROOT");
        root.setOrgPath("/root/");
        root.setOrgLevel(0);
        root.setStatus("ENABLE");
        when(organizationDao.selectById("root")).thenReturn(root);
        when(taskDao.lockRunnableStep(eq(task), anyString())).thenReturn(task);
        when(taskDao.claimStep(eq(task), anyString(), anyString(), anyString())).thenReturn(1);
        when(taskDao.completeStep(eq(task), anyString(), anyString())).thenReturn(1);

        when(roleDao.insertReservedRole(any())).thenReturn(1);
        service.initializeStep(task);

        ArgumentCaptor<RoleDO> roles = ArgumentCaptor.forClass(RoleDO.class);
        verify(roleDao, times(2)).insertReservedRole(roles.capture());
        assertEquals(List.of("TENANT_ADMIN", "TENANT_USER"),
                roles.getAllValues().stream().map(RoleDO::getRoleCode).toList());
        assertEquals(List.of("TENANT_ADMIN", "TENANT_USER"),
                roles.getAllValues().stream().map(RoleDO::getRoleKey).toList());
        assertEquals("TENANT", roles.getAllValues().get(0).getRoleScope());
        assertEquals("SYSTEM", roles.getAllValues().get(0).getRoleType());
        verify(taskDao).completeStep(eq(task), anyString(), anyString());
    }

    @Test
    void exhaustedRetryMarksTenantFailedOnlyAfterVersionedTaskWrite() {
        task.setRetryCount(2);
        when(taskDao.lockRunnableStep(eq(task), anyString())).thenReturn(task);
        when(taskDao.recordStepFailure(eq(task), anyString(), eq(null))).thenReturn(1);
        service.recordFailure(task);
        verify(tenantDao).markInitializationFailed(eq("tenant"), anyString());
    }

    @Test
    void settingStepInvokesTheRealRemoteInitializerBeforeTaskCompletion() {
        task.setTaskCode("SETTING");
        when(taskDao.lockRunnableStep(eq(task), anyString())).thenReturn(task);
        when(taskDao.claimStep(eq(task), anyString(), anyString(), anyString())).thenReturn(1);
        when(taskDao.completeStep(eq(task), anyString(), anyString())).thenReturn(1);
        service.initializeStep(task);
        verify(settings).initialize("tenant");
        verify(taskDao).completeStep(eq(task), anyString(), anyString());
    }

    @Test
    void remoteSettingFailureNeverRecordsSuccessfulInitialization() {
        task.setTaskCode("SETTING");
        when(taskDao.lockRunnableStep(eq(task), anyString())).thenReturn(task);
        when(taskDao.claimStep(eq(task), anyString(), anyString(), anyString())).thenReturn(1);
        doThrow(new BusinessException("Settings unavailable")).when(settings).initialize("tenant");
        assertThrows(BusinessException.class, () -> service.initializeStep(task));
        verify(taskDao, never()).completeStep(any(), anyString(), anyString());
        verify(tenantDao, never()).activateInitialized(anyString(), anyString());
    }

    @Test
    void moduleWithoutARealReadinessProviderBlocksActivation() {
        task.setTaskCode("MODULE_CHECK");
        when(taskDao.lockRunnableStep(eq(task), anyString())).thenReturn(task);
        when(taskDao.claimStep(eq(task), anyString(), anyString(), anyString())).thenReturn(1);
        when(tenantDao.selectEnabledModules(eq("tenant"), anyString())).thenReturn(List.of("unknown-module"));
        assertThrows(BusinessException.class, () -> service.initializeStep(task));
        verify(taskDao, never()).completeStep(any(), anyString(), anyString());
        verify(tenantDao, never()).activateInitialized(anyString(), anyString());
    }

    @Test
    void missingPrerequisiteCannotBeSkippedByAnActivateCandidate() {
        task.setTaskCode("ACTIVATE");
        when(taskDao.lockRunnableStep(eq(task), anyString())).thenReturn(task);
        when(taskDao.claimStep(eq(task), anyString(), anyString(), anyString())).thenReturn(1);
        when(taskDao.selectByTenantId("tenant")).thenReturn(List.of());
        assertThrows(BusinessException.class, () -> service.initializeStep(task));
        verify(tenantDao, never()).activateInitialized(anyString(), anyString());
        verify(taskDao, never()).completeStep(any(), anyString(), anyString());
    }
}
