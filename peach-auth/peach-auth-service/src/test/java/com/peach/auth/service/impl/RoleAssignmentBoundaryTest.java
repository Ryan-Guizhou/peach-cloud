package com.peach.auth.service.impl;

import com.peach.auth.dao.FunctionDao;
import com.peach.auth.dao.ResourceDao;
import com.peach.auth.dao.RoleDao;
import com.peach.auth.dao.RoleWorkspaceDao;
import com.peach.auth.dto.UserRoleAuthDTO;
import com.peach.auth.entity.AuthPartyDO;
import com.peach.auth.service.support.AuthLogSupport;
import com.peach.auth.service.support.LoginPermissionCacheRefresher;
import com.peach.auth.vo.RoleVO;
import com.peach.auth.vo.UserVO;
import com.peach.common.exception.BusinessException;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 守住旧用户角色入口的目标机构、角色有效性和提交后刷新契约。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 15:20
 */
class RoleAssignmentBoundaryTest {

    private final RoleDao roles = mock(RoleDao.class);
    private final RoleWorkspaceDao grants = mock(RoleWorkspaceDao.class);
    private final LoginPermissionCacheRefresher refresher = mock(LoginPermissionCacheRefresher.class);
    private final RoleWorkspaceService service = new RoleWorkspaceService(roles, grants, mock(FunctionDao.class),
            mock(ResourceDao.class), refresher, mock(AuthLogSupport.class));

    @BeforeEach
    void setUp() {
        UserContext actor = new UserContext();
        actor.setOrgId("current-org");
        actor.setUserId("actor");
        SecurityContextHolder.set(actor);
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clear();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void shouldRejectAForgedOrganizationBeforeLookingUpTargets() {
        UserRoleAuthDTO input = command();
        input.setOrgId("foreign-org");
        assertThatThrownBy(() -> service.saveUserRoles(input)).isInstanceOf(BusinessException.class);
        verifyNoInteractions(roles);
        verify(grants, never()).deleteUserRoles(anyString(), anyString());
    }

    @Test
    void shouldRejectUnknownRolesBeforeReplacingExistingBindings() {
        when(roles.select(any())).thenReturn(List.of());
        assertThatThrownBy(() -> service.saveUserRoles(command())).isInstanceOf(BusinessException.class);
        verify(grants, never()).deleteUserRoles(anyString(), anyString());
    }

    @Test
    void shouldUseTheActualRoleTypeAndRefreshOnlyTheTargetOrganizationAfterCommit() {
        RoleVO role = new RoleVO();
        role.setRoleId("role-id");
        role.setRoleCode("ROLE");
        role.setRoleType("SYSTEM");
        role.setOrgId("current-org");
        when(roles.select(any())).thenReturn(List.of(role));
        when(grants.lockRole(eq("role-id"), any())).thenReturn(role);
        when(grants.lockUser("current-org", "target-user")).thenReturn(new UserVO());
        TransactionSynchronizationManager.initSynchronization();

        service.saveUserRoles(command());

        ArgumentCaptor<AuthPartyDO> binding = ArgumentCaptor.forClass(AuthPartyDO.class);
        verify(grants).insertMember(binding.capture());
        assertThat(binding.getValue().getRoleType()).isEqualTo("SYSTEM");
        assertThat(binding.getValue().getOrgId()).isEqualTo("current-org");
        verify(grants).deleteUserRoles("current-org", "target-user");
        verifyNoInteractions(refresher);
        TransactionSynchronizationManager.getSynchronizations().forEach(callback -> callback.afterCommit());
        verify(refresher).refreshUserByCode("current-org", "target-user");
    }

    /**
     * 构造当前机构的完整角色替换命令。
     * @return 测试命令
     */
    private UserRoleAuthDTO command() {
        UserRoleAuthDTO input = new UserRoleAuthDTO();
        input.setOrgId("current-org");
        input.setUserCode("target-user");
        input.setRoleCodeList(List.of("ROLE"));
        return input;
    }
}
