package com.peach.common.exception;

/**
 * 请求参数不合法时抛出。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/11 10:26
 */
public class IllegalParamExceprion extends RuntimeException {

    private final String msg;

    private final String language;


    /**
     * 使用消息和语言构造参数异常。
     *
     * @param message 异常消息
     * @param language 语言标识
     */
    public IllegalParamExceprion(String message,String language) {
        super(message);
        this.language = language;
        this.msg = message;
    }


    @Override
    public String toString() {
        return msg;
    }
}
