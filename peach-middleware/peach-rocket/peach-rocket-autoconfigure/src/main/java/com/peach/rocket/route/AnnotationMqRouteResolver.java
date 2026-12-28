package com.peach.rocket.route;

import com.peach.rocket.annotation.MqEvent;
import com.peach.rocket.autoconfigure.PeachRocketProperties;
import com.peach.rocket.core.MqSendOptions;
import com.peach.rocket.exception.MqException;
import com.peach.rocket.support.RocketMqNaming;
import java.beans.PropertyDescriptor;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.SimpleEvaluationContext;
import java.util.Arrays;
import org.springframework.util.StringUtils;

/**
 * 基于业务注解与单次发送选项解析 Topic、Tag、Key 的默认路由实现。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/26 00:00
 */
public class AnnotationMqRouteResolver implements MqRouteResolver {

    private final PeachRocketProperties properties;

    private final ExpressionParser expressionParser = new SpelExpressionParser();

    public AnnotationMqRouteResolver(PeachRocketProperties properties) {
        this.properties = properties;
    }

    @Override
    public MqRoute resolve(Object payload, MqSendOptions options) {
        if (payload == null) {
            throw new MqException("MQ payload must not be null");
        }
        MqSendOptions actualOptions = MqSendOptions.copyOf(options);
        MqEvent event = payload.getClass().getAnnotation(MqEvent.class);
        String topic = resolveTopic(actualOptions, event);
        if (!StringUtils.hasText(topic)) {
            throw new MqException("MQ topic must not be blank");
        }
        String tag = resolveTag(actualOptions, event);
        String keyExpression = resolveKeyExpression(actualOptions, event);
        String key = StringUtils.hasText(actualOptions.getKey())
                ? actualOptions.getKey() : resolveKey(payload, keyExpression);
        return new MqRoute(RocketMqNaming.normalizeTopic(topic, properties), tag, key);
    }

    /**
     * 解析消息路由的目标主题。
     *
     * @param options 执行选项
     * @param event 变更事件
     * @return 目标主题
     */
    private String resolveTopic(MqSendOptions options, MqEvent event) {
        if (StringUtils.hasText(options.getTopic())) {
            return options.getTopic();
        }
        return event == null ? null : event.topic();
    }

    /**
     * 解析消息路由的订阅标签。
     *
     * @param options 执行选项
     * @param event 变更事件
     * @return 目标标签
     */
    private String resolveTag(MqSendOptions options, MqEvent event) {
        if (StringUtils.hasText(options.getTag())) {
            return options.getTag();
        }
        return event == null ? null : event.tag();
    }

    /**
     * 取得业务键表达式。
     *
     * @param options 执行选项
     * @param event 变更事件
     * @return 业务键表达式
     */
    private String resolveKeyExpression(MqSendOptions options, MqEvent event) {
        if (StringUtils.hasText(options.getKey())) {
            return options.getKey();
        }
        return event == null ? null : event.key();
    }

    /**
     * 按路由规则计算消息业务键。
     *
     * @param payload 业务载荷
     * @param keyExpression 键表达式
     * @return 解析出的业务键
     */
    private String resolveKey(Object payload, String keyExpression) {
        if (!StringUtils.hasText(keyExpression)) {
            return null;
        }
        if (!keyExpression.startsWith("#")) {
            return keyExpression;
        }
        if (!keyExpression.matches("#[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*)*")
                || Arrays.stream(keyExpression.substring(1).split("\\."))
                .anyMatch(part -> part.equals("class") || part.equals("classLoader"))) {
            throw new MqException("MQ annotation key supports read-only property paths only");
        }
        var context = SimpleEvaluationContext.forReadOnlyDataBinding().build();
        BeanWrapper beanWrapper = new BeanWrapperImpl(payload);
        for (PropertyDescriptor descriptor : beanWrapper.getPropertyDescriptors()) {
            String name = descriptor.getName();
            if (beanWrapper.isReadableProperty(name)) {
                context.setVariable(name, beanWrapper.getPropertyValue(name));
            }
        }
        Object value = expressionParser.parseExpression(keyExpression).getValue(context);
        return value == null ? null : String.valueOf(value);
    }
}
