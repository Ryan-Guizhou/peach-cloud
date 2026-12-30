package com.peach.openfeign.constant;

import com.peach.common.constant.PubCommonConst;
import java.util.List;

/**
 * PeachOpenFeign常量。
 * 集中定义服务间调用需要传播的 RequestId、重试默认值与异常响应文案。
 * 该类只提供跨组件共享的稳定值，不承载动态配置或业务决策逻辑。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 15:30
 */
public final class PeachOpenfeignConstants {

    private PeachOpenfeignConstants() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 透传请求追踪标识的头名称。
     */
    public static final String HEADER_REQUEST_ID = PubCommonConst.HEADER_REQUEST_ID;

    /**
     * 读取调用方身份凭证的请求头。
     */
    public static final String HEADER_AUTHORIZATION = PubCommonConst.HEADER_AUTHORIZATION;

    /**
     * 转交下游授权信息的请求头。
     */
    public static final String HEADER_RELAY_AUTHORIZATION = "X-Peach-Relay-Authorization";

    /**
     * 允许透传的请求标识长度上限。
     */
    public static final int MAX_REQUEST_ID_LENGTH = 128;

    /**
     * 授权头长度上限。
     */
    public static final int MAX_AUTHORIZATION_LENGTH = 4096;

    /**
     * 服务同源凭证长度上限。
     */
    public static final int MAX_SAME_TOKEN_LENGTH = 4096;

    /**
     * 默认允许重试的只读方法。
     */
    public static final List<String> DEFAULT_RETRY_READ_METHODS = List.of(
            PubCommonConst.REQUEST_GET,
            PubCommonConst.REQUEST_HEAD
    );

    /**
     * 默认允许重试的响应状态集合。
     */
    public static final List<Integer> DEFAULT_RETRYABLE_STATUSES = List.of(
            429,
            503,
            504
    );

    /**
     * 默认允许重试的异常集合。
     */
    public static final List<String> DEFAULT_RETRYABLE_EXCEPTIONS = List.of(
            "java.net.ConnectException",
            "java.net.SocketTimeoutException",
            "java.net.UnknownHostException",
            "feign.RetryableException"
    );

    /**
     * 启用生产约束的默认环境名。
     */
    public static final List<String> DEFAULT_PRODUCTION_PROFILES = List.of(
            "prod",
            "production",
            "docker"
    );

    /**
     * 上传内容超限的错误提示。
     */
    public static final String MESSAGE_UPLOAD_TOO_LARGE = "上传文件过大，请改用直传方案";

    /**
     * 拼接服务不可用提示的后缀。
     */
    public static final String MESSAGE_SERVICE_UNAVAILABLE_SUFFIX = "服务暂不可用，请稍后重试";

    /**
     * 标识调用已降级的消息前缀。
     */
    public static final String MESSAGE_SERVICE_DEGRADED_PREFIX = "服务降级：";

}
