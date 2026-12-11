package com.peach.common.annoation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Pattern;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 校验中国大陆 11 位手机号，对应人员资料里的手机号字段。null 通过，空字符串不通过；是否必填由 NotBlank 单独声明。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/11 11:18
 */
@Documented
@ReportAsSingleViolation
@Constraint(validatedBy = {})
@Pattern(regexp = "^1[3-9]\\d{9}$")
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE, ElementType.ANNOTATION_TYPE})
public @interface MobileValid {

    String message() default "Value must be an 11-digit mainland China mobile number";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
