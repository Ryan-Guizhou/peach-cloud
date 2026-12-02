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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 两个令牌的业务上下文由各自的会话确定，用户级资料不得覆盖当前租户和机构。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 15:00
 */
class UserContextSupportTest {

    /** 全局授权修订测试值。 */
    private static final String GLOBAL_REVISION = "1:aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";

    /** 租户授权修订测试值。 */
    private static final String TENANT_REVISION = "2:bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";

    /**
     * 验证独立令牌各自恢复作用域，不依赖最近登录的用户资料。
     */
    @Test
    void shouldRestoreEachTokenFromItsOwnScopeInsteadOfLastLoginProfile() {
        var redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.get(SaTokenConstant.userAuthVersionKey("user"))).thenReturn("0");
        stubRevisions(values, "tenant-a", "tenant-b");
        HashOperations<String, Object, Object> hashes = mock(HashOperations.class);
        when(redis.opsForHash()).thenReturn(hashes);
        when(hashes.entries(SatokenConstant.USER_PROFILE_CACHE_PREFIX + "user")).thenReturn(Map.of(
                SatokenConstant.USER_PROFILE_FIELD_USER_ID, "user",
                SatokenConstant.USER_PROFILE_FIELD_USER_CODE, "user-code",
                SatokenConstant.USER_PROFILE_FIELD_TENANT_ID, "tenant-b",
                SatokenConstant.USER_PROFILE_FIELD_ORG_ID, "org-b"));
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
            assertThat(contextA).isNotNull();
            assertThat(contextB).isNotNull();
            assertThat(contextA.getTenantId()).isEqualTo("tenant-a");
            assertThat(contextA.getOrgId()).isEqualTo("org-a");
            assertThat(contextA.getContextVersion()).isEqualTo(101);
            assertThat(contextB.getTenantId()).isEqualTo("tenant-b");
            assertThat(contextB.getOrgId()).isEqualTo("org-b");
            assertThat(contextB.getContextVersion()).isEqualTo(202);
        }
    }

    /**
     * 验证缺少令牌独立作用域快照时拒绝恢复，不回退到用户资料。
     */
    @Test
    void shouldRejectMissingScopedSnapshotWithoutFallingBackToUserProfile() {
        var redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.get(SaTokenConstant.userAuthVersionKey("user"))).thenReturn("0");
        stubRevisions(values, "tenant-a");
        HashOperations<String, Object, Object> hashes = mock(HashOperations.class);
        when(redis.opsForHash()).thenReturn(hashes);
        when(hashes.entries(SatokenConstant.USER_PROFILE_CACHE_PREFIX + "user"))
                .thenReturn(Map.of(SatokenConstant.USER_PROFILE_FIELD_USER_ID, "user",
                        SatokenConstant.USER_PROFILE_FIELD_USER_CODE, "user-code",
                        SatokenConstant.USER_PROFILE_FIELD_TENANT_ID, "tenant-a",
                        SatokenConstant.USER_PROFILE_FIELD_ORG_ID, "org-a"));
        var logic = mock(StpLogic.class);
        var tokenSession = session("tenant-a", "org-a", "101");
        when(tokenSession.get(SaTokenConstant.TOKEN_SESSION_CONTEXT_SNAPSHOT)).thenReturn(null);
        when(logic.getTokenSessionByToken("token-a", false)).thenReturn(tokenSession);

        try (var stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::getLoginIdDefaultNull).thenReturn("user");
            stp.when(StpUtil::getStpLogic).thenReturn(logic);
            stp.when(StpUtil::getTokenValue).thenReturn("token-a");
            assertThat(new UserContextSupport(redis).getUserContextByUserId("user")).isNull();
            verify(redis, never()).opsForHash();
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
        stubRevisions(values, "tenant-a");
        var logic = mock(StpLogic.class);
        var tokenSession = session("tenant-a", "org-a", "101");
        when(logic.getTokenSessionByToken("token-a", false)).thenReturn(tokenSession);
        var support = new UserContextSupport(redis);

        try (var stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::getLoginIdDefaultNull).thenReturn("user");
            stp.when(StpUtil::getStpLogic).thenReturn(logic);
            stp.when(StpUtil::getTokenValue).thenReturn("token-a");
            for (int index = 0; index < 3; index++) {
                assertThat(support.getUserContextByUserId("user")).isNull();
            }
            verify(redis, never()).opsForHash();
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
        when(session.getString(SaTokenConstant.TOKEN_SESSION_SNAPSHOT_READY)).thenReturn("READY");
        when(session.getString(SaTokenConstant.TOKEN_SESSION_AUTH_VALID_UNTIL)).thenReturn(Long.toString(Long.MAX_VALUE));
        when(session.getString(SaTokenConstant.TOKEN_SESSION_AUTH_DOMAIN)).thenReturn("TENANT");
        when(session.getString(SaTokenConstant.TOKEN_SESSION_GLOBAL_REVISION)).thenReturn(GLOBAL_REVISION);
        when(session.getString(SaTokenConstant.TOKEN_SESSION_TENANT_REVISION)).thenReturn(TENANT_REVISION);
        when(session.getString(SaTokenConstant.TOKEN_SESSION_MEMBER_ID)).thenReturn("member-" + tenantId);
        when(session.getString(SaTokenConstant.TOKEN_SESSION_MEMBER_VERSION)).thenReturn("0");
        var snapshot = scope(tenantId, orgId);
        when(session.get(SaTokenConstant.TOKEN_SESSION_CONTEXT_SNAPSHOT)).thenReturn(snapshot);
        when(session.getString(SaTokenConstant.TOKEN_SESSION_TENANT_ID)).thenReturn(tenantId);
        when(session.getString(SaTokenConstant.TOKEN_SESSION_ORG_ID)).thenReturn(orgId);
        when(session.getString(SaTokenConstant.TOKEN_SESSION_CONTEXT_VERSION)).thenReturn(version);
        when(session.getString(SaTokenConstant.TOKEN_SESSION_USER_AUTH_VERSION)).thenReturn("0");
        return session;
    }

    /**
     * 模拟全局及指定租户已就绪的授权修订。
     * @param values Redis 值操作
     * @param tenantIds 租户标识集合
     */
    private void stubRevisions(ValueOperations<String, String> values, String... tenantIds) {
        when(values.get(SaTokenConstant.AUTH_REVISION_PREFIX + "GLOBAL")).thenReturn(GLOBAL_REVISION);
        for (String tenantId : tenantIds) {
            when(values.get(SaTokenConstant.AUTH_REVISION_PREFIX + "TENANT:" + tenantId)).thenReturn(TENANT_REVISION);
        }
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
