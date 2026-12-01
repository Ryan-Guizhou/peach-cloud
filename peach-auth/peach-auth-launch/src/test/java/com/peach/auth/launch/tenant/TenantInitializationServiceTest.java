package com.peach.auth.launch.tenant;

import com.peach.auth.dao.OrganizationDao;
import com.peach.auth.dao.TenantDao;
import com.peach.auth.dao.TenantInitTaskDao;
import com.peach.auth.entity.OrganizationDO;
import com.peach.auth.service.impl.TenantInitializationService;
import com.peach.auth.vo.TenantInitTaskVO;
import com.peach.auth.vo.TenantVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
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
    private final TenantInitializationService service = new TenantInitializationService(tenantDao, organizationDao, taskDao);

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
        when(taskDao.lockRunnableRoot(eq(task), anyString())).thenReturn(task);
        when(taskDao.claimRoot(eq(task), anyString(), anyString(), anyString())).thenReturn(1);
        when(tenantDao.recordRoot(eq("tenant"), anyString(), anyString())).thenReturn(1);
        when(taskDao.completeRoot(eq(task), anyString(), anyString())).thenReturn(1);
        service.initializeRoot(task);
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
        verify(taskDao).completeRoot(eq(task), anyString(), anyString());
    }

    @Test
    void closedTenantAndStaleCandidateCannotCreateRoots() {
        tenant.setStatus("CLOSED");
        service.initializeRoot(task);
        verifyNoInteractions(taskDao, organizationDao);
        tenant.setStatus("PENDING");
        when(taskDao.lockRunnableRoot(eq(task), anyString())).thenReturn(null);
        service.initializeRoot(task);
        verifyNoInteractions(organizationDao);
        verify(taskDao, never()).claimRoot(any(), anyString(), anyString(), anyString());
    }

    @Test
    void exhaustedRetryMarksTenantFailedOnlyAfterVersionedTaskWrite() {
        task.setRetryCount(2);
        when(taskDao.lockRunnableRoot(eq(task), anyString())).thenReturn(task);
        when(taskDao.recordRootFailure(eq(task), anyString(), eq(null))).thenReturn(1);
        service.recordFailure(task);
        verify(tenantDao).markInitializationFailed(eq("tenant"), anyString());
    }
}
