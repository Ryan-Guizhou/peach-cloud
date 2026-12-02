package com.peach.satoken.support;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpLogic;
import cn.dev33.satoken.stp.StpUtil;
import com.peach.common.constant.SaTokenConstant;
import com.peach.satoken.constant.SatokenConstant;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * 两个令牌的业务上下文由各自的会话确定，用户级资料不得覆盖当前租户和机构。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 15:00
 */
class UserContextSupportTest {

    /**
     * 验证独立令牌各自恢复作用域，不依赖最近登录的用户资料。
     */
    @Test
    void shouldRestoreEachTokenFromItsOwnScopeInsteadOfLastLoginProfile() {
        var redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.get(SaTokenConstant.userAuthVersionKey("user"))).thenReturn("0");
        HashOperations<String, Object, Object> hashes = mock(HashOperations.class);
        when(redis.opsForHash()).thenReturn(hashes);
        when(hashes.entries(SatokenConstant.USER_PROFILE_CACHE_PREFIX + "user")).thenReturn(Map.of(
                SatokenConstant.USER_PROFILE_FIELD_USER_ID, "user",
                SatokenConstant.USER_PROFILE_FIELD_USER_CODE, "user-code",
                SatokenConstant.USER_PROFILE_FIELD_TENANT_ID, "tenant-b",
                SatokenConstant.USER_PROFILE_FIELD_ORG_ID, "org-b"));
        when(hashes.entries(SatokenConstant.userContextCacheKey("user", "tenant-a", "org-a")))
                .thenReturn(scope("tenant-a", "org-a"));
        when(hashes.entries(SatokenConstant.userContextCacheKey("user", "tenant-b", "org-b")))
                .thenReturn(scope("tenant-b", "org-b"));
        var logic = mock(StpLogic.class);
        var first = session("tenant-a", "org-a", "101");
        var second = session("tenant-b", "org-b", "202");
        when(logic.getTokenSessionByToken("token-a", false)).thenReturn(first);
        when(logic.getTokenSessionByToken("token-b", false)).thenReturn(second);
        var support = new UserContextSupport(redis);

        try (var stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::getLoginIdDefaultNull).thenReturn("user");
            stp.when(StpUtil::getStpLogic).thenReturn(logic);
            stp.when(StpUtil::getTokenValue).thenReturn("token-a", "token-b");
            var contextA = support.getUserContextByUserId("user");
            var contextB = support.getUserContextByUserId("user");
            assertThat(contextA.getTenantId()).isEqualTo("tenant-a");
            assertThat(contextA.getOrgId()).isEqualTo("org-a");
            assertThat(contextA.getContextVersion()).isEqualTo(101);
            assertThat(contextB.getTenantId()).isEqualTo("tenant-b");
            assertThat(contextB.getOrgId()).isEqualTo("org-b");
            assertThat(contextB.getContextVersion()).isEqualTo(202);
        }
    }

    /**
     * 验证缺少指定作用域缓存时拒绝恢复，不回退到用户资料。
     */
    @Test
    void shouldRejectMissingScopedCacheWithoutFallingBackToUserProfile() {
        var redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.get(SaTokenConstant.userAuthVersionKey("user"))).thenReturn("0");
        HashOperations<String, Object, Object> hashes = mock(HashOperations.class);
        when(redis.opsForHash()).thenReturn(hashes);
        when(hashes.entries(SatokenConstant.userContextCacheKey("user", "tenant-a", "org-a")))
                .thenReturn(Map.of());
        var logic = mock(StpLogic.class);
        when(logic.getTokenSessionByToken("token-a", false)).thenReturn(session("tenant-a", "org-a", "101"));

        try (var stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::getLoginIdDefaultNull).thenReturn("user");
            stp.when(StpUtil::getStpLogic).thenReturn(logic);
            stp.when(StpUtil::getTokenValue).thenReturn("token-a");
            assertThat(new UserContextSupport(redis).getUserContextByUserId("user")).isNull();
        }
    }

    /**
     * 验证账号授权版本阻断或过期时拒绝恢复业务上下文。
     */
    @Test
    void shouldRejectBlockedOrStaleAccountVersionWithoutRestoringBusinessContext() {
        var redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.get(SaTokenConstant.userAuthVersionKey("user")))
                .thenReturn("BLOCKED:0", "1", null);
        var logic = mock(StpLogic.class);
        when(logic.getTokenSessionByToken("token-a", false)).thenReturn(session("tenant-a", "org-a", "101"));
        var support = new UserContextSupport(redis);

        try (var stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::getLoginIdDefaultNull).thenReturn("user");
            stp.when(StpUtil::getStpLogic).thenReturn(logic);
            stp.when(StpUtil::getTokenValue).thenReturn("token-a");
            for (int index = 0; index < 3; index++) {
                assertThat(support.getUserContextByUserId("user")).isNull();
            }
        }
    }

    /**
     * 构造给定令牌业务范围及版本的会话。
     * @param tenantId 租户
     * @param orgId 机构
     * @param version 会话版本
     * @return 模拟令牌会话
     */
    private SaSession session(String tenantId, String orgId, String version) {
        var session = mock(SaSession.class);
        when(session.getString(SaTokenConstant.TOKEN_SESSION_TENANT_ID)).thenReturn(tenantId);
        when(session.getString(SaTokenConstant.TOKEN_SESSION_ORG_ID)).thenReturn(orgId);
        when(session.getString(SaTokenConstant.TOKEN_SESSION_CONTEXT_VERSION)).thenReturn(version);
        when(session.getString(SaTokenConstant.TOKEN_SESSION_USER_AUTH_VERSION)).thenReturn("0");
        return session;
    }

    /**
     * 构造仅包含指定租户机构的缓存。
     * @param tenantId 租户
     * @param orgId 机构
     * @return 缓存字段
     */
    private Map<Object, Object> scope(String tenantId, String orgId) {
        return Map.of(SatokenConstant.USER_PROFILE_FIELD_USER_ID, "user",
                SatokenConstant.USER_PROFILE_FIELD_TENANT_ID, tenantId,
                SatokenConstant.USER_PROFILE_FIELD_ORG_ID, orgId);
    }
}
