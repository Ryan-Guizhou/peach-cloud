package com.peach.code.autoconfigure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import com.peach.redis.tool.RedisDao;

import java.util.List;

/**
 * 使用原子脚本在数据库锁内合并 Redis 水位，不设置过期时间。
 *
 * 脚本以十进制字符串比较，避免 Lua 浮点数损失 18 位序号精度；INCR 后 GET 返回精确值。
 * Redis 故障或无效缓存均退回当前数据库锁内的持久水位，未提交的 Redis 预留可产生空号。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/23 10:45
 */
final class RedisCodeSequenceCoordinator implements CodeSequenceCoordinator {

    private static final Logger LOGGER = LoggerFactory.getLogger(RedisCodeSequenceCoordinator.class);
    private final RedisDao redis;
    private final String keyPrefix;

    /**
     * 注入协调流水号分配的 Redis 客户端。
     *
     * @param redis Redis操作入口
     * @param properties 组件配置
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    RedisCodeSequenceCoordinator(RedisDao redis, CodeProperties properties) {
        this.redis = redis;
        this.keyPrefix = properties.getRedisKeyPrefix();
        if (keyPrefix == null || keyPrefix.isBlank()) {
            throw new IllegalArgumentException("Redis code key prefix must not be blank");
        }
    }

    @Override
    public long next(String codeType, long durable, long maximum) {
        try {
            String value = redis.execute(RedisDao.ALLOCATE, List.of(keyPrefix + codeType),
                    Long.toString(durable), Long.toString(maximum));
            return value == null ? durable + 1 : Long.parseLong(value);
        } catch (DataAccessException | NumberFormatException ex) {
            LOGGER.warn("Redis code coordination unavailable; continuing under the MySQL rule lock");
            return durable + 1;
        }
    }
}
