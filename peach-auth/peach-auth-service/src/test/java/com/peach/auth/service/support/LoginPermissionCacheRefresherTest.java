package com.peach.auth.service.support;

import com.peach.auth.dao.AuthPartyDao;
import com.peach.auth.dao.UserDao;
import com.peach.auth.dao.UserOrgDao;
import com.peach.auth.service.IRoleService;
import com.peach.auth.service.assembler.LoginPermissionAssembler;
import com.peach.auth.vo.UserOrgVO;
import com.peach.auth.vo.UserVO;
import com.peach.common.constant.SaTokenConstant;
import com.peach.satoken.constant.SatokenConstant;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 守住权限缓存刷新必须命中目标租户及机构的约束，不能把其他机构的权限写进缓存。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 15:00
 */
class LoginPermissionCacheRefresherTest {

    /**
     * 验证目标成员绑定缺失时不刷新其他机构的权限缓存。
     */
    @Test
    void shouldNotRefreshAnotherOrganizationWhenTargetBindingIsMissing() {
        var redis = mock(StringRedisTemplate.class);
        var users = mock(UserDao.class);
        var orgs = mock(UserOrgDao.class);
        var roles = mock(IRoleService.class);
        var assembler = mock(LoginPermissionAssembler.class);
        var refresher = new LoginPermissionCacheRefresher(redis, users, orgs, roles, assembler,
                mock(AuthPartyDao.class));
        var user = new UserVO();
        user.setUserId("user");
        var binding = new UserOrgVO();
        binding.setTenantId("tenant");
        binding.setOrgId("other-org");
        when(users.select(any())).thenReturn(List.of(user));
        when(orgs.selectByUserIdAndTenantId("user", "tenant")).thenReturn(List.of(binding));

        refresher.refreshUserByCode("tenant", "target-org", "user-code");

        verify(redis).delete(SaTokenConstant.userApiResourceCacheKey("user", "tenant", "target-org"));
        verify(redis).delete(SatokenConstant.userContextCacheKey("user", "tenant", "target-org"));
        verify(redis).delete(SatokenConstant.userButtonResourceCacheKey("user", "tenant", "target-org"));
        verifyNoInteractions(roles, assembler);
    }
}
