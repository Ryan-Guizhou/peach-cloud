package com.peach.scheduler.core;

/**
 * 任务执行结果。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
public final class JobResult {

    private final boolean success;
    private final String code;
    private final String message;

    /**
     * 记录本次调度执行结果。
     *
     * @param success 成功标志
     * @param code 业务代码
     * @param message 消息内容
     */
    private JobResult(boolean success, String code, String message) {
        this.success = success;
        this.code = code;
        this.message = message;
    }

    /**
     * 创建成功结果。
     *
     * @return 成功任务结果。
     */
    public static JobResult success() {
        return new JobResult(true, "SUCCESS", null);
    }

    /**
     * 创建失败结果。
     *
     * @param code 失败编码。
     * @param message 失败摘要。
     * @return 失败任务结果。
     */
    public static JobResult failure(String code, String message) {
        return new JobResult(false, code, message);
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
}
