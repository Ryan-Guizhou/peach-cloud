package com.peach.rocket.idempotent;

import com.peach.rocket.core.MqConsumeContext;
import com.peach.rocket.core.MqMessageEnvelope;
import com.peach.rocket.exception.MqException;
import org.springframework.util.StringUtils;

/**
 * 使用消息信封中的稳定事件 ID 生成消费幂等键。
 *
 * 不再回退到 Broker 投递 ID 或业务查询 Key，确保重试时获得相同的幂等标识。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/13 00:00
 */
public class DefaultMqIdempotentKeyResolver implements MqIdempotentKeyResolver {

    @Override
    public String resolve(MqMessageEnvelope<?> envelope, MqConsumeContext context) {
        if (envelope == null || !StringUtils.hasText(envelope.messageId())) {
            throw new MqException("MQ stable event ID is required");
        }
        return "event:" + envelope.messageId();
    }
}
