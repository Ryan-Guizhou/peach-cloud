package com.peach.response;

import com.peach.enums.StorageResultCode;


/**
 * StorageResponse相关类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/16 14:01
 */
public class StorageResponse<T> {

    /**
     * 请求是否成功。
     */
    private final boolean success;

    /**
     * 业务响应码。
     */
    private final String code;

    /**
     * 响应消息。
     */
    private final String message;

    /**
     * 响应数据。
     */
    private final T data;

    /**
     * 记录存储请求的响应信息。
     *
     * @param success 成功标志
     * @param code 业务代码
     * @param message 消息内容
     * @param data 业务数据
     */
    private StorageResponse(boolean success, String code, String message, T data) {
        this.success = success;
        this.code = code;
        this.message = message;
        this.data = data;
    }

    /**
     * 创建成功响应。
     *
     * @param data 响应数据
     * @param <T> 响应数据类型
     * @return 成功响应
     */
    public static <T> StorageResponse<T> success(T data) {
        return new StorageResponse<>(true, StorageResultCode.SUCCESS.getCode(),
                StorageResultCode.SUCCESS.getMessage(), data);
    }

    /**
     * 创建失败响应。
     *
     * @param code 业务响应码
     * @param message 响应消息；为空时使用响应码默认消息
     * @param <T> 响应数据类型
     * @return 失败响应
     */
    public static <T> StorageResponse<T> failure(StorageResultCode code, String message) {
        String responseMessage = message == null || message.isBlank() ? code.getMessage() : message;
        return new StorageResponse<>(false, code.getCode(), responseMessage, null);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }
}
