package com.peach.redis.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * 全应用共享的多级缓存预算，不预注册业务名称。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 12:00
 */
@Data
@ConfigurationProperties("peach.multicache")
public class MultiCacheConfig {
    private boolean enabled = true;
    private Local local = new Local();
    private Redis redis = new Redis();
    private Duration nullTtl = Duration.ZERO;

    /**
     * 所有逻辑缓存共用的本地容量。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/30 12:00
     */
    @Data
    public static class Local {
        private long maximumSize = 10000;
        private Duration ttl = Duration.ofSeconds(30);
    }

    /**
     * 分布式数据的独立有效期和正向随机抖动。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/30 12:00
     */
    @Data
    public static class Redis {
        private Duration ttl = Duration.ofMinutes(10);
        private Duration jitter = Duration.ofSeconds(30);
    }
}
