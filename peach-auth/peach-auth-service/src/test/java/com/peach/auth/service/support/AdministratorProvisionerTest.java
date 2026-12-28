package com.peach.auth.service.support;

import com.peach.auth.dao.RoleDao;
import com.peach.auth.vo.RoleVO;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 守住新机构预制授权的完整写链和提交后缓存刷新边界。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 15:15
 */
class AdministratorProvisionerTest {

    /**
     * 清除管理员初始化测试身份。
     */
    @AfterEach
    void clear() {
        SecurityContextHolder.clear();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    /**
     * 验证管理员实际绑定并在事务提交后刷新。
     */
    @Test
    void shouldProvisionRealBindingsAndRefreshOnlyAfterCommit() {
        RoleDao roles = mock(RoleDao.class);
        LoginPermissionCacheRefresher refresher = mock(LoginPermissionCacheRefresher.class);
        AdministratorProvisioner provisioner = new AdministratorProvisioner(roles, refresher);
        UserContext actor = new UserContext();
        actor.setOrgId("default-org");
        actor.setUserId("actor");
        SecurityContextHolder.set(actor);
        RoleVO role = new RoleVO();
        role.setOrgId("new-org");
        role.setRoleCode("RL0001");
        when(roles.selectPermissionRoles()).thenReturn(List.of(role));
        TransactionSynchronizationManager.initSynchronization();

        provisioner.provisionOrganization("new-org");

        verify(roles).provisionAdministratorRole("new-org", "actor");
        verify(roles).provisionAdministratorOrganization("new-org", "actor");
        verify(roles).provisionAdministratorMember("new-org", "actor");
        verify(roles).lockProvisionedAdministrators();
        verify(roles).provisionAdministratorFunctions("actor");
        verify(roles).provisionAdministratorResources("actor");
        verifyNoInteractions(refresher);
        TransactionSynchronizationManager.getSynchronizations().forEach(callback -> callback.afterCommit());
        verify(refresher).refreshUsersByRole("new-org", "RL0001");
    }
}
