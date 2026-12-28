package com.peach.email.quickstart.retry;

import com.peach.email.retry.RetryPolicy;

import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.MessagingException;
import jakarta.mail.SendFailedException;

/**
 * 固定延迟重试扩展示例；发送服务先筛选 RETRYABLE_BEFORE_SEND，再传入合成 MessagingException。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
public class FixedDelayRetryPolicy implements RetryPolicy {

    private final int maxAttempts;
    private final long delayMillis;

    /**
     * 设置示例重试的固定等待时间。
     *
     * @param maxAttempts 最大尝试次数
     * @param delayMillis 等待毫秒数
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    public FixedDelayRetryPolicy(int maxAttempts, long delayMillis) {
        if (maxAttempts < 1 || delayMillis < 0) {
            throw new IllegalArgumentException("Retry attempts must be positive and delay nonnegative");
        }
        this.maxAttempts = maxAttempts;
        this.delayMillis = delayMillis;
    }

    @Override
    public int getMaxAttempts() {
        return maxAttempts;
    }

    @Override
    public long computeDelayMillis(int attempt) {
        if (attempt < 1) {
            throw new IllegalArgumentException("Retry attempt must be positive");
        }
        return delayMillis;
    }

    @Override
    public boolean isRetryable(Throwable error) {
        return error instanceof MessagingException
                && !(error instanceof AuthenticationFailedException)
                && !(error instanceof SendFailedException);
    }
}
