package com.peach.satoken.support;

import org.springframework.data.redis.serializer.SerializationException;
import com.peach.satoken.constant.SatokenConstant;
import com.peach.satoken.context.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.peach.redis.tool.RedisDao;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 从 Redis Hash 加载用户上下文，保留缓存键约定并校验用户 ID 一致性。
 * 上下文包含用户ID、编码、姓名、组织和语言等信息，
 * 缓存 Key 格式为 {@link SatokenConstant#USER_PROFILE_CACHE_PREFIX} + userId，使用 Hash 结构存储字段。
 * 缓存缺失或 userId 不匹配时返回 {@code null}。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/10/10 15:30
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserContextSupport {

    private final RedisDao redisDao;

    /**
     * 根据用户ID查询并构建用户上下文对象。
     *
     * <p>从 Redis 中读取指定 Key 的 Hash 数据，校验 userId 是否一致，
     * 若成功则封装为 {@link UserContext} 对象，否则返回 {@code null}。</p>
     *
     * @param userId 用户ID（不可为空，为空时直接返回 {@code null}）
     * @return 用户上下文对象，若缓存不存在或数据无效则返回 {@code null}
     */
    public UserContext getUserContextByUserId(String userId) {
        if (isBlank(userId)) {
            log.warn("getUserContextByUserId called with empty/null userId, return null");
            return null;
        }

        String key = SatokenConstant.USER_PROFILE_CACHE_PREFIX + userId;
        log.debug("Loading user context from redis, userId={}", userId);

        Map<Object, Object> values;
        try {
            values = redisDao.hmGet(key);
        } catch (SerializationException ex) {
            // 旧版明文哈希或损坏的用户资料不能用于鉴权，由过滤器返回 401，重新登录后重建。
            log.warn("Incompatible user profile cache, sign-in required, userId={}", userId);
            return null;
        }

        if (values == null || values.isEmpty()) {
            log.debug("User context cache miss, userId={}", userId);
            return null;
        }

        // 校验缓存中 userId 是否匹配，防止脏数据
        String cachedUserId = value(values, SatokenConstant.USER_PROFILE_FIELD_USER_ID);
        if (!userId.equals(cachedUserId)) {
            log.warn("User ID mismatch in user context cache, expected={}, actual={}",
                    userId, cachedUserId);
            return null;
        }

        UserContext context = new UserContext();
        context.setUserId(userId);
        context.setUserCode(value(values, SatokenConstant.USER_PROFILE_FIELD_USER_CODE));
        context.setUserName(value(values, SatokenConstant.USER_PROFILE_FIELD_USER_NAME));
        context.setOrgId(value(values, SatokenConstant.USER_PROFILE_FIELD_ORG_ID));
        context.setOrgCode(value(values, SatokenConstant.USER_PROFILE_FIELD_ORG_CODE));
        context.setOrgName(value(values, SatokenConstant.USER_PROFILE_FIELD_ORG_NAME));
        context.setLang(value(values, SatokenConstant.USER_PROFILE_FIELD_LANG));
        context.setContextVersion(longValue(values, SatokenConstant.USER_PROFILE_FIELD_CONTEXT_VERSION));

        log.debug("User context loaded successfully, userId: {}", userId);
        return context;
    }

    /**
     * 从 Hash 中安全获取字符串值。
     *
     * @param values Redis Hash 结果集
     * @param field  字段名
     * @return 字段对应的字符串值，若不存在则返回 {@code null}
     */
    private String value(Map<Object, Object> values, String field) {
        Object value = values.get(field);
        return value == null ? null : String.valueOf(value);
    }

    /**
     * 从 Hash 中安全获取 long 值。
     *
     * @param values Redis Hash 结果集
     * @param field  字段名
     * @return 字段对应的 long 值，若转换失败或不存在则返回 0L
     */
    private long longValue(Map<Object, Object> values, String field) {
        String value = value(values, field);
        if (isBlank(value)) {
            return 0L;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            log.warn("Failed to parse long value for field '{}', value: '{}', return default 0L",
                    field, value, e);
            return 0L;
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
