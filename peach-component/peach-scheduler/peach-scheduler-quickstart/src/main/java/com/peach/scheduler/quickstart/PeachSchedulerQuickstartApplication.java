package com.peach.scheduler.quickstart;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Peach Scheduler Quickstart 启动入口。
 *
 * <p>连接真实控制面与 RocketMQ，Claim 与结果上报复用现有执行链；内存桩仅在测试源码中。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 19:00
 */
@SpringBootApplication
public class PeachSchedulerQuickstartApplication {

    public static void main(String[] args) {
        SpringApplication.run(PeachSchedulerQuickstartApplication.class, args);
    }
}
