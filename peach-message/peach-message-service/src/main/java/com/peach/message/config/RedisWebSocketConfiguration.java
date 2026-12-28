package com.peach.message.config;

import com.peach.message.common.MessageConst;
import com.peach.message.websocket.RedisWebSocketSubscriber;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * WebSocket Redis配置。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/23 14:45
 */
@Configuration
public class RedisWebSocketConfiguration {

    /**
     * 装配跨实例推送的 Redis 消息监听容器。
     *
     * @param connectionFactory 连接工厂
     * @param subscriber 订阅者
     * @return 消息监听容器
     */
    @Bean(destroyMethod = "destroy")
    public RedisMessageListenerContainer webSocketRedisMessageListenerContainer(RedisConnectionFactory connectionFactory,
                                                                                RedisWebSocketSubscriber subscriber) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.setTopicSerializer(new StringRedisSerializer());
        container.addMessageListener(subscriber, new ChannelTopic(MessageConst.WEBSOCKET_REDIS_TOPIC));
        return container;
    }
}
