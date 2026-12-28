package com.peach.redission.delayqueue.quickstart;

import com.peach.redission.delayqueue.autoconfigure.DelayQueueProperties;
import com.peach.redission.delayqueue.core.RedisDelayQueue;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

/**
 * 测试专用的独立 JVM Worker：认领消息、写入就绪标记后等待父进程强制终止。
 *
 * 不在应用生产组件内注册，也不执行消息 ACK 或优雅退出；
 * 仅允许独立 GitHub Actions Redis 7.2 服务容器使用。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/10 00:00
 */
public final class DelayQueueCrashWorker {

    private DelayQueueCrashWorker() {
    }

    /**
     * 启动用于模拟进程中断的队列工作进程。
     *
     * @param args 调用参数
     */
    public static void main(String[] args) throws Exception {
        if (args.length != 2 || !"true".equals(System.getenv("RUN_REDIS_DELAYQUEUE_IT"))) {
            throw new IllegalArgumentException("Crash worker is restricted to opt-in Redis CI");
        }
        String topic = args[0];
        Path marker = Path.of(args[1]);

        Config config = new Config();
        config.useSingleServer().setAddress("redis://127.0.0.1:6379");
        RedissonClient client = Redisson.create(config);
        DelayQueueProperties properties = new DelayQueueProperties();
        properties.setEnabled(true);
        properties.setLease(Duration.ofSeconds(3));
        properties.setMaxAttempts(2);
        properties.setRetryInitial(Duration.ofMillis(1));
        properties.setRetryMax(Duration.ofMillis(10));

        try (RedisDelayQueue queue = new RedisDelayQueue(client, properties)) {
            var messages = queue.claim(topic);
            if (messages.size() != 1) {
                throw new IllegalStateException("Expected one claim in independent crash worker");
            }
            RedisDelayQueue.ClaimedMessage item = messages.get(0);
            Files.writeString(marker, item.id() + "|" + item.fencingToken() + "|" + item.payload(),
                    StandardCharsets.UTF_8);
            Thread.sleep(Duration.ofMinutes(2));
            throw new IllegalStateException("Crash worker was not killed by test parent");
        } finally {
            // In the intended test path, SIGKILL prevents any graceful cleanup.
            client.shutdown();
        }
    }
}
