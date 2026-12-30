package com.peach.scheduled.rest.advice;

import cn.dev33.satoken.exception.SameTokenInvalidException;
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
 * 调度服务统一异常处理。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/9 19:00
 */
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "com.peach.scheduled.rest")
public class GlobalExceptionHandler {

    /**
     * 将调度业务异常转换为统一响应。
     *
     * @param exception 原始异常
     * @return 业务错误响应
     */
    @ExceptionHandler(BusinessException.class)
    public Response handleBusinessException(BusinessException exception) {
        String code = StringUtil.isNotBlank(exception.getCode())
                ? exception.getCode() : StatusEnum.BUSINESS_FAIL_CODE.getCode();
        String message = resolveMessage(exception.getMsg(), exception.getMessage(), "业务处理失败");
        log.warn("Scheduled business exception handled, code={}", code);
        return Response.businessResponse(code, message);
    }

    /**
     * 处理获取调度锁失败的请求。
     *
     * @param exception 原始异常
     * @return 锁冲突响应
     */
    @ExceptionHandler(LockException.class)
    public Response handleLockException(LockException exception) {
        String message = resolveMessage(exception.getMessage(), "请求过于频繁，请稍后再试");
        log.warn("Scheduled lock exception handled, errorType={}", exception.getClass().getSimpleName());
        return Response.businessResponse(StatusEnum.TOO_MANY_REQUESTS.getCode(), message);
    }

    /**
     * 将绑定失败转换为参数提示。
     *
     * @param exception 原始异常
     * @return 字段绑定错误响应
     */
    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public Response handleBindException(Exception exception) {
        BindingResult bindingResult = exception instanceof MethodArgumentNotValidException methodArgumentNotValidException
                ? methodArgumentNotValidException.getBindingResult()
                : ((BindException) exception).getBindingResult();
        String message = resolveBindingMessage(bindingResult);
        log.warn("Scheduled bind exception handled, errorType={}", exception.getClass().getSimpleName());
        return Response.paramError(message);
    }

    /**
     * 提取约束违反信息并返回参数错误。
     *
     * @param exception 原始异常
     * @return 约束错误响应
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public Response handleConstraintViolationException(ConstraintViolationException exception) {
        String message = exception.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .filter(StringUtil::isNotBlank)
                .findFirst()
                .orElse("参数错误");
        log.warn("Scheduled constraint violation handled, errorType={}", exception.getClass().getSimpleName());
        return Response.paramError(message);
    }

    /**
     * 处理请求参数类型不匹配。
     *
     * @param exception 原始异常
     * @return 参数类型错误响应
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Response handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException exception) {
        String message = StringUtil.isNotBlank(exception.getName())
                ? exception.getName() + " 参数类型错误" : "参数类型错误";
        log.warn("Scheduled argument type mismatch handled, errorType={}", exception.getClass().getSimpleName());
        return Response.paramError(message);
    }

    /**
     * 处理缺失必需请求参数的情况。
     *
     * @param exception 原始异常
     * @return 缺参响应
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public Response handleMissingServletRequestParameterException(MissingServletRequestParameterException exception) {
        String message = exception.getParameterName() + " 参数不能为空";
        log.warn("Scheduled missing request parameter handled, errorType={}", exception.getClass().getSimpleName());
        return Response.paramError(message);
    }

    /**
     * 处理请求体解析失败。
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
     * 转换非法调度参数异常。
     *
     * @param exception 原始异常
     * @return 参数错误响应
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public Response handleIllegalArgumentException(IllegalArgumentException exception) {
        String message = resolveMessage(exception.getMessage(), "参数错误");
        log.warn("Scheduled illegal argument handled, errorType={}", exception.getClass().getSimpleName());
        return Response.paramError(message);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Response handleHttpRequestMethodNotSupportedException(HttpRequestMethodNotSupportedException exception) {
        log.warn("Scheduled request method not supported, errorType={}", exception.getClass().getSimpleName());
        return Response.fail(StatusEnum.NOT_SUPPORTED).setMsg("请求方法不支持");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public Response handleHttpMediaTypeNotSupportedException(HttpMediaTypeNotSupportedException exception) {
        log.warn("Scheduled media type not supported, errorType={}", exception.getClass().getSimpleName());
        return Response.fail(StatusEnum.UNSUPPORTED_MEDIA_TYPE).setMsg("不支持的媒体类型");
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public Response handleNoHandlerFoundException(NoHandlerFoundException exception) {
        log.warn("Scheduled request path not found, errorType={}", exception.getClass().getSimpleName());
        return Response.fail(StatusEnum.NOT_FOUND).setMsg("请求地址不存在");
    }

    /**
     * 服务鉴权失败时禁止输出携带原始凭证的异常消息。
     *
     * @return 未授权响应
     */
    @ExceptionHandler(SameTokenInvalidException.class)
    public Response handleSameTokenInvalidException() {
        log.warn("Scheduler service authentication failed");
        return Response.fail(StatusEnum.UNAUTHORIZED);
    }

    /**
     * 为未分类异常返回统一错误。
     *
     * @param exception 原始异常
     * @return 通用错误响应
     */
    @ExceptionHandler(Exception.class)
    public Response handleException(Exception exception) {
        if (isHandlerMethodValidationException(exception)) {
            log.warn("Scheduled handler method validation exception handled");
            return Response.paramError("参数错误");
        }
        if (isDataConflictException(exception)) {
            log.warn("Scheduled data conflict exception handled, type={}", exception.getClass().getName());
            return Response.businessResponse(StatusEnum.BUSINESS_FAIL_CODE.getCode(), "数据已存在或状态冲突");
        }
        log.error("Scheduled system exception handled", exception);
        return Response.fail("系统异常，请稍后重试");
    }

    /**
     * 从绑定错误中提取提示。
     *
     * @param bindingResult 参数绑定结果
     * @return 绑定错误提示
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
                .orElse("参数错误");
    }

    /**
     * 解析面向调用方的错误文案。
     *
     * @param primary 首选值
     * @param fallback 回退值
     * @param defaultMessage 默认提示
     * @return 对外错误信息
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
     * 判断失败是否源于数据冲突。
     *
     * @param exception 原始异常
     * @return 是否存在数据冲突
     */
    private boolean isDataConflictException(Exception exception) {
        String className = exception.getClass().getName();
        return "org.springframework.dao.DuplicateKeyException".equals(className)
                || "org.springframework.dao.DataIntegrityViolationException".equals(className);
    }
}
