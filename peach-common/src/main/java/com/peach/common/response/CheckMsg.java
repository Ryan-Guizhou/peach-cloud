package com.peach.common.response;

import java.io.Serial;

import java.io.Serializable;

/**
 * 成功时消息为空，失败时携带字段错误。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/11 9:45
 */
public class CheckMsg implements Serializable {

    @Serial
    private static final long serialVersionUID = -6951787632913350881L;

    private String msgInfo;

    private boolean success = true;

    private transient Object data;

    public CheckMsg() {
        // Required for JavaBean serialization.
    }

    public String getMsgInfo() {
        return msgInfo;
    }

    public CheckMsg setMsgInfo(String msgInfo) {
        this.msgInfo = msgInfo;
        return this;
    }

    public boolean isSuccess() {
        return success;
    }

    public CheckMsg setSuccess(boolean success) {
        this.success = success;
        return this;
    }

    public Object getData() {
        return data;
    }

    public CheckMsg setData(Object data ) {
        this.data = data;
        return this;
    }

    /**
     * 校验成功时执行回调，并返回回调给出的结果。
     *
     * @param callback 后续动作
     * @return 处理结果
     */
    public CheckMsg success(CheckCallback callback) {
        if (this.isSuccess()) {
            return callback.doCallback();
        }
        return this;
    }

    /**
     * 校验失败时执行回调，然后仍返回当前结果。
     *
     * @param callback 后续动作
     * @return 处理结果
     */
    public CheckMsg fail(CheckCallback callback) {
        if (!this.isSuccess()) {
            callback.doCallback();
        }
        return this;
    }

    /**
     * 创建失败的校验结果，并写入第一条提示。
     *
     * @param msg 提示消息
     * @return 处理结果
     */
    public static CheckMsg fail(String... msg) {
        CheckMsg check = new CheckMsg();
        check.setSuccess(false);
        if (msg != null && msg.length > 0) {
            check.setMsgInfo(msg[0]);
        }
        return check;
    }

    /**
     * 创建成功的校验结果，并写入第一条提示。
     *
     * @param msg 提示消息
     * @return 处理结果
     */
    public static CheckMsg success(String... msg) {
        CheckMsg check = new CheckMsg();
        check.setSuccess(true);
        if (msg != null && msg.length > 0) {
            check.setMsgInfo(msg[0]);
        }
        return check;
    }

    /**
     * Check回调。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/20 16:58
     */

    public static interface CheckCallback {
        /**
         * 执行校验后的后续动作。
         *
         * @return 继续使用的校验结果
         */
        CheckMsg doCallback();
    }

}
