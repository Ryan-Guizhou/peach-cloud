package com.peach.captcha.service;

/**
 * 图片验证码缓存服务。
 *
 * 验证码凭证依赖「读一次即失效」的语义，因此实现必须保证 {@link #getAndDelete} 与
 * {@link #incrementAndExpire} 的原子性，否则并发校验会出现重复消费或计数丢失。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:40
 */
public interface CaptchaCacheService {

    /**
     * 写入缓存并设置过期时间。
     *
     * @param key 键
     * @param value 值
     * @param expiresInSeconds 过期时间（秒）
     */
    void set(String key, String value, long expiresInSeconds);

    /**
     * 判断键是否存在且未过期。
     *
     * @param key 键
     * @return 存在时返回 {@code true}
     */
    boolean exists(String key);

    /**
     * 删除键。
     *
     * @param key 键
     */
    void delete(String key);

    /**
     * 读取键对应的值。
     *
     * @param key 键
     * @return 值；不存在或已过期时返回 {@code null}
     */
    String get(String key);

    /**
     * 原子增加计数，首次写入时设置过期时间。
     *
     * @param key 计数键
     * @param val 增量，必须为正数
     * @param expiresInSeconds 首次写入的有效期
     * @return 当前计数
     */
    Long incrementAndExpire(String key, long val, long expiresInSeconds);

    /**
     * 原子读取并移除验证码，保证凭证只消费一次。
     *
     * @param key 验证码键
     * @return 已消费的值，不存在或过期返回 {@code null}
     */
    String getAndDelete(String key);
}
