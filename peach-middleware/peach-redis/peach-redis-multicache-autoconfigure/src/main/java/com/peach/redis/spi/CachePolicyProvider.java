package com.peach.redis.spi;

import java.time.Duration;

/**
 * 按 Spring 顺序覆盖业务范围的有效期。零本地有效期禁用 L1，零空值有效期禁止负缓存。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 12:00
 */
@FunctionalInterface
public interface CachePolicyProvider {
    /** 显式声明跨应用共享的固定范围，禁止按外部输入选择目标应用。 */
    default String application(String name, String current) {
        return current;
    }

    Policy resolve(String cacheName, Policy defaults);

    /**
     * 每次创建逻辑缓存时固定生效的期限。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/30 12:00
     */
    record Policy(Duration localTtl, Duration redisTtl, Duration nullTtl) {
        public Policy {
            if (localTtl.isNegative() || redisTtl.toMillis() < 1 || nullTtl.isNegative()) {
                throw new IllegalArgumentException("Invalid cache duration");
            }
        }
    }
}
