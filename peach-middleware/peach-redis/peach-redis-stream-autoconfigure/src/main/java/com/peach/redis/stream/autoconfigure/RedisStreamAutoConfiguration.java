package com.peach.redis.stream.autoconfigure;

import com.peach.redis.stream.MessageConsumer;
import com.peach.redis.stream.RedisStreamHandler;
import com.peach.redis.stream.RedisStreamLinstener;
import com.peach.redis.stream.RedisStreamPushHandler;
import com.peach.redis.stream.RedisStreamPendingRecovery;
import com.peach.redis.stream.constant.RedisStreamContant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.DependsOn;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.ObjectRecord;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.stream.StreamMessageListenerContainer;

import java.time.Duration;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.UUID;

/**
 * 装配 Redis Stream 消费组、监听容器及待确认消息恢复任务。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/18 16:12
 */
@Slf4j
@AutoConfiguration
@AutoConfigureAfter(name = "com.peach.redis.autoconfigure.PeachRedisAutoConfiguration")
@EnableConfigurationProperties({RedisStreamProperties.class, RedisStreamRecoveryProperties.class})
@ConditionalOnProperty(prefix = RedisStreamContant.REDIS_STREAM_PREFIX, value = "enable", havingValue = "true")
public class RedisStreamAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(RedisStreamPushHandler.class)
    public RedisStreamPushHandler redisStreamPushHandler(StringRedisTemplate stringRedisTemplate, RedisStreamProperties redisStreamProperties){
        return new RedisStreamPushHandler(redisStreamProperties,stringRedisTemplate);
    }


    @Bean
    @ConditionalOnMissingBean(RedisStreamHandler.class)
    public RedisStreamHandler redisStreamHandler(StringRedisTemplate stringRedisTemplate, RedisStreamPushHandler redisStreamPushHandler){
        return new RedisStreamHandler(redisStreamPushHandler,stringRedisTemplate);
    }

    /**
     * 按消费模式绑定监听器。组消费从上次交付位置继续，广播消费从流起点读取。
     *
     * @return 已启动的监听容器，由 Spring 在释放消费线程池前停止
     */
    @Bean(name = "streamMessageListenerContainer", destroyMethod = "stop")
    @ConditionalOnBean(MessageConsumer.class)
    @ConditionalOnMissingBean(name = "streamMessageListenerContainer")
    public StreamMessageListenerContainer<String, ObjectRecord<String, String>> streamMessageListenerContainer(
            RedisConnectionFactory redisConnectionFactory,
            RedisStreamProperties redisStreamProperties,
            RedisStreamHandler redisStreamHandler,
            MessageConsumer messageConsumer,
            StringRedisTemplate stringRedisTemplate,
            @Qualifier("redisStreamExecutor") ThreadPoolExecutor executor) {
        StreamMessageListenerContainer.StreamMessageListenerContainerOptions<String, ObjectRecord<String, String>>
                options = StreamMessageListenerContainer.StreamMessageListenerContainerOptions.builder()
                .pollTimeout(Duration.ofSeconds(5))
                .batchSize(10)
                .targetType(String.class)
                .errorHandler(t -> log.error("Redis Stream polling or message handling failed", t))
                .executor(executor)
                .build();

        StreamMessageListenerContainer<String, ObjectRecord<String, String>> container = StreamMessageListenerContainer.create(redisConnectionFactory, options);
        checkConsumerType(redisStreamProperties.getConsumerType());
        if (RedisStreamContant.GROUP.equals(redisStreamProperties.getConsumerType())) {
            redisStreamHandler.streamBindingGroup(redisStreamProperties.getStreamName(), redisStreamProperties.getConsumerGroup());
            String consumerInstance = redisStreamProperties.getConsumerName() + "-"
                    + UUID.randomUUID().toString().substring(0, 8);
            RedisStreamLinstener listener = new RedisStreamLinstener(
                    messageConsumer, stringRedisTemplate, redisStreamProperties.getConsumerGroup());
            container.receive(
                    Consumer.from(redisStreamProperties.getConsumerGroup(), consumerInstance),
                    StreamOffset.create(redisStreamProperties.getStreamName(), ReadOffset.lastConsumed()),
                    listener);
        } else {
            container.receive(StreamOffset.fromStart(redisStreamProperties.getStreamName()),
                    new RedisStreamLinstener(messageConsumer));
        }
        container.start();
        return container;
    }

    /**
     * 超时 Pending 认领属于可选可靠消费能力，依赖 group 已创建和业务消费端存在。
     * 不影响原有 Redis Stream / broadcast 使用方的启动。
     */
    @Bean(initMethod = "start", destroyMethod = "stop")
    @DependsOn("streamMessageListenerContainer")
    @ConditionalOnBean(MessageConsumer.class)
    @ConditionalOnMissingBean(RedisStreamPendingRecovery.class)
    @ConditionalOnProperty(prefix = "peach.redis.stream.recovery", name = "enabled", havingValue = "true")
    public RedisStreamPendingRecovery redisStreamPendingRecovery(StringRedisTemplate stringRedisTemplate,
                                                                RedisStreamProperties streamProperties,
                                                                RedisStreamRecoveryProperties recoveryProperties,
                                                                MessageConsumer messageConsumer) {
        if (!RedisStreamContant.GROUP.equals(streamProperties.getConsumerType())) {
            throw new IllegalArgumentException("Redis Stream Pending recovery requires consumer-type=group");
        }
        return new RedisStreamPendingRecovery(stringRedisTemplate, streamProperties, recoveryProperties, messageConsumer);
    }

    // 仅回收默认线程池，调用方自行声明的同名线程池保留原有生命周期。
    @Bean(name = "redisStreamExecutor", destroyMethod = "")
    @ConditionalOnMissingBean(name = "redisStreamExecutor")
    public ThreadPoolExecutor redisStreamExecutor() {
        return new StreamExecutor(Runtime.getRuntime().availableProcessors(), new AtomicInteger(1));
    }

    /**
     * 监听容器停止后等待正在进行的阻塞读取返回，再释放连接资源。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/27 23:25
     */
    private static final class StreamExecutor extends ThreadPoolExecutor implements DisposableBean {

        private StreamExecutor(int cores, AtomicInteger sequence) {
            super(cores, 2 * cores, 30, TimeUnit.SECONDS, new ArrayBlockingQueue<>(100),
                    task -> new Thread(task, "thread-consumer-stream-task-" + sequence.getAndIncrement()));
        }

        @Override
        public void destroy() {
            shutdown();
            try {
                // 留出一次完整的五秒阻塞读取及调度余量，不强制中断正在处理的业务消息。
                if (!awaitTermination(7, TimeUnit.SECONDS)) {
                    log.warn("Redis Stream executor is still draining, active={}, queued={}",
                            getActiveCount(), getQueue().size());
                }
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                log.warn("Redis Stream shutdown wait interrupted");
            }
        }
    }

    /**
     * 拒绝未知消费模式，防止配置拼写错误导致组消费意外退回广播模式。
     */
    private void checkConsumerType(String consumerType) {
        if ((!RedisStreamContant.GROUP.equals(consumerType)) && (!RedisStreamContant.BROADCAST.equals(consumerType))) {
            throw new IllegalStateException("checkConsumerType error");
        }
    }
}
