package com.peach.redission.delayqueue.quickstart.consumer;

import com.peach.redission.delayqueue.core.ConsumerTask;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 订单超时延迟队列消费者：实现 {@link ConsumerTask}。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 18:05
 */
@Slf4j
@Component
public class OrderTimeoutConsumerTask implements ConsumerTask {

    /**
     * 示例发布和订阅的主题。
     */
    public static final String TOPIC = "order-timeout";

    private final AtomicReference<CountDownLatch> latchRef = new AtomicReference<>(new CountDownLatch(0));
    private final AtomicReference<String> expectContains = new AtomicReference<>();
    private final AtomicReference<String> lastContent = new AtomicReference<>();
    private final List<String> received = new CopyOnWriteArrayList<>();

    @Override
    public void execute(String content) {
        lastContent.set(content);
        received.add(content);
        log.info("order-timeout consumed, content={}", content);
        countDownIfCorrelated(content);
    }

    /**
     * 消费与测试等待解耦：每条消息都处理，latch 只等待关联内容。
     */
    private void countDownIfCorrelated(String content) {
        String filter = expectContains.get();
        if (filter != null && (content == null || !content.contains(filter))) {
            return;
        }
        CountDownLatch latch = latchRef.get();
        if (latch != null) {
            latch.countDown();
        }
    }

    @Override
    public String topic() {
        return TOPIC;
    }

    /**
     * 重置超时任务回调的预期状态。
     *
     * @param expected 预期值
     * @param contentContains 待匹配的内容
     */
    public void resetForExpect(int expected, String contentContains) {
        lastContent.set(null);
        received.clear();
        expectContains.set(contentContains);
        latchRef.set(new CountDownLatch(Math.max(expected, 0)));
    }

    public boolean await(long timeout, TimeUnit unit) throws InterruptedException {
        CountDownLatch latch = latchRef.get();
        return latch != null && latch.await(timeout, unit);
    }

    public String getLastContent() {
        return lastContent.get();
    }

    public List<String> getReceived() {
        return new ArrayList<>(received);
    }
}
