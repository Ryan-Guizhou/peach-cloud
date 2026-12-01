package com.peach.common.annoation;

import com.peach.common.validation.EnumValidValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 校验字段值是否属于指定枚举。fieldName 是枚举上用于比较的属性，默认 code。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/4/14 15:51
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = EnumValidValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
public @interface EnumValid {

    String message() default "Value is not a supported enum constant";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    Class<? extends Enum<?>> enumClass();

    String fieldName() default "code";

    boolean ignoreCase() default false;
}
