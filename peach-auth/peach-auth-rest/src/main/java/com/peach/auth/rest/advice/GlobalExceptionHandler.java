package com.peach.auth.rest.advice;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.exception.BusinessException;
import com.peach.common.exception.LockException;
import com.peach.common.response.Response;
import com.peach.common.response.StatusEnum;
import com.peach.common.util.StringUtil;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.core.annotation.Order;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;

/**
 * 认证服务统一异常处理，把校验失败和业务异常转换为可本地化响应。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 21:00
 */
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "com.peach.auth.rest")
public class GlobalExceptionHandler {

    /**
     * 返回业务异常中的编码和英文说明；缺少说明时使用默认业务失败文案。
     *
     * @param exception 业务异常
     * @return 业务失败响应
     */
    @ExceptionHandler(BusinessException.class)
    public Response handleBusinessException(BusinessException exception) {
        String code = StringUtil.isNotBlank(exception.getCode())
                ? exception.getCode() : StatusEnum.BUSINESS_FAIL_CODE.getCode();
        String message = resolveMessage(exception.getMsg(), exception.getMessage(), "Business processing failed");
        log.warn("Auth business exception handled, code={}", code);
        return Response.businessResponse(code, message);
    }

    /**
     * 把锁冲突转换成请求过于频繁的响应。
     *
     * @param exception 锁异常
     * @return 请求频率超限响应
     */
    @ExceptionHandler(LockException.class)
    public Response handleLockException(LockException exception) {
        String message = resolveMessage(exception.getMessage(), "Too many requests, try again later");
        log.warn("Auth lock exception handled, errorType={}", exception.getClass().getSimpleName());
        return Response.businessResponse(StatusEnum.TOO_MANY_REQUESTS.getCode(), message);
    }

    /**
     * 返回字段校验的第一条校验提示。
     *
     * @param exception 请求体绑定异常
     * @return 参数错误响应
     */
    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public Response handleBindException(Exception exception) {
        BindingResult bindingResult = exception instanceof MethodArgumentNotValidException methodArgumentNotValidException
                ? methodArgumentNotValidException.getBindingResult()
                : ((BindException) exception).getBindingResult();
        String message = resolveBindingMessage(bindingResult);
        log.warn("Auth bind exception handled, errorType={}", exception.getClass().getSimpleName());
        return Response.paramError(message);
    }

    /**
     * 返回方法参数约束的第一条校验提示。
     *
     * @param exception 约束违反异常
     * @return 参数错误响应
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public Response handleConstraintViolationException(ConstraintViolationException exception) {
        String message = exception.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .filter(StringUtil::isNotBlank)
                .findFirst()
                .orElse("Invalid request parameters");
        log.warn("Auth constraint violation handled, errorType={}", exception.getClass().getSimpleName());
        return Response.paramError(message);
    }

    /**
     * 参数类型无法转换时返回英文提示。
     *
     * @param exception 参数类型不匹配异常
     * @return 参数错误响应
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Response handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException exception) {
        String message = StringUtil.isNotBlank(exception.getName())
                ? exception.getName() + " has an invalid type" : "Request parameter type is invalid";
        log.warn("Auth argument type mismatch handled, errorType={}", exception.getClass().getSimpleName());
        return Response.paramError(message);
    }

    /**
     * 缺少必填查询参数时返回英文提示。
     *
     * @param exception 缺少请求参数异常
     * @return 参数错误响应
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public Response handleMissingServletRequestParameterException(MissingServletRequestParameterException exception) {
        String message = exception.getParameterName() + " must not be blank";
        log.warn("Auth missing request parameter handled, errorType={}", exception.getClass().getSimpleName());
        return Response.paramError(message);
    }

    /**
     * 将请求体解析异常转换为统一响应。
     *
     * @param exception 原始异常
     * @return 请求体错误响应
     */
    @ExceptionHandler({HttpMessageNotReadableException.class, MaxUploadSizeExceededException.class})
    public Response handleRequestBody(Exception exception) {
        log.warn("Request body rejected, errorType={}", exception.getClass().getSimpleName());
        return Response.paramError(exception instanceof MaxUploadSizeExceededException
                ? ValidationMessageKey.REQUEST_SIZE : ValidationMessageKey.REQUEST_FORMAT);
    }

    /**
     * 返回非法参数异常中的英文说明。
     *
     * @param exception 非法参数异常
     * @return 参数错误响应
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public Response handleIllegalArgumentException(IllegalArgumentException exception) {
        String message = resolveMessage(exception.getMessage(), "Invalid request parameters");
        log.warn("Auth illegal argument handled, errorType={}", exception.getClass().getSimpleName());
        return Response.paramError(message);
    }

    /**
     * 请求方法不被接口支持时返回英文提示。
     *
     * @param exception 方法不支持异常
     * @return 方法不支持响应
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Response handleHttpRequestMethodNotSupportedException(HttpRequestMethodNotSupportedException exception) {
        log.warn("Auth request method not supported, errorType={}", exception.getClass().getSimpleName());
        return Response.fail(StatusEnum.NOT_SUPPORTED).setMsg("Request method is not supported");
    }

    /**
     * 请求内容类型不被接口支持时返回英文提示。
     *
     * @param exception 媒体类型不支持异常
     * @return 媒体类型不支持响应
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public Response handleHttpMediaTypeNotSupportedException(HttpMediaTypeNotSupportedException exception) {
        log.warn("Auth media type not supported, errorType={}", exception.getClass().getSimpleName());
        return Response.fail(StatusEnum.UNSUPPORTED_MEDIA_TYPE).setMsg("Unsupported media type");
    }

    /**
     * 请求路径不存在时返回英文提示。
     *
     * @param exception 路径不存在异常
     * @return 未找到响应
     */
    @ExceptionHandler(NoHandlerFoundException.class)
    public Response handleNoHandlerFoundException(NoHandlerFoundException exception) {
        log.warn("Auth request path not found, errorType={}", exception.getClass().getSimpleName());
        return Response.fail(StatusEnum.NOT_FOUND).setMsg("Request path does not exist");
    }

    /**
     * 兜底处理未分类异常；校验失败和数据冲突分别返回约定英文提示。
     *
     * @param exception 未单独声明的异常
     * @return 参数错误、业务冲突或系统失败响应
     */
    @ExceptionHandler(Exception.class)
    public Response handleException(Exception exception) {
        if (isHandlerMethodValidationException(exception)) {
            log.warn("Auth handler method validation exception handled");
            return Response.paramError("Invalid request parameters");
        }

        if (isDataConflictException(exception)) {
            log.warn("Auth data conflict exception handled, type={}", exception.getClass().getName());
            return Response.businessResponse(StatusEnum.BUSINESS_FAIL_CODE.getCode(),
                    "The record already exists or its status conflicts");
        }

        log.error("Auth system exception handled", exception);
        return Response.fail("System error, try again later");
    }

    /**
     * 读取绑定结果里的第一条非空提示。
     *
     * @param bindingResult 请求绑定结果
     * @return 字段错误提示，没有时返回默认英文说明
     */
    private String resolveBindingMessage(BindingResult bindingResult) {
        FieldError fieldError = bindingResult.getFieldError();
        if (fieldError != null && fieldError.isBindingFailure()) {
            return ValidationMessageKey.REQUEST_FORMAT;
        }

        if (fieldError != null && StringUtil.isNotBlank(fieldError.getDefaultMessage())) {
            return fieldError.getDefaultMessage();
        }

        return bindingResult.getAllErrors().stream()
                .map(error -> error.getDefaultMessage())
                .filter(StringUtil::isNotBlank)
                .findFirst()
                .orElse("Invalid request parameters");
    }

    /**
     * 按优先级选择非空提示。
     *
     * @param primary 首选说明
     * @param fallback 次选说明
     * @param defaultMessage 都为空时的默认说明
     * @return 实际返回给调用方的说明
     */
    private String resolveMessage(String primary, String fallback, String defaultMessage) {
        if (StringUtil.isNotBlank(primary)) {
            return primary;
        }

        if (StringUtil.isNotBlank(fallback)) {
            return fallback;
        }

        return defaultMessage;
    }

    private String resolveMessage(String primary, String defaultMessage) {
        return resolveMessage(primary, null, defaultMessage);
    }

    private boolean isHandlerMethodValidationException(Exception exception) {
        return "org.springframework.web.method.annotation.HandlerMethodValidationException"
                .equals(exception.getClass().getName());
    }

    /**
     * 判断异常是否表示唯一键或数据完整性冲突。
     *
     * @param exception 未分类异常
     * @return 属于数据冲突时返回 true
     */
    private boolean isDataConflictException(Exception exception) {
        String className = exception.getClass().getName();
        return "org.springframework.dao.DuplicateKeyException".equals(className)
                || "org.springframework.dao.DataIntegrityViolationException".equals(className);
    }
}
