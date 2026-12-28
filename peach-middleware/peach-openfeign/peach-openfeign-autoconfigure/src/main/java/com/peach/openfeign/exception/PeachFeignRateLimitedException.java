package com.peach.openfeign.exception;

/**
 * 标识请求因限流被拒绝的调用失败。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 15:30
 */
public class PeachFeignRateLimitedException extends PeachFeignException {

    public PeachFeignRateLimitedException(String clientName, String methodKey, String message, Throwable cause) {
        super(clientName, methodKey, message, cause);
    }
}
