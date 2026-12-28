package com.peach.auth.service.impl;

import com.peach.auth.dao.UserDao;
import com.peach.auth.dao.UserOrgDao;
import com.peach.auth.dto.UserDTO;
import com.peach.auth.entity.UserDO;
import com.peach.auth.entity.UserOrgDO;
import com.peach.auth.vo.UserOrgVO;
import com.peach.auth.vo.UserVO;
import com.peach.common.exception.BusinessException;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 守住用户创建后的登录凭证格式、机构绑定及跨机构访问限制。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 15:15
 */
class UserAdministrationTest {

    private final UserDao users = mock(UserDao.class);
    private final UserOrgDao organizations = mock(UserOrgDao.class);
    private final UserServiceImpl service = new UserServiceImpl(users, organizations, null, null, null, null, null, null, null);

    /**
     * 初始化用户管理测试依赖。
     */
    @BeforeEach
    void setUp() {
        UserContext actor = new UserContext();
        actor.setUserId("actor");
        actor.setOrgId("current-org");
        SecurityContextHolder.set(actor);
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clear();
    }

    /**
     * 验证新用户标识由服务端生成并绑定可信机构。
     */
    @Test
    void shouldGenerateIdentityAndBindTheNewAccountToTheTrustedOrganization() {
        UserDTO input = new UserDTO();
        input.setUserId("untrusted-id");
        input.setDefaultOrgId("untrusted-org");
        input.setUserCode("new-user");
        input.setPassword("fixture-password");
        service.add(input);

        ArgumentCaptor<UserDO> user = ArgumentCaptor.forClass(UserDO.class);
        ArgumentCaptor<UserOrgDO> membership = ArgumentCaptor.forClass(UserOrgDO.class);
        verify(users).insert(user.capture());
        verify(organizations).insert(membership.capture());
        assertThat(user.getValue().getUserId()).hasSize(32).isNotEqualTo("untrusted-id");
        assertThat(user.getValue().getDefaultOrgId()).isEqualTo("current-org");
        assertThat(user.getValue().getPassword()).isEqualTo(Base64.getEncoder()
                .encodeToString(input.getPassword().getBytes(StandardCharsets.UTF_8)));
        assertThat(membership.getValue().getUserId()).isEqualTo(user.getValue().getUserId());
        assertThat(membership.getValue().getOrgId()).isEqualTo("current-org");
        assertThat(membership.getValue().getIsDefault()).isEqualTo(1);
    }

    /**
     * 验证拒绝管理其他机构用户。
     */
    @Test
    void shouldRejectAUserOutsideTheCurrentOrganization() {
        UserVO user = new UserVO();
        user.setUserId("foreign-user");
        when(users.selectById("foreign-user")).thenReturn(user);
        UserOrgVO membership = new UserOrgVO();
        membership.setOrgId("another-org");
        when(organizations.selectByUserId("foreign-user")).thenReturn(List.of(membership));

        assertThatThrownBy(() -> service.selectUserById("foreign-user")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.delById("foreign-user")).isInstanceOf(BusinessException.class);
    }
}
