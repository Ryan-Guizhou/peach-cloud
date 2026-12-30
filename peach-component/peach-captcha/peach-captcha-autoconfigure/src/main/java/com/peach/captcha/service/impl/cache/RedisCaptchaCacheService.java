package com.peach.captcha.service.impl.cache;

import com.peach.captcha.service.CaptchaCacheService;
import com.peach.redis.tool.RedisDao;

import java.util.List;
import java.util.Objects;


/**
 * Redis验证码缓存服务类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:55
 */
public class RedisCaptchaCacheService implements CaptchaCacheService {

    private static final long DEFAULT_COUNTER_TTL_SECONDS = 60L;

    private final RedisDao redisDao;

    public RedisCaptchaCacheService(RedisDao redisDao) {
        this.redisDao = redisDao;
    }

    @Override
    public void set(String key, String value, long expiresInSeconds) {
        redisDao.vSet(key, value, expiresInSeconds);
    }

    @Override
    public boolean exists(String key) {
        return redisDao.existsKey(key);
    }

    @Override
    public void delete(String key) {
        redisDao.delete(key);
    }

    @Override
    public String get(String key) {
        return Objects.toString(redisDao.vGet(key), null);
    }

    @Override
    public Long increment(String key, long val) {
        return incrementAndExpire(key, val, DEFAULT_COUNTER_TTL_SECONDS);
    }

    @Override
    public Long incrementAndExpire(String key, long val, long expiresInSeconds) {
        if (val <= 0 || expiresInSeconds <= 0) {
            throw new IllegalArgumentException("Increment and expiration must be positive");
        }
        return Objects.requireNonNull(redisDao.execute(RedisDao.CAPTCHA_INCREMENT_WITH_TTL,
                List.of(key), String.valueOf(val), String.valueOf(expiresInSeconds)),
                "Redis captcha counter increment returned no result");
    }

    @Override
    public String getAndDelete(String key) {
        return Objects.toString(redisDao.vGetAndDelete(key), null);
    }
}
