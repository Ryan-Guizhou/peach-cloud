package com.peach.rocket.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 消息 payload 加密标记。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/26 00:00
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface MqEncrypted {
}
