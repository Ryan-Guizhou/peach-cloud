package com.peach.openfeign.exception;

/**
 * 区分远程调用超时与一般服务异常。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 15:30
 */
public class PeachFeignTimeoutException extends PeachFeignException {

    public PeachFeignTimeoutException(String clientName, String methodKey, String message, Throwable cause) {
        super(clientName, methodKey, message, cause);
    }
}
