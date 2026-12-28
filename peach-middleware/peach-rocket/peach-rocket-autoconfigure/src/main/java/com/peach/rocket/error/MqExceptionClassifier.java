package com.peach.rocket.error;

import com.peach.rocket.core.MqConsumeContext;
import com.peach.rocket.core.MqMessageEnvelope;

/**
 * 根据消费异常决定消息的后续处置。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/26 00:00
 */
public interface MqExceptionClassifier {

    /**
     * 判断异常对应的失败动作。
     *
     * @param exception 消费异常
     * @param envelope 消息信封
     * @param context 消费上下文
     * @return 失败处理动作
     */
    MqFailureAction classify(RuntimeException exception, MqMessageEnvelope<?> envelope, MqConsumeContext context);
}
