package com.peach.common.validation;


import com.peach.common.annoation.EnumValid;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * 按枚举常量校验字段值是否落在允许范围内。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/4/14 15:51
 */
public class EnumValidValidator implements ConstraintValidator<EnumValid, Object> {

    private final Set<Object> validValues = new HashSet<>();
    private boolean ignoreCase;

    @Override
    public void initialize(EnumValid constraintAnnotation) {
        this.ignoreCase = constraintAnnotation.ignoreCase();
        Class<? extends Enum<?>> enumClass = constraintAnnotation.enumClass();
        String fieldName = constraintAnnotation.fieldName();
        for (Enum<?> enumConstant : enumClass.getEnumConstants()) {
            validValues.add(extractValue(enumConstant, fieldName));
        }
    }

    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        if (ignoreCase && value instanceof String strValue) {
            return validValues.stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .anyMatch(item -> item.equalsIgnoreCase(strValue));
        }
        return validValues.stream().anyMatch(item -> Objects.equals(item, value));
    }

    /**
     * 从枚举常量读取指定字段，读不到时使用枚举名。
     *
     * @param enumConstant 枚举常量
     * @param fieldName 取值字段名
     * @return 处理结果
     */
    private Object extractValue(Enum<?> enumConstant, String fieldName) {
        try {
            Field field = enumConstant.getDeclaringClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(enumConstant);
        } catch (NoSuchFieldException ignored) {
            try {
                String getterName = "get" + Character.toUpperCase(fieldName.charAt(0)) + fieldName.substring(1);
                Method getter = enumConstant.getDeclaringClass().getMethod(getterName);
                return getter.invoke(enumConstant);
            } catch (Exception ex) {
                throw new IllegalArgumentException("Cannot read field " + fieldName
                        + " from enum " + enumConstant.getDeclaringClass().getName(), ex);
            }
        } catch (Exception ex) {
            throw new IllegalArgumentException("Cannot read field " + fieldName
                    + " from enum " + enumConstant.getDeclaringClass().getName(), ex);
        }
    }
}
