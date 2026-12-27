package com.peach.common.exception;

/**
 * 获取或释放锁失败时抛出。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/11 10:25
 */
public class LockException extends RuntimeException {

    private final String language;

    private final String msg;


    /**
     * 使用消息和语言构造锁异常。
     *
     * @param message 异常消息
     * @param language 语言标识
     */
    public LockException(String message,String language) {
        super(message);
        this.language = language;
        this.msg = message;
    }


    @Override
    public String toString() {
        return msg;
    }
}
