package com.peach.common.annoation;

import com.peach.common.validation.DateTimeValidValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 校验字符串是否为项目使用的日期或日期时间。日期格式是 yyyy-MM-dd，日期时间格式是 yyyy-MM-dd HH:mm:ss。
 * null 通过，空字符串不通过；是否必填由 NotBlank 单独声明。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/11 11:18
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = DateTimeValidValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE, ElementType.ANNOTATION_TYPE})
public @interface DateTimeValid {

    String message() default "Value must use yyyy-MM-dd or yyyy-MM-dd HH:mm:ss";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /**
     * 允许的格式。默认日期和日期时间都可以。
     *
     * @return 格式
     */
    Style style() default Style.EITHER;

    /**
     * 字符串时间允许的格式。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/11 11:18
     */
    enum Style {

        /**
         * 只有日期，格式 yyyy-MM-dd。
         */
        DATE,

        /**
         * 日期和时间，格式 yyyy-MM-dd HH:mm:ss。
         */
        DATE_TIME,

        /**
         * 日期或日期时间都可以。
         */
        EITHER
    }
}
