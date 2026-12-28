package com.peach.openfeign.support;

import com.peach.openfeign.config.PeachOpenfeignProperties;
import feign.RetryableException;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * PeachOpenFeign重试策略。
 * 策略只对配置允许的 HTTP 方法、状态码和异常类型生效，避免对写操作或
 * 非瞬时故障做隐式重复提交。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 15:30
 */
public class PeachOpenfeignRetryPolicy {

    private final PeachOpenfeignProperties.RetryOptions retry;

    private final Set<String> methods = new HashSet<String>();

    private final Set<Integer> statuses = new HashSet<Integer>();

    private final Set<String> exceptions = new HashSet<String>();

    /**
     * 初始化重试方法与失败条件。
     *
     * @param properties 组件配置
     */
    public PeachOpenfeignRetryPolicy(PeachOpenfeignProperties properties) {
        this.retry = properties.getRetry();
        if (retry.getMethods() != null) {
            for (String method : retry.getMethods()) {
                if (method != null) {
                    methods.add(method.trim().toUpperCase(Locale.ROOT));
                }
            }
        }
        if (retry.getStatuses() != null) {
            statuses.addAll(retry.getStatuses());
        }
        if (retry.getExceptions() == null) {
            return;
        }
        for (String exception : retry.getExceptions()) {
            if (exception != null && !exception.isBlank()) {
                exceptions.add(exception.trim());
            }
        }
    }

    public boolean isEnabled() {
        return retry.isEnabled();
    }

    public int getMaxAttempts() {
        return Math.max(1, retry.getMaxAttempts());
    }

    public long getInitialIntervalMillis() {
        return Math.max(0L, retry.getInitialIntervalMillis());
    }

    public long getMaxIntervalMillis() {
        return Math.max(getInitialIntervalMillis(), retry.getMaxIntervalMillis());
    }

    public double getMultiplier() {
        return retry.getMultiplier() <= 0d ? 1.0d : retry.getMultiplier();
    }

    public Set<String> getMethods() {
        return methods;
    }

    public Set<Integer> getStatuses() {
        return statuses;
    }

    /**
     * 判断响应状态是否允许重试。
     *
     * @param method 调用方法
     * @param status 当前状态
     * @return 当前状态是否允许重试
     */
    public boolean canRetryStatus(String method, int status) {
        return isEnabled()
                && methods.contains(normalizeMethod(method))
                && statuses.contains(status);
    }

    /**
     * 判断异常类型是否允许重试。
     *
     * @param throwable 原始失败
     * @return 当前异常是否允许重试
     */
    public boolean canRetryException(Throwable throwable) {
        if (!isEnabled() || throwable == null) {
            return false;
        }
        if (throwable instanceof RetryableException retryableException) {
            // 网络异常不表示请求未到达服务端，重试必须同时满足 HTTP 方法白名单。
            return retryableException.request() != null
                    && retryableException.request().httpMethod() != null
                    && methods.contains(normalizeMethod(retryableException.request().httpMethod().name()));
        }
        Class<?> current = throwable.getClass();
        while (current != null) {
            if (exceptions.contains(current.getName())) {
                return true;
            }
            current = current.getSuperclass();
        }
        return false;
    }

    private String normalizeMethod(String method) {
        return method == null ? "" : method.trim().toUpperCase(Locale.ROOT);
    }
}
