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

/**
 * 验证租户开通按持久步骤和真实依赖结果推进，失败、关闭或过期任务不得绕过激活门禁。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 16:23
 */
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

    /**
     * 建立待开通租户、初始化候选任务及测试依赖的基础状态。
     */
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

    /**
     * 验证注册恰好八个必要初始化步骤且初始任务状态未伪造完成。
     */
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

    /**
     * 验证技术根创建后使用新生成的真实机构ID推进租户及任务状态。
     */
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

    /**
     * 验证关闭租户和过期候选任务均不能创建技术根。
     */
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

    /**
     * 验证 NONE 组织模式只创建保留系统角色，不产生额外业务角色。
     */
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

    /**
     * 验证重试耗尽仅在版本化任务失败写入成功后标记租户失败。
     */
    @Test
    void exhaustedRetryMarksTenantFailedOnlyAfterVersionedTaskWrite() {
        task.setRetryCount(2);
        when(taskDao.lockRunnableStep(eq(task), anyString())).thenReturn(task);
        when(taskDao.recordStepFailure(eq(task), anyString(), eq(null))).thenReturn(1);
        service.recordFailure(task);
        verify(tenantDao).markInitializationFailed(eq("tenant"), anyString());
    }

    /**
     * 验证 SETTING 步骤调用真实远端初始化契约后才记录完成。
     */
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

    /**
     * 验证远端设置初始化失败时不得登记任务完成。
     */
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

    /**
     * 验证已开通但缺少真实就绪检查器的模块阻断租户激活。
     */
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

    /**
     * 验证缺少必要前置任务时 ACTIVATE 候选不得跳过验证。
     */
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
