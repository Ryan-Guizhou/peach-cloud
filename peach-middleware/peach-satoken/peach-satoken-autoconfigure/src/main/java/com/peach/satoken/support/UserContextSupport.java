package com.peach.satoken.support;

import java.util.Objects;

import cn.dev33.satoken.stp.StpUtil;
import com.peach.common.constant.SaTokenConstant;
import com.peach.satoken.constant.SatokenConstant;
import com.peach.satoken.context.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Indexed;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.Collection;
import java.util.LinkedHashMap;
import com.peach.common.constant.PlatformEndpointPolicy;
import org.springframework.util.AntPathMatcher;

/**
 * 从当前已认证令牌会话获取租户机构范围，再读取相同范围的缓存。
 * 用户级基础资料缓存仅提供身份展示信息，不能确定租户、机构或权限范围。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/10/10 15:30
 */
@Slf4j
@Indexed
@Component
@RequiredArgsConstructor
public class UserContextSupport {

    private final StringRedisTemplate redisTemplate;

    /**
     * 恢复当前已认证用户的业务上下文。缺失会话、范围、版本或不匹配的缓存时拒绝恢复。
     * @param userId 已认证用户业务 ID
     * @return 与当前令牌一致的上下文；不可恢复时返回 null
     */
    public UserContext getUserContextByUserId(String userId) {
        Object loginId = StpUtil.getLoginIdDefaultNull();
        if (!StringUtils.hasText(userId) || loginId == null || !userId.equals(String.valueOf(loginId))) {
            return null;
        }

        String token = StpUtil.getTokenValue();
        if (!StringUtils.hasText(token)) {
            return null;
        }

        var session = StpUtil.getStpLogic().getTokenSessionByToken(token, false);
        if (session == null) {
            return null;
        }

        if (!"READY".equals(session.getString(SaTokenConstant.TOKEN_SESSION_SNAPSHOT_READY))) {
            return null;
        }
        try {
            if (Long.parseLong(session.getString(SaTokenConstant.TOKEN_SESSION_AUTH_VALID_UNTIL)) <= System.currentTimeMillis()) {
                return null;
            }
        } catch (NumberFormatException exception) {
            return null;
        }
        String tenantId = session.getString(SaTokenConstant.TOKEN_SESSION_TENANT_ID);
        String orgId = session.getString(SaTokenConstant.TOKEN_SESSION_ORG_ID);
        String version = session.getString(SaTokenConstant.TOKEN_SESSION_CONTEXT_VERSION);
        String domain = session.getString(SaTokenConstant.TOKEN_SESSION_AUTH_DOMAIN);
        boolean platform = "PLATFORM".equals(domain);
        if (!StringUtils.hasText(version)
                || (platform && (tenantId != null || orgId != null))
                || (!platform && ((domain != null && !"TENANT".equals(domain))
                    || !StringUtils.hasText(tenantId)))) {
            return null;
        }

        long contextVersion;
        try {
            contextVersion = Long.parseLong(version);
        } catch (NumberFormatException exception) {
            log.warn("Invalid token context version, userId={}", userId);
            return null;
        }

        if (contextVersion <= 0) {
            return null;
        }

        String globalRevision = session.getString(SaTokenConstant.TOKEN_SESSION_GLOBAL_REVISION);
        String tenantRevision = session.getString(SaTokenConstant.TOKEN_SESSION_TENANT_REVISION);
        if (!validRevision(globalRevision, "GLOBAL")
                || (!platform && !validRevision(tenantRevision, "TENANT:" + tenantId))) {
            return null;
        }
        String userAuthVersion = session.getString(SaTokenConstant.TOKEN_SESSION_USER_AUTH_VERSION);
        String versionKey = SaTokenConstant.userAuthVersionKey(userId);
        if (!SaTokenConstant.isValidUserAuthVersion(userAuthVersion)
                || !userAuthVersion.equals(redisTemplate.opsForValue().get(versionKey))) {
            return null;
        }

        if (platform) {
            String memberId = session.getString(SaTokenConstant.TOKEN_SESSION_MEMBER_ID);
            String memberVersion = session.getString(SaTokenConstant.TOKEN_SESSION_MEMBER_VERSION);
            if (!StringUtils.hasText(memberId) || !SaTokenConstant.isValidUserAuthVersion(memberVersion)) {
                return null;
            }

            return restorePlatformContext(userId, memberId, memberVersion, userAuthVersion, contextVersion);
        }

        String key = SatokenConstant.userContextCacheKey(userId, tenantId, orgId);
        Map<Object, Object> scope = new LinkedHashMap<>();
        Object storedContext = session.get(SaTokenConstant.TOKEN_SESSION_CONTEXT_SNAPSHOT);
        if (storedContext instanceof Map<?, ?> values) {
            values.forEach(scope::put);
        }
        if (scope == null || !userId.equals(scope.get(SatokenConstant.USER_PROFILE_FIELD_USER_ID))
                || !tenantId.equals(scope.get(SatokenConstant.USER_PROFILE_FIELD_TENANT_ID))
                || !Objects.toString(orgId, "").equals(scope.get(SatokenConstant.USER_PROFILE_FIELD_ORG_ID))) {
            log.warn("User context cache missing or mismatched, userId={}", userId);
            return null;
        }

        Map<Object, Object> identity = redisTemplate.opsForHash()
                .entries(SatokenConstant.USER_PROFILE_CACHE_PREFIX + userId);
        if (identity == null || !userId.equals(identity.get(SatokenConstant.USER_PROFILE_FIELD_USER_ID))) {
            return null;
        }

        String userCode = value(identity, SatokenConstant.USER_PROFILE_FIELD_USER_CODE);
        if (!StringUtils.hasText(userCode)) {
            return null;
        }

        UserContext context = new UserContext();
        context.setAuthDomain("TENANT");
        context.setMemberId(session.getString(SaTokenConstant.TOKEN_SESSION_MEMBER_ID));
        String memberVersion = session.getString(SaTokenConstant.TOKEN_SESSION_MEMBER_VERSION);
        if (!SaTokenConstant.isValidUserAuthVersion(memberVersion) || context.getMemberId() == null) {
            return null;
        }
        context.setMemberVersion(Long.parseLong(memberVersion));
        context.setUserId(userId);
        context.setUserCode(userCode);
        context.setUserName(value(identity, SatokenConstant.USER_PROFILE_FIELD_USER_NAME));
        context.setTenantId(tenantId);
        context.setTenantName(value(scope, SatokenConstant.USER_PROFILE_FIELD_TENANT_NAME));
        context.setOrgId(orgId);
        context.setOrgCode(value(scope, SatokenConstant.USER_PROFILE_FIELD_ORG_CODE));
        context.setOrgName(value(scope, SatokenConstant.USER_PROFILE_FIELD_ORG_NAME));
        context.setLang(value(identity, SatokenConstant.USER_PROFILE_FIELD_LANG));
        context.setContextVersion(contextVersion);
        context.setAuthVersion(Long.parseLong(userAuthVersion));
        if (!userAuthVersion.equals(redisTemplate.opsForValue().get(versionKey))) {
            return null;
        }

        if (!validRevision(globalRevision, "GLOBAL") || !validRevision(tenantRevision, "TENANT:" + tenantId)) {
            return null;
        }
        return context;
    }

    /**
     * 恢复独立平台身份，不读取或填充任何客户租户机构。
     * @param userId 已认证账号
     * @param memberId 平台成员主键
     * @param memberVersion 令牌绑定的成员版本
     * @param accountVersion 令牌绑定的账号版本
     * @param contextVersion 令牌上下文版本
     * @return 完整平台身份或空
     */
    /** 实际 API 权限来自当前 Token 的独立快照，而非其他设备共享的用户级键。 */
    public boolean isApiAllowed(UserContext actor, String method, String path) {
        if (PlatformEndpointPolicy.isAccountOperation(method, path)) {
            return true;
        }
        Object stored = StpUtil.getTokenSession().get(SaTokenConstant.TOKEN_SESSION_API_PERMISSIONS);
        if (!(stored instanceof Collection<?> resources) || resources.size() > 5000) {
            return false;
        }
        String canonical = path.startsWith("/api/") ? path : "/api" + path;
        AntPathMatcher matcher = new AntPathMatcher();
        for (Object item : resources) {
            if (!(item instanceof String resource)) {
                return false;
            }
            int separator = resource.indexOf(':');
            if (separator > 0 && (method.equals(resource.substring(0, separator))
                    || "ANY".equals(resource.substring(0, separator)))
                    && matcher.match(resource.substring(separator + 1), canonical)) {
                return true;
            }
        }
        return false;
    }

    /** 缺失、阻断及未知格式均不代表就绪授权版本。 */
    private boolean validRevision(String value, String scope) {
        return value != null && value.matches("[0-9]+:[a-fA-F0-9]{32}")
                && value.equals(redisTemplate.opsForValue().get(SaTokenConstant.AUTH_REVISION_PREFIX + scope));
    }

    /**
     * 校验平台成员授权版本并恢复与全局账号绑定的平台上下文。
     * @param userId 账号标识
     * @param memberId 平台成员标识
     * @param memberVersion 平台成员授权版本
     * @param accountVersion 账号授权版本
     * @param contextVersion 会话上下文版本
     * @return 恢复的平台上下文，校验失败时返回空值
     */
    private UserContext restorePlatformContext(String userId, String memberId, String memberVersion,
                                               String accountVersion, long contextVersion) {
        String key = SaTokenConstant.platformContextCacheKey(userId, memberId);
        if (!memberVersion.equals(redisTemplate.opsForValue().get(key))) {
            return null;
        }

        Map<Object, Object> identity = redisTemplate.opsForHash()
                .entries(SatokenConstant.USER_PROFILE_CACHE_PREFIX + userId);
        if (identity == null || !userId.equals(identity.get(SatokenConstant.USER_PROFILE_FIELD_USER_ID))) {
            return null;
        }

        String userCode = value(identity, SatokenConstant.USER_PROFILE_FIELD_USER_CODE);
        if (!StringUtils.hasText(userCode)
                || !memberVersion.equals(redisTemplate.opsForValue().get(key))
                || !accountVersion.equals(redisTemplate.opsForValue().get(SaTokenConstant.userAuthVersionKey(userId)))) {
            return null;
        }

        UserContext context = new UserContext();
        context.setAuthDomain("PLATFORM");
        context.setMemberId(memberId);
        context.setMemberVersion(Long.parseLong(memberVersion));
        context.setUserId(userId);
        context.setUserCode(userCode);
        context.setUserName(value(identity, SatokenConstant.USER_PROFILE_FIELD_USER_NAME));
        context.setLang(value(identity, SatokenConstant.USER_PROFILE_FIELD_LANG));
        context.setContextVersion(contextVersion);
        context.setAuthVersion(Long.parseLong(accountVersion));
        return context;
    }

    /**
     * 读取缓存字段的字符串值。
     * @param values 缓存字段集合
     * @param field 字段名
     * @return 字段对应的值；不存在时返回 null
     */
    private String value(Map<Object, Object> values, String field) {
        Object value = values.get(field);
        return value == null ? null : String.valueOf(value);
    }
}
