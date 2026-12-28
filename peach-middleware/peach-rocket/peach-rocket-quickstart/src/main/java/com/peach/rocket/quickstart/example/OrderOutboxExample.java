package com.peach.rocket.quickstart.example;

import com.peach.rocket.core.MqSendOptions;
import com.peach.rocket.outbox.MqOutboxPublisher;
import com.peach.rocket.quickstart.event.OrderCreatedEvent;
import com.peach.rocket.quickstart.dao.OrderDemoDao;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

/**
 * 同一数据源事务内写入演示订单和 Outbox；需要预先部署演示表及 Rocket JDBC 表。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "quickstart.rocket.outbox.enabled", havingValue = "true")
public class OrderOutboxExample {

    private final OrderDemoDao orderDao;
    private final MqOutboxPublisher outbox;

    /**
     * 必须经 Spring 代理调用；重复订单由数据库主键拒绝，失败回滚两次写入。
     *
     * @param event 待持久化订单事件
     * @return Outbox 消息标识；不是 Broker 接收确认
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public String createOrder(OrderCreatedEvent event) {
        orderDao.insertOrder(event.orderId(), event.amount());
        return outbox.publish(event, MqSendOptions.builder()
                .key("order-created:" + event.orderId()).build());
    }
}
