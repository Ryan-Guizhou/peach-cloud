package com.peach.rocket.codec;

import com.fasterxml.jackson.core.StreamReadConstraints;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.rocket.autoconfigure.PeachRocketProperties;
import com.peach.rocket.core.MqMessageEnvelope;
import com.peach.rocket.exception.MqException;
import com.peach.rocket.producer.MqProducerMessageGuard;

/**
 * MQ 独立 JSON 解析器及信封预算；不修改应用共享 ObjectMapper。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/13 15:00
 */
final class MqCodecSupport {
    private MqCodecSupport() { }

    /**
     * 构造消息序列化使用的映射器。
     *
     * @param source 数据来源
     * @param properties 组件配置
     * @return 消息对象映射器
     */
    static ObjectMapper mapper(ObjectMapper source, PeachRocketProperties properties) {
        ObjectMapper safe = source.copy().deactivateDefaultTyping();
        safe.getFactory().setStreamReadConstraints(StreamReadConstraints.builder()
                .maxNestingDepth(properties.getProtocol().getMaxDepth())
                .maxStringLength(properties.getProtocol().getMaxStringLength())
                .maxNumberLength(properties.getProtocol().getMaxNumberLength()).build());
        return safe;
    }

    /**
     * 提取消息正文数据。
     *
     * @param body 消息体
     * @param properties 组件配置
     */
    static void body(byte[] body, PeachRocketProperties properties) {
        if (body == null || body.length == 0 || body.length > properties.getProducer().getMaxPayloadBytes()) {
            throw new MqException("Invalid MQ encoded payload size");
        }
    }

    /**
     * 构建携带路由信息的消息信封。
     *
     * @param envelope 消息信封
     * @param body 消息体
     * @param properties 组件配置
     */
    static void envelope(MqMessageEnvelope<?> envelope, byte[] body, PeachRocketProperties properties) {
        if (envelope == null || envelope.version() < 1) {
            throw new MqException("Invalid MQ envelope version");
        }
        text(envelope.messageId(), 64, true);
        text(envelope.topic(), 128, true);
        text(envelope.tag(), 128, false);
        text(envelope.key(), 128, false);
        text(envelope.payloadType(), 256, true);
        text(envelope.producerApp(), 128, false);
        MqProducerMessageGuard.validate(body, envelope.headers(), envelope.key(), properties.getProducer());
    }

    /**
     * 将编码内容转换为消息文本。
     *
     * @param value 待处理的值
     * @param length 长度限制
     * @param required 是否必需
     */
    private static void text(String value, int length, boolean required) {
        if ((required && (value == null || value.isBlank())) || (value != null
                && (value.length() > length || value.chars().anyMatch(Character::isISOControl)))) {
            throw new MqException("Invalid MQ envelope metadata");
        }
    }
}
