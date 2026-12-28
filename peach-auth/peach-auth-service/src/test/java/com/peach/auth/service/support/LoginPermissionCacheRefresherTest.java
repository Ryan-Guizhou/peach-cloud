package com.peach.auth.service.support;

import com.peach.auth.dao.AuthPartyDao;
import com.peach.auth.dao.UserDao;
import com.peach.auth.dao.UserOrgDao;
import com.peach.auth.service.IRoleService;
import com.peach.auth.service.assembler.LoginPermissionAssembler;
import com.peach.auth.vo.UserOrgVO;
import com.peach.auth.vo.UserVO;
import com.peach.common.constant.SaTokenConstant;
import org.junit.jupiter.api.Test;
import com.peach.redis.tool.RedisTextDao;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 目标机构绑定失效时只撤销该机构缓存，不能误用另一机构的权限快照。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 15:20
 */
class LoginPermissionCacheRefresherTest {

    /**
     * 验证目标机构失效时清理上下文且不切换机构。
     */
    @Test
    void shouldClearTheTargetContextInsteadOfFallingBackToAnotherOrganization() {
        RedisTextDao redis = mock(RedisTextDao.class);
        UserDao users = mock(UserDao.class);
        UserOrgDao memberships = mock(UserOrgDao.class);
        IRoleService roles = mock(IRoleService.class);
        LoginPermissionAssembler assembler = mock(LoginPermissionAssembler.class);
        LoginPermissionCacheRefresher refresher = new LoginPermissionCacheRefresher(redis, users,
                memberships, roles, assembler, mock(AuthPartyDao.class));
        UserVO user = new UserVO();
        user.setUserId("user-id");
        when(users.select(any())).thenReturn(List.of(user));
        UserOrgVO other = new UserOrgVO();
        other.setOrgId("other-org");
        when(memberships.selectByUserId("user-id")).thenReturn(List.of(other));

        refresher.refreshUserByCode("removed-org", "user-code");

        verify(redis).delete(SaTokenConstant.userApiResourceCacheKey("user-id", "removed-org"));
        verifyNoInteractions(roles, assembler);
    }
}
