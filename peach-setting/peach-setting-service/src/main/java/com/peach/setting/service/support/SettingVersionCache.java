package com.peach.setting.service.support;

import com.alibaba.fastjson.JSON;
import com.peach.common.exception.BusinessException;
import com.peach.setting.dao.SettingRevisionDao;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.function.Supplier;

/**
 * 以数据库已提交版本隔离缓存，旧查询回填不会污染新版本。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:29
 */
@Component
@RequiredArgsConstructor
public class SettingVersionCache {
    private final SettingRevisionDao revisionDao;
    private final SettingRevisionPublisher publisher;
    private final StringRedisTemplate redis;

    /** 查询当前版本，不能以本地旧版本降级。 */
    public long version() {
        return revisionDao.selectVersion();
    }

    /** 缓存单条公共配置；空结果不缓存。 */
    public <T> T read(String namespace, String identity, Class<T> type, Supplier<T> loader) {
        String key = key(namespace, "object", type, identity);
        String cached = redis.opsForValue().get(key);
        if (cached != null) {
            return JSON.parseObject(cached, type);
        }
        T result = loader.get();
        if (result != null) {
            redis.opsForValue().set(key, JSON.toJSONString(result), Duration.ofMinutes(10));
        }
        return result;
    }

    /** 缓存静态集合；动态权限查询不得调用此方法。 */
    public <T> List<T> readList(String namespace, String identity, Class<T> type, Supplier<List<T>> loader) {
        String key = key(namespace, "list", type, identity);
        String cached = redis.opsForValue().get(key);
        if (cached != null) {
            return JSON.parseArray(cached, type);
        }
        List<T> result = loader.get();
        redis.opsForValue().set(key, JSON.toJSONString(result), Duration.ofMinutes(10));
        return result;
    }

    /** 必须由业务事务调用，提交失败时版本一并回滚。 */
    public void changed() {
        revisionDao.increaseVersion();
        TransactionUtils.runAfterCommit(publisher::publish);
    }

    /**
     * 同时隔离查询形状和返回类型，业务编码与主键相同也不会共用缓存。
     * @param namespace 业务命名空间
     * @param shape 单条或列表
     * @param type 返回元素类型
     * @param identity 查询标识
     * @return 当前版本的缓存键
     */
    private String key(String namespace, String shape, Class<?> type, String identity) {
        try {
            String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(identity.getBytes(StandardCharsets.UTF_8)));
            return "peach:setting:catalog:" + version() + ":" + namespace + ":" + shape + ":" + type.getName() + ":" + digest;
        } catch (NoSuchAlgorithmException exception) {
            throw new BusinessException("Setting cache digest is unavailable");
        }
    }
}
