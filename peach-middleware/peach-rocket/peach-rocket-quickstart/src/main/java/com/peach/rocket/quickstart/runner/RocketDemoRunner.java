package com.peach.rocket.quickstart.runner;

import com.peach.rocket.core.MqSendResult;
import com.peach.rocket.quickstart.example.OrderPublishConsumeExample;
import com.peach.rocket.quickstart.example.OrderOrderlyPublishExample;
import com.peach.rocket.quickstart.example.AdvancedPublishExample;
import com.peach.rocket.quickstart.example.OrderOutboxExample;
import com.peach.rocket.quickstart.example.OrderTransactionHandler;
import com.peach.rocket.quickstart.event.OrderCreatedEvent;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.ExecutionException;
import java.util.function.BooleanSupplier;

/**
 * 按配置执行一种真实消息场景，有回执发送检查结果，并有界等待本机示例消费者。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 19:00
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "quickstart.rocket.demo", name = "enabled", havingValue = "true", matchIfMissing = false)
public class RocketDemoRunner implements ApplicationRunner {

    private final OrderPublishConsumeExample publishConsumeExample;
    private final OrderOrderlyPublishExample orderlyExample;
    private final AdvancedPublishExample advanced;
    private final ObjectProvider<OrderOutboxExample> outbox;
    private final ObjectProvider<OrderTransactionHandler> transactions;
    private final String scenario;
    private final long orderId;
    private final int awaitSeconds;
    private final int delaySeconds;

    /**
     * 为订单示例注入发布与消费依赖。
     *
     * @param publishConsumeExample 发布消费示例
     * @param orderlyExample 顺序发送示例
     * @param advanced 高级发送示例
     * @param outbox 待发事件示例
     * @param transactions 事务示例
     * @param scenario 演示场景
     * @param orderId 订单标识
     * @param awaitSeconds 等待秒数
     * @param delaySeconds 延迟秒数
     */
    public RocketDemoRunner(OrderPublishConsumeExample publishConsumeExample,
                           OrderOrderlyPublishExample orderlyExample, AdvancedPublishExample advanced,
                           ObjectProvider<OrderOutboxExample> outbox,
                           ObjectProvider<OrderTransactionHandler> transactions,
                           @Value("${quickstart.rocket.demo.scenario:sync}") String scenario,
                           @Value("${quickstart.rocket.demo.order-id}") long orderId,
                           @Value("${quickstart.rocket.demo.await-seconds:30}") int awaitSeconds,
                           @Value("${quickstart.rocket.demo.delay-seconds:5}") int delaySeconds) {
        this.publishConsumeExample = publishConsumeExample;
        this.orderlyExample = orderlyExample;
        this.advanced = advanced;
        this.outbox = outbox;
        this.transactions = transactions;
        this.scenario = scenario;
        this.orderId = orderId;
        this.awaitSeconds = awaitSeconds;
        this.delaySeconds = delaySeconds;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (orderId <= 0 || awaitSeconds < 1 || awaitSeconds > 300) {
            throw new IllegalArgumentException("Order id must be positive and await budget must be 1 to 300 seconds");
        }
        OrderCreatedEvent event = new OrderCreatedEvent(orderId, new BigDecimal("99.90"),
                LocalDateTime.now(ZoneId.systemDefault()));
        switch (scenario) {
            case "sync" -> requireSuccess(publishConsumeExample.publishCreated(orderId));
            case "async" -> requireSuccess(awaitReceipt(advanced.publishAsync(event)));
            case "delay" -> {
                if (delaySeconds < 1 || delaySeconds >= awaitSeconds) {
                    throw new IllegalArgumentException("Delay must be positive and shorter than the consumption wait budget");
                }
                requireSuccess(advanced.publishDelay(event, Duration.ofSeconds(delaySeconds)));
            }
            case "orderly" -> requireSuccess(orderlyExample.publishPaidOrderly(orderId));
            case "oneway" -> {
                advanced.publishWithoutReceipt(event);
                log.info("One-way message submitted without a Broker receipt");
                return;
            }
            case "outbox" -> {
                OrderOutboxExample example = outbox.getIfAvailable();
                if (example == null) {
                    throw new IllegalStateException("Enable the JDBC Outbox example before selecting outbox");
                }
                String id = example.createOrder(event);
                log.info("Order and Outbox committed, outboxId={}; Broker delivery is asynchronous", id);
                return;
            }
            case "transaction" -> {
                if (transactions.getIfAvailable() == null) {
                    throw new IllegalStateException("Enable the transaction handler and producer before selecting transaction");
                }
                requireSuccess(advanced.publishTransaction(event, "quickstart-order:" + orderId));
            }
            default -> throw new IllegalArgumentException("Unknown Rocket scenario: " + scenario);
        }
        awaitConsumption(() -> "orderly".equals(scenario)
                ? orderlyExample.consumedPaid().stream().anyMatch(item -> item.orderId() == orderId)
                : publishConsumeExample.consumedCreated().stream().anyMatch(item -> item.orderId() == orderId));
        log.info("Rocket scenario completed, scenario={}, orderId={}", scenario, orderId);
    }

    /**
     * 等待异步消息回执。
     *
     * @param future 异步任务句柄
     * @return 异步发送结果
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    private MqSendResult awaitReceipt(CompletableFuture<MqSendResult> future) {
        try {
            return future.get(awaitSeconds, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            future.cancel(true);
            throw new IllegalStateException("Interrupted while awaiting publish receipt", ex);
        } catch (TimeoutException ex) {
            future.cancel(true);
            throw new IllegalStateException("Publish receipt timed out; delivery must be reconciled", ex);
        } catch (ExecutionException ex) {
            throw new IllegalStateException("Asynchronous publishing failed", ex.getCause());
        }
    }

    /**
     * 等待示例消费完成。
     *
     * @param consumed 消费结果
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    private void awaitConsumption(BooleanSupplier consumed) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(awaitSeconds);
        while (!consumed.getAsBoolean()) {
            if (System.nanoTime() >= deadline) {
                throw new IllegalStateException("Consumption was not observed within the configured budget");
            }
            try {
                Thread.sleep(50L);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while awaiting consumption", ex);
            }
        }
    }

    /**
     * 核对消息投递结果是否成功。
     *
     * @param result 执行结果
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    private void requireSuccess(MqSendResult result) {
        if (result == null || !result.isSuccess()) {
            throw new IllegalStateException("Broker did not acknowledge publishing");
        }
    }
}
