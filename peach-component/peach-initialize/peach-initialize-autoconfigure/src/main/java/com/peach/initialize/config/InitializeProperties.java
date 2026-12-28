package com.peach.initialize.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 绑定启动期慢任务阈值及可选任务开关。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/28 10:54
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "peach.initialize", ignoreUnknownFields = false)
public class InitializeProperties {

    private boolean enabled = true;
    private Duration slowTaskThreshold = Duration.ofSeconds(3);
    private Map<String, Task> tasks = new LinkedHashMap<>();

    /**
     * 只允许覆盖可选任务的启动开关。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/28 10:54
     */
    @Getter
    @Setter
    public static class Task {
        private Boolean enabled;
    }
}
