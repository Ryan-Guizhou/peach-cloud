package com.peach.redisson.quickstart;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Redission 家族统一启动入口，涵盖分布式锁、防重复、延迟队列和 Bloom。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/10 00:00
 */
@SpringBootApplication(scanBasePackages = {"com.peach.redisson.quickstart", "com.peach.redission.bloomfilter.quickstart",
        "com.peach.redission.delayqueue.quickstart", "com.peach.redission.distributedlock.quickstart",
        "com.peach.redission.repeat.quickstart"})
public class PeachRedissonQuickstartApplication {

    public static void main(String[] args) {
        SpringApplication.run(PeachRedissonQuickstartApplication.class, args);
    }
}
