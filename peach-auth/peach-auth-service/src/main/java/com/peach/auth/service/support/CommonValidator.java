package com.peach.auth.service.support;

import com.peach.common.util.StringUtil;

import com.peach.common.exception.ValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import jakarta.validation.groups.Default;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 统一调用 Bean Validation，按分组校验并汇总字段错误。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/30 18:00
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CommonValidator {

    private final Validator validator;

    public void validate(Object target) {
        validate(target, Default.class);
    }

    public void validate(Object target, Class<?> group) {
        validate(target, new Class<?>[]{group});
    }

    /**
     * 按指定分组校验目标对象。
     *
     * @param target 处理目标
     * @param groups 校验分组
     * @throws ValidationException 存在未满足的约束
     */
    public void validate(Object target, Class<?>... groups) {
        Optional.ofNullable(target)
                .ifPresent(validObj -> {
                    Class<?>[] validationGroups = resolveValidationGroups(groups);
                    Set<ConstraintViolation<Object>> violations = validator.validate(validObj, validationGroups);

                    if (!violations.isEmpty()) {
                        Set<String> messages = convertToMessage(violations);
                        String errorMessage = messages.stream().collect(Collectors.joining(","));
                        log.error("Object validation failed with {} error(s): {}", violations.size(), errorMessage);
                        throw new ValidationException(errorMessage);
                    }

                    if (log.isDebugEnabled()) {
                        log.debug("Object validation passed: {}", validObj.getClass().getSimpleName());
                    }
                });
    }

    public Set<String> getValidationMessages(Object target) {
        return getValidationMessages(target, Default.class);
    }

    public Set<String> getValidationMessages(Object target, Class<?> group) {
        return getValidationMessages(target, new Class<?>[]{group});
    }

    /**
     * 提取约束不满足时的提示列表。
     *
     * @param target 处理目标
     * @param groups 校验分组
     * @return 去重后的错误提示
     */
    public Set<String> getValidationMessages(Object target, Class<?>... groups) {
        return Optional.ofNullable(target)
                .map(validObj -> {
                    Class<?>[] validationGroups = resolveValidationGroups(groups);
                    Set<ConstraintViolation<Object>> violations = validator.validate(validObj, validationGroups);
                    return convertToMessage(violations);
                })
                .orElse(Set.of("Validation target must not be null"));
    }

    public Set<ValidationException.ValidationDetail> getValidationErrors(Object target) {
        return getValidationErrors(target, Default.class);
    }

    public Set<ValidationException.ValidationDetail> getValidationErrors(Object target, Class<?> group) {
        return getValidationErrors(target, new Class<?>[]{group});
    }

    /**
     * 收集字段及其校验失败信息。
     *
     * @param target 处理目标
     * @param groups 校验分组
     * @return 字段校验明细
     */
    public Set<ValidationException.ValidationDetail> getValidationErrors(Object target, Class<?>... groups) {
        return Optional.ofNullable(target)
                .map(validObj -> {
                    Class<?>[] validationGroups = resolveValidationGroups(groups);
                    Set<ConstraintViolation<Object>> violations = validator.validate(validObj, validationGroups);
                    return violations.stream()
                            .map(v -> new ValidationException.ValidationDetail(v.getPropertyPath().toString(), v.getMessage()))
                            .collect(Collectors.toUnmodifiableSet());
                })
                .orElse(Set.of(new ValidationException.ValidationDetail("", "Validation target must not be null")));
    }

    public boolean isValid(Object target) {
        return isValid(target, Default.class);
    }

    public boolean isValid(Object target, Class<?> group) {
        return isValid(target, new Class<?>[]{group});
    }

    /**
     * 判断目标对象是否满足分组约束。
     *
     * @param target 处理目标
     * @param groups 校验分组
     * @return 约束是否全部满足
     */
    public boolean isValid(Object target, Class<?>... groups) {
        return Optional.ofNullable(target)
                .map(validObj -> {
                    Class<?>[] validationGroups = resolveValidationGroups(groups);
                    Set<ConstraintViolation<Object>> violations = validator.validate(validObj, validationGroups);
                    return violations.isEmpty();
                })
                .orElse(false);
    }

    public void validateProperty(Object target, String propertyName) {
        validateProperty(target, propertyName, Default.class);
    }

    public void validateProperty(Object target, String propertyName, Class<?> group) {
        validateProperty(target, propertyName, new Class<?>[]{group});
    }

    /**
     * 单独验证目标属性的约束。
     *
     * @param target 处理目标
     * @param propertyName 待校验的属性名
     * @param groups 校验分组
     * @throws ValidationException 存在未满足的约束
     */
    public void validateProperty(Object target, String propertyName, Class<?>... groups) {
        Optional.ofNullable(target)
                .ifPresent(validObj -> {
                    Class<?>[] validationGroups = resolveValidationGroups(groups);
                    Set<ConstraintViolation<Object>> violations =
                            validator.validateProperty(validObj, propertyName, validationGroups);
                    if (!violations.isEmpty()) {
                        Set<String> messages = convertToMessage(violations);
                        String errorMessage = messages.stream().collect(Collectors.joining(","));
                        log.error("Object validation failed with {} error(s): {}", violations.size(), errorMessage);
                        throw new ValidationException(errorMessage);
                    }

                    if (log.isDebugEnabled()) {
                        log.debug("Object validation passed: {}", validObj.getClass().getSimpleName());
                    }
                });
    }

    public void validateAll(Object... objects) {
        validateAll(new Class<?>[]{Default.class}, objects);
    }

    public void validateAll(Class<?> group, Object... objects) {
        validateAll(new Class<?>[]{group}, objects);
    }

    /**
     * 对多个对象执行统一校验。
     *
     * @param groups 校验分组
     * @param objects 待检查对象
     */
    public void validateAll(Class<?>[] groups, Object... objects) {
        Optional.ofNullable(objects)
                .filter(arr -> arr.length > 0)
                .ifPresent(validObjects -> {
                    Class<?>[] validationGroups = resolveValidationGroups(groups);
                    collectAndThrowErrors(validObjects, validationGroups);
                });
    }

    /**
     * 汇总校验失败信息并在存在错误时抛出异常。
     *
     * @param objects 待检查对象
     * @param groups 校验分组
     * @throws ValidationException 存在未满足的约束
     */
    private void collectAndThrowErrors(Object[] objects, Class<?>[] groups) {
        Set<ValidationException.ValidationDetail> errors = Arrays.stream(objects)
                .filter(Objects::nonNull)
                .map(target -> getValidationErrors(target, groups))
                .flatMap(Set::stream)
                .collect(Collectors.toUnmodifiableSet());

        createErrorMessage(errors).ifPresent(message -> {
            log.error(message);
            throw new ValidationException(message, errors);
        });
    }

    /**
     * 确定本次校验实际生效的分组。
     *
     * @param groups 校验分组
     * @return 实际校验组
     */
    private Class<?>[] resolveValidationGroups(Class<?>[] groups) {
        return Optional.ofNullable(groups)
                .filter(arr -> arr.length > 0)
                .orElse(new Class<?>[]{Default.class});
    }

    /**
     * 组装校验失败提示。
     *
     * @param errors 校验错误
     * @return 存在错误时的提示
     */
    private Optional<String> createErrorMessage(Set<ValidationException.ValidationDetail> errors) {
        return Optional.of(errors)
                .filter(e -> !e.isEmpty())
                .map(e -> e.stream()
                        .map(ValidationException.ValidationDetail::getMessage)
                        .collect(Collectors.joining("; ")));
    }

    /**
     * 将约束违反信息转换为展示消息。
     *
     * @param violations 违反的约束
     * @return 约束提示集合
     */
    private Set<String> convertToMessage(Set<ConstraintViolation<Object>> violations) {
        return violations.stream()
                .map(v -> {
                    String field = v.getPropertyPath().toString();
                    return StringUtil.isNotBlank(field) ? field + ": " + v.getMessage() : v.getMessage();
                })
                .collect(Collectors.toUnmodifiableSet());
    }

}
