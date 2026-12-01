package com.peach.common.exception;
import jakarta.validation.ConstraintViolation;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 约束校验失败时携带字段错误。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/3/4 21:30
 */
public class ValidationException extends RuntimeException{

    private final transient Set<ValidationDetail> fieldErrors;


    public ValidationException(String message, Set<ValidationDetail> fieldErrors) {
        super(message);
        this.fieldErrors = fieldErrors != null ? new HashSet<>(fieldErrors) : Set.of();
    }

    public Set<ValidationDetail> getFieldErrors() {
        return fieldErrors;
    }


    /**
     * 把约束违反转成字段错误，并用字段路径和提示作为异常消息。
     *
     * @param constraintViolations 约束违反集合
     */
    public ValidationException(Set<? extends ConstraintViolation<?>> constraintViolations) {
        super(buildMessage(constraintViolations));
        this.fieldErrors = constraintViolations.stream()
                .map(v -> new ValidationDetail(
                        v.getPropertyPath().toString(),
                        v.getMessage()
                ))
                .collect(Collectors.toUnmodifiableSet());
    }


    public ValidationException(String message) {
        super(message);
        this.fieldErrors = Set.of();
    }

    /**
     * 把约束违反拼成字段路径加提示的消息，没有违反时返回默认提示。
     *
     * @param violations 约束违反集合
     * @return 处理结果
     */
    private static String buildMessage(Set<? extends ConstraintViolation<?>> violations) {
        if (violations == null || violations.isEmpty()) {
            return "参数校验失败";
        }
        return violations.stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .collect(Collectors.joining("; "));
    }

    /**
     * 单个字段的校验错误，包含字段路径和提示。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2025/3/4 21:30
     */
    public static final class ValidationDetail {

        private final String field;

        private final String message;

        public ValidationDetail(String field, String message) {
            this.field = field;
            this.message = message;
        }

        public String getField() {
            return field;
        }

        public String getMessage() {
            return message;
        }
    }
}
