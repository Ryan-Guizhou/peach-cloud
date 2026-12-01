package com.peach.rocket.quickstart.runner;

import com.peach.rocket.core.MqSendResult;
import com.peach.rocket.quickstart.example.OrderPublishConsumeExample;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Indexed;

/**
 * 启动后发布示例订单并报告当前消费计数，不等待异步消费完成。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 19:00
 */
@Slf4j
@Indexed
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "quickstart.rocket.demo", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RocketDemoRunner implements ApplicationRunner {

    private final OrderPublishConsumeExample publishConsumeExample;

    @Override
    public void run(ApplicationArguments args) {
        long orderId = System.currentTimeMillis();
        log.info("=== order publish-consume demo ===");
        MqSendResult result = publishConsumeExample.publishCreated(orderId);
        log.info("publish-consume success={}, consumed={}",
                result.isSuccess(), publishConsumeExample.consumedCreated().size());
        log.info("rocket demo finished");
    }
}
