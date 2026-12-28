package com.peach.redis.quickstart;

import com.peach.redis.tool.quickstart.config.RedisToolDemoProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Redis 家族统一启动入口，涵盖 Tool、多级缓存和 Stream。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/10 00:00
 */
@SpringBootApplication(scanBasePackages = {"com.peach.redis.quickstart", "com.peach.redis.tool.quickstart",
        "com.peach.redis.multicache.quickstart", "com.peach.redis.stream.quickstart"})
@EnableConfigurationProperties(RedisToolDemoProperties.class)
public class PeachRedisQuickstartApplication {

    public static void main(String[] args) {
        SpringApplication.run(PeachRedisQuickstartApplication.class, args);
    }
}
