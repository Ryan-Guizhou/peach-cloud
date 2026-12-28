package com.peach.rocket.quickstart.example;

import com.peach.rocket.core.MqDelay;
import com.peach.rocket.core.MqPublisher;
import com.peach.rocket.core.MqSendOptions;
import com.peach.rocket.core.MqSendResult;
import com.peach.rocket.quickstart.event.OrderCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/**
 * 异步、延迟和单向发送；调用方必须观察异步返回值并理解无回执边界。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
@Service
@RequiredArgsConstructor
public class AdvancedPublishExample {

    private final MqPublisher publisher;

    /**
     * 使用稳定业务键和发送预算；Future 异常或失败结果均向调用方传播。
     *
     * @param event 订单事件
     * @return 发送完成结果；调用方需等待或注册错误处理
     */
    public CompletableFuture<MqSendResult> publishAsync(OrderCreatedEvent event) {
        return publisher.publishAsync(event, MqSendOptions.builder()
                .key("order-created:" + event.orderId()).timeoutMillis(3000L).build())
                .thenApply(result -> {
                    if (!result.isSuccess()) {
                        throw new IllegalStateException("Asynchronous order publishing failed");
                    }
                    return result;
                });
    }

    /**
     * 延迟走同步入口；实际支持的时长由 Broker 与当前适配实现共同决定。
     *
     * @param event 订单事件
     * @param delay 有限正延迟
     * @return Broker 发送结果，调用方检查成功状态
     */
    public MqSendResult publishDelay(OrderCreatedEvent event, Duration delay) {
        if (delay == null || delay.isNegative() || delay.isZero()) {
            throw new IllegalArgumentException("Order delay must be positive");
        }
        return publisher.publishDelay(event, MqDelay.duration(delay));
    }

    /**
     * 无回执发送只用于允许无确认的场景，方法返回不表示 Broker 已持久化。
     *
     * @param event 订单事件，不应用于不可丢失的结算通知
     */
    public void publishWithoutReceipt(OrderCreatedEvent event) {
        publisher.publishOneWay(event, MqSendOptions.builder()
                .key("order-created:" + event.orderId()).timeoutMillis(3000L).build());
    }

    /**
     * 使用独立事务消息链；须先开启事务处理器并部署数据库表。
     *
     * @param event 订单事件，不能与 Outbox 示例复用同一订单 ID
     * @param transactionKey 稳定的业务事务标识
     * @return 半消息与本地事务处理结果，仍可能需要后续回查
     */
    public MqSendResult publishTransaction(OrderCreatedEvent event, String transactionKey) {
        if (transactionKey == null || transactionKey.isBlank() || transactionKey.length() > 128) {
            throw new IllegalArgumentException("Transaction key must contain 1 to 128 characters");
        }
        return publisher.publishTransaction(event, transactionKey);
    }
}
