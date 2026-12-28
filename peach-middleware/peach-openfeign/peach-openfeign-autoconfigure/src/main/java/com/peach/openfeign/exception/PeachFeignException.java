package com.peach.openfeign.exception;

/**
 * 为远程调用失败提供统一的异常契约。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 15:30
 */
public class PeachFeignException extends RuntimeException {

    private final String clientName;

    private final String methodKey;

    /**
     * 保存远程调用失败信息。
     *
     * @param clientName 客户端名称
     * @param methodKey 调用方法标识
     * @param message 消息内容
     */
    public PeachFeignException(String clientName, String methodKey, String message) {
        super(message);
        this.clientName = clientName;
        this.methodKey = methodKey;
    }

    /**
     * 保留远程调用失败的原始原因。
     *
     * @param clientName 客户端名称
     * @param methodKey 调用方法标识
     * @param message 消息内容
     * @param cause 原始原因
     */
    public PeachFeignException(String clientName, String methodKey, String message, Throwable cause) {
        super(message, cause);
        this.clientName = clientName;
        this.methodKey = methodKey;
    }

    public String getClientName() {
        return clientName;
    }

    public String getMethodKey() {
        return methodKey;
    }
}
