package com.peach.rocket.quickstart.example;

import com.peach.rocket.annotation.MqTransaction;
import com.peach.rocket.core.MqLocalTransactionState;
import com.peach.rocket.core.MqTransactionHandler;
import com.peach.rocket.quickstart.event.OrderCreatedEvent;
import com.peach.rocket.quickstart.dao.OrderDemoDao;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

/**
 * 将订单和回查账本写入同一数据库事务；Broker 回查只读取持久化结果。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
@Component
@RequiredArgsConstructor
@MqTransaction(topic = "order", tag = "created")
@ConditionalOnProperty(name = "quickstart.rocket.transaction.enabled", havingValue = "true")
public class OrderTransactionHandler implements MqTransactionHandler<OrderCreatedEvent> {

    private final OrderDemoDao orderDao;

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public MqLocalTransactionState executeLocalTransaction(OrderCreatedEvent message, String transactionKey) {
        if (orderDao.isCommitted(transactionKey, message.orderId())) {
            return MqLocalTransactionState.COMMIT;
        }
        orderDao.insertOrder(message.orderId(), message.amount());
        orderDao.insertTransaction(transactionKey, message.orderId());
        return MqLocalTransactionState.COMMIT;
    }

    @Override
    public MqLocalTransactionState checkLocalTransaction(OrderCreatedEvent message, String transactionKey) {
        return orderDao.isCommitted(transactionKey, message.orderId())
                ? MqLocalTransactionState.COMMIT : MqLocalTransactionState.UNKNOWN;
    }
}
