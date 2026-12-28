package com.peach.redission.delayqueue.quickstart;

import com.peach.redission.delayqueue.autoconfigure.DelayQueueProperties;
import com.peach.redission.delayqueue.core.ConsumerTask;
import com.peach.redission.delayqueue.core.RedisDelayQueue;
import com.peach.virtualthread.registry.VirtualExecutorRegistry;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.redisson.Redisson;
import org.redisson.api.RBlockingQueue;
import org.redisson.api.RScript;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.StringCodec;
import org.redisson.config.Config;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 用 GitHub Actions Redis 7.2 服务容器执行不可跳过的延迟队列 reliable Lua 集成验收。
 * 默认 Maven 全量验证不启动服务容器；只有专用 workflow 设置 RUN_REDIS_DELAYQUEUE_IT 才运行。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/10 00:00
 */
@EnabledIfEnvironmentVariable(named = "RUN_REDIS_DELAYQUEUE_IT", matches = "true")
class DelayQueueServerIntegrationTest {

    private static RedissonClient redisson;
    private static RedisDelayQueue queue;

    /**
     * 建立真实队列测试环境。
     */
    @BeforeAll
    static void setUp() {
        String host = System.getenv().getOrDefault("REDIS_IT_HOST", "127.0.0.1");
        String port = System.getenv().getOrDefault("REDIS_IT_PORT", "6379");
        Config config = new Config();
        config.useSingleServer().setAddress("redis://" + host + ":" + port).setTimeout(4000);
        redisson = Redisson.create(config);
        DelayQueueProperties properties = new DelayQueueProperties();
        properties.setEnabled(true);
        properties.setLease(Duration.ofSeconds(3));
        properties.setMaxAttempts(2);
        properties.setRetryInitial(Duration.ofMillis(1));
        properties.setRetryMax(Duration.ofMillis(10));
        queue = new RedisDelayQueue(redisson, properties);
    }

    /**
     * 关闭队列并清理测试数据。
     */
    @AfterAll
    static void tearDown() {
        if (queue != null) {
            queue.close();
        }
        if (redisson != null) {
            redisson.shutdown();
        }
    }

    /**
     * 验证原子入队且只有当前持有者可确认。
     */
    @Test
    void atomicallyEnqueuesOnceAndOnlyCurrentOwnerCanAcknowledge() {
        String topic = newTopic();
        assertThat(queue.offer(topic, "job-1", "original", Duration.ZERO)).isTrue();
        assertThat(queue.offer(topic, "job-1", "duplicate", Duration.ZERO)).isFalse();
        var claimed = queue.claim(topic);
        assertThat(claimed).hasSize(1);
        assertThat(claimed.get(0).payload()).isEqualTo("original");
        assertThat(queue.claim(topic)).isEmpty();
        assertThat(queue.acknowledge(topic, "job-1", claimed.get(0).fencingToken() + 1)).isFalse();
        assertThat(queue.acknowledge(topic, "job-1", claimed.get(0).fencingToken())).isTrue();
        assertThat(queue.offer(topic, "job-1", "again", Duration.ZERO)).isFalse();
        assertThat(queue.status(topic).completed()).isEqualTo(1);
    }

    /**
     * 验证重试转死信再重放保持标识。
     */
    @Test
    void retriesThenDeadLettersAndReplaysUsingStableId() throws InterruptedException {
        String topic = newTopic();
        assertThat(queue.offer(topic, "job-2", "retry-value", Duration.ZERO)).isTrue();
        var first = queue.claim(topic).get(0);
        assertThat(queue.fail(topic, first)).isEqualTo(RedisDelayQueue.FailureOutcome.RETRY_SCHEDULED);
        Thread.sleep(50);
        var second = queue.claim(topic).get(0);
        assertThat(second.attempts()).isEqualTo(2);
        assertThat(second.fencingToken()).isGreaterThan(first.fencingToken());
        assertThat(queue.fail(topic, second)).isEqualTo(RedisDelayQueue.FailureOutcome.DEAD_LETTER);
        assertThat(queue.deadLetterPayload(topic, "job-2")).isEqualTo("retry-value");
        assertThat(queue.status(topic).deadLetters()).isEqualTo(1);
        assertThat(queue.replayDeadLetter(topic, "job-2", Duration.ZERO)).isTrue();
        var replay = queue.claim(topic).get(0);
        assertThat(replay.payload()).isEqualTo("retry-value");
        assertThat(queue.acknowledge(topic, replay.id(), replay.fencingToken())).isTrue();
    }

    /**
     * 验证拒绝被重领任务的旧令牌。
     */
    @Test
    void reclaimRejectsTheStaleWorkerFencingToken() {
        String topic = newTopic();
        assertThat(queue.offer(topic, "job-3", "lease-value", Duration.ZERO)).isTrue();
        var first = queue.claim(topic).get(0);
        redisson.getScript(StringCodec.INSTANCE).eval(RScript.Mode.READ_WRITE,
                "return redis.call('ZADD', KEYS[1], 0, ARGV[1])",
                RScript.ReturnType.INTEGER,
                List.of("peach:dq2:{" + topic + "}:processing"), "job-3");
        assertThat(queue.reclaimExpired(topic)).isEqualTo(1);
        var next = queue.claim(topic).get(0);
        assertThat(next.fencingToken()).isGreaterThan(first.fencingToken());
        assertThat(queue.acknowledge(topic, first.id(), first.fencingToken())).isFalse();
        assertThat(queue.acknowledge(topic, next.id(), next.fencingToken())).isTrue();
    }

    /**
     * 验证轮询先调用业务再确认。
     */
    @Test
    void pollingExecutesBusinessCallbackThenAcknowledges() {
        String topic = newTopic();
        AtomicInteger calls = new AtomicInteger();
        ConsumerTask task = new ConsumerTask() {
            @Override
            public void execute(String content) {
                assertThat(content).isEqualTo("callback-body");
                calls.incrementAndGet();
            }

            @Override
            public String topic() {
                return topic;
            }
        };
        assertThat(queue.offer(topic, "job-4", "callback-body", Duration.ZERO)).isTrue();
        assertThat(queue.pollOnce(topic, task)).isEqualTo(1);
        assertThat(calls.get()).isEqualTo(1);
        assertThat(queue.status(topic).processing()).isZero();
        assertThat(queue.status(topic).completed()).isEqualTo(1);
    }


    /**
     * 验证原工作进程未确认退出后可重领。
     */
    @Test
    void independentWorkerCanReclaimAfterOwnerStopsWithoutAcknowledging() throws Exception {
        String topic = newTopic();
        Config firstConfig = new Config();
        firstConfig.useSingleServer().setAddress("redis://127.0.0.1:6379");
        Config secondConfig = new Config();
        secondConfig.useSingleServer().setAddress("redis://127.0.0.1:6379");

        RedissonClient firstClient = Redisson.create(firstConfig);
        RedissonClient secondClient = Redisson.create(secondConfig);
        DelayQueueProperties firstProperties = integrationProperties();
        DelayQueueProperties secondProperties = integrationProperties();
        try (RedisDelayQueue first = new RedisDelayQueue(firstClient, firstProperties);
             RedisDelayQueue second = new RedisDelayQueue(secondClient, secondProperties)) {
            assertThat(first.offer(topic, "recover-1", "unfinished-work", Duration.ZERO)).isTrue();
            RedisDelayQueue.ClaimedMessage abandoned = first.claim(topic).get(0);
            first.close(); // No ACK: simulate a worker stopping while the lease remains in Redis.

            Thread.sleep(3600);
            assertThat(second.reclaimExpired(topic)).isEqualTo(1);
            RedisDelayQueue.ClaimedMessage recovered = second.claim(topic).get(0);
            assertThat(recovered.id()).isEqualTo(abandoned.id());
            assertThat(recovered.fencingToken()).isGreaterThan(abandoned.fencingToken());
            assertThat(second.acknowledge(topic, abandoned.id(), abandoned.fencingToken())).isFalse();
            assertThat(second.acknowledge(topic, recovered.id(), recovered.fencingToken())).isTrue();
            assertThat(second.status(topic).completed()).isEqualTo(1);
            assertThat(second.status(topic).processing()).isZero();
        } finally {
            secondClient.shutdown();
            firstClient.shutdown();
        }
    }

    /**
     * 验证独立进程批量消费不丢失也不重复完成。
     */
    @Test
    void twoIndependentWorkersProcessBoundedBatchWithoutLostOrDuplicateCompletions() throws Exception {
        String topic = newTopic();
        final int messages = 64;
        Config firstConfig = new Config();
        firstConfig.useSingleServer().setAddress("redis://127.0.0.1:6379");
        Config secondConfig = new Config();
        secondConfig.useSingleServer().setAddress("redis://127.0.0.1:6379");
        RedissonClient firstClient = Redisson.create(firstConfig);
        RedissonClient secondClient = Redisson.create(secondConfig);
        ExecutorService threads = Executors.newFixedThreadPool(2);
        try (RedisDelayQueue first = new RedisDelayQueue(firstClient, integrationProperties());
             RedisDelayQueue second = new RedisDelayQueue(secondClient, integrationProperties())) {
            for (int i = 0; i < messages; i++) {
                assertThat(first.offer(topic, "job-" + i, "payload-" + i, Duration.ZERO)).isTrue();
                assertThat(first.offer(topic, "job-" + i, "duplicate", Duration.ZERO)).isFalse();
            }
            Set<String> processed = ConcurrentHashMap.newKeySet();
            AtomicInteger invocations = new AtomicInteger();
            ConsumerTask consumer = new ConsumerTask() {
                @Override
                public void execute(String content) {
                    invocations.incrementAndGet();
                    assertThat(processed.add(content)).as("Unexpected duplicate: " + content).isTrue();
                }
                @Override
                public String topic() {
                    return topic;
                }
            };
            CompletableFuture<Void> firstFuture = CompletableFuture.runAsync(() -> {
                for (int i = 0; i < 8; i++) {
                    first.pollOnce(topic, consumer);
                }
            }, threads);
            CompletableFuture<Void> secondFuture = CompletableFuture.runAsync(() -> {
                for (int i = 0; i < 8; i++) {
                    second.pollOnce(topic, consumer);
                }
            }, threads);
            CompletableFuture.allOf(firstFuture, secondFuture).get(25, TimeUnit.SECONDS);
            assertThat(processed).hasSize(messages);
            assertThat(invocations.get()).isEqualTo(messages);
            assertThat(second.status(topic).scheduled()).isZero();
            assertThat(second.status(topic).processing()).isZero();
            assertThat(second.status(topic).completed()).isEqualTo(messages);
        } finally {
            threads.shutdownNow();
            secondClient.shutdown();
            firstClient.shutdown();
        }
    }

    /**
     * 验证强制终止进程后任务仍能重领。
     */
    @Test
    void forciblyKilledIndependentJvmLeavesMessageReclaimableByAnotherWorker() throws Exception {
        String topic = newTopic();
        String id = "process-crash-1";
        String payload = "worker-must-recover";
        Path marker = Files.createTempFile("peach-dq-kill-marker-", ".txt");
        Path childOutput = Files.createTempFile("peach-dq-kill-output-", ".txt");
        Process child = null;
        RedissonClient newOwnerClient = null;

        try {
            assertThat(queue.offer(topic, id, payload, Duration.ZERO)).isTrue();
            String executable = Path.of(System.getProperty("java.home"), "bin", "java").toString();
            String classPath = System.getProperty("java.class.path");
            assertThat(classPath).as("Test runner must expose a runnable child JVM classpath").isNotBlank();
            ProcessBuilder builder = new ProcessBuilder(
                    executable, "-cp", classPath,
                    "com.peach.redission.delayqueue.quickstart.DelayQueueCrashWorker",
                    topic, marker.toString());
            builder.redirectErrorStream(true);
            builder.redirectOutput(childOutput.toFile());
            child = builder.start();

            boolean claimed = false;
            for (int attempt = 0; attempt < 120; attempt++) {
                if (Files.size(marker) > 0) {
                    claimed = true;
                    break;
                }
                if (!child.isAlive()) {
                    break;
                }
                Thread.sleep(100);
            }
            assertThat(claimed)
                    .as("Independent worker must claim before kill; child output: "
                            + Files.readString(childOutput, StandardCharsets.UTF_8))
                    .isTrue();

            String[] fields = Files.readString(marker, StandardCharsets.UTF_8).trim().split("\\|", -1);
            assertThat(fields).hasSize(3);
            assertThat(fields[0]).isEqualTo(id);
            assertThat(fields[2]).isEqualTo(payload);
            long staleToken = Long.parseLong(fields[1]);
            assertThat(queue.status(topic).processing()).isEqualTo(1L);

            child.destroyForcibly(); // Real subprocess kill: no ACK and no graceful queue.close().
            assertThat(child.waitFor(10, TimeUnit.SECONDS)).isTrue();
            assertThat(child.isAlive()).isFalse();

            Config recoveredConfig = new Config();
            recoveredConfig.useSingleServer().setAddress("redis://127.0.0.1:6379");
            newOwnerClient = Redisson.create(recoveredConfig);
            try (RedisDelayQueue recovered = new RedisDelayQueue(newOwnerClient, integrationProperties())) {
                // Claims have a three-second lease; a fresh owner may reclaim after expiry.
                Thread.sleep(3600);
                assertThat(recovered.reclaimExpired(topic)).isEqualTo(1L);
                List<RedisDelayQueue.ClaimedMessage> messages = recovered.claim(topic);
                assertThat(messages).hasSize(1);
                RedisDelayQueue.ClaimedMessage message = messages.get(0);
                assertThat(message.id()).isEqualTo(id);
                assertThat(message.payload()).isEqualTo(payload);
                assertThat(message.fencingToken()).isGreaterThan(staleToken);
                assertThat(recovered.acknowledge(topic, id, staleToken)).isFalse();
                assertThat(recovered.acknowledge(topic, id, message.fencingToken())).isTrue();
                assertThat(recovered.status(topic).processing()).isZero();
                assertThat(recovered.status(topic).scheduled()).isZero();
                assertThat(recovered.status(topic).completed()).isEqualTo(1L);
            }
        } finally {
            if (child != null && child.isAlive()) {
                child.destroyForcibly();
                child.waitFor(10, TimeUnit.SECONDS);
            }
            if (newOwnerClient != null) {
                newOwnerClient.shutdown();
            }
            Files.deleteIfExists(marker);
            Files.deleteIfExists(childOutput);
        }
    }

    /**
     * 验证调度器并行回调不超额领取。
     */
    @Test
    void scheduledDispatcherRunsCallbacksConcurrentlyWithoutOverclaiming() throws Exception {
        String topic = newTopic();
        DelayQueueProperties settings = integrationProperties();
        settings.setWorkerCount(2);
        settings.setBatchSize(8);
        settings.setPollInterval(Duration.ofMillis(25));
        settings.setLease(Duration.ofSeconds(10));
        CountDownLatch started = new CountDownLatch(2);
        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger inFlight = new AtomicInteger();
        AtomicInteger peak = new AtomicInteger();

        VirtualExecutorRegistry managedWorkers = mock(VirtualExecutorRegistry.class);
        when(managedWorkers.groupNames()).thenReturn(Set.of(RedisDelayQueue.WORKER_GROUP));
        doAnswer(invocation -> {
            Runnable callback = invocation.getArgument(1);
            Thread.ofVirtual().start(callback);
            return null;
        }).when(managedWorkers).execute(eq(RedisDelayQueue.WORKER_GROUP), any(Runnable.class));
        try (RedisDelayQueue concurrent = new RedisDelayQueue(redisson, settings, managedWorkers)) {
            ConsumerTask task = new ConsumerTask() {
                @Override
                public void execute(String payload) {
                    int running = inFlight.incrementAndGet();
                    peak.accumulateAndGet(running, Math::max);
                    started.countDown();
                    try {
                        if (!release.await(10, TimeUnit.SECONDS)) {
                            throw new IllegalStateException("Concurrent execution gate timed out");
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException("Concurrent worker interrupted", e);
                    } finally {
                        inFlight.decrementAndGet();
                    }
                }
                @Override
                public String topic() {
                    return topic;
                }
            };
            assertThat(concurrent.offer(topic, "parallel-1", "a", Duration.ZERO)).isTrue();
            assertThat(concurrent.offer(topic, "parallel-2", "b", Duration.ZERO)).isTrue();
            concurrent.start(topic, task);
            try {
                assertThat(started.await(8, TimeUnit.SECONDS)).isTrue();
                assertThat(peak.get()).isEqualTo(2);
                assertThat(concurrent.status(topic).processing()).isEqualTo(2);
            } finally {
                release.countDown();
            }
            for (int i = 0; i < 50 && concurrent.status(topic).completed() < 2; i++) {
                Thread.sleep(100);
            }
            assertThat(concurrent.status(topic).completed()).isEqualTo(2);
            assertThat(concurrent.status(topic).processing()).isZero();
        }

        String legacyTopic = newTopic();
        RBlockingQueue<String> legacy = redisson.getBlockingQueue(legacyTopic);
        legacy.add("unmigrated-message");
        try {
            RedisDelayQueue.LegacyQueueBacklog backlog = queue.legacyBacklog(legacyTopic);
            assertThat(backlog.ready()).isEqualTo(1L);
            assertThat(backlog.drained()).isFalse();
            assertThatThrownBy(() -> queue.assertLegacyDrained(legacyTopic))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("not drained");
            assertThatThrownBy(() -> queue.offer(legacyTopic, "blocked", "new-message", Duration.ZERO))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("not drained");
            assertThatThrownBy(() -> queue.claim(legacyTopic))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("not drained");
            ConsumerTask blockedTask = new ConsumerTask() {
                @Override
                public void execute(String payload) {
                    throw new AssertionError("Legacy queue must block subscription");
                }

                @Override
                public String topic() {
                    return legacyTopic;
                }
            };
            assertThatThrownBy(() -> queue.start(legacyTopic, blockedTask))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("not drained");
        } finally {
            legacy.poll();
        }
        queue.assertLegacyDrained(legacyTopic);
        assertThat(queue.legacyBacklog(legacyTopic).drained()).isTrue();
        assertThat(queue.offer(legacyTopic, "accepted", "new-message", Duration.ZERO)).isTrue();
        assertThat(queue.cancelScheduled(legacyTopic, "accepted")).isTrue();
    }

    /**
     * 构造多进程队列集成配置。
     *
     * @return 集成测试配置
     */
    private static DelayQueueProperties integrationProperties() {
        DelayQueueProperties properties = new DelayQueueProperties();
        properties.setEnabled(true);
        properties.setLease(Duration.ofSeconds(3));
        properties.setBatchSize(16);
        properties.setMaxAttempts(2);
        properties.setRetryInitial(Duration.ofMillis(1));
        properties.setRetryMax(Duration.ofMillis(10));
        return properties;
    }

    private static String newTopic() {
        return "dq-it-" + UUID.randomUUID().toString().replace("-", "");
    }
}
