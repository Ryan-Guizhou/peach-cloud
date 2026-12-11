package com.peach.common.annoation;

import com.peach.common.validation.IpValidValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 校验 IPv4 或 IPv6 字面量，对应登录日志和 IP 白名单里的地址字段。不解析域名。
 * null 通过，空字符串不通过；是否必填由 NotBlank 单独声明。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/11 11:18
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = IpValidValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE, ElementType.ANNOTATION_TYPE})
public @interface IpValid {

    String message() default "Value must be an IPv4 or IPv6 address";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
