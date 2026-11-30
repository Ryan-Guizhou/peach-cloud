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
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/4/14 15:51
 * @Description JSR303 枚举值校验注解 注意fieldName需要填写枚举类需要比较的值的名称 默认是code
 */
@Documented
@Constraint(validatedBy = EnumValidValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface EnumValid {

    String message() default "枚举值不合法";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    Class<? extends Enum<?>> enumClass();

    String fieldName() default "code";

    boolean ignoreCase() default false;
}
