package com.peach.openfeign.exception;

/**
 * 封装远端服务返回的失败信息。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 15:30
 */
public class PeachFeignRemoteException extends PeachFeignException {

    private final int status;

    private final String reason;

    /**
     * 封装远程服务错误响应。
     *
     * @param clientName 客户端名称
     * @param methodKey 调用方法标识
     * @param status 当前状态
     * @param reason 操作原因
     * @param message 消息内容
     * @param cause 原始原因
     */
    public PeachFeignRemoteException(String clientName, String methodKey, int status, String reason, String message, Throwable cause) {
        super(clientName, methodKey, message, cause);
        this.status = status;
        this.reason = reason;
    }

    public int getStatus() {
        return status;
    }

    public String getReason() {
        return reason;
    }
}
