package com.peach.common.constant;

/**
 * 注册到注册中心的服务名。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/18 17:21
 */
public final class ServiceNameConstant {

    private ServiceNameConstant() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 认证服务在注册中心的服务名。
     */
    public static final String AUTH_SERVICE = "peach-auth";

    /**
     * 监控服务在注册中心的服务名。
     */
    public static final String MONITOR_SERVICE = "peach-monitor";

    /**
     * 文件服务在注册中心的服务名。
     */
    public static final String FILE_SERVICE = "peach-fileservice";

    /**
     * 消息服务在注册中心的服务名。
     */
    public static final String MESSAGE_SERVICE = "peach-message";

    /**
     * 配置服务在注册中心的服务名。
     */
    public static final String SETTING_SERVICE = "peach-setting";

    /**
     * 代码生成服务在注册中心的服务名。
     */
    public static final String GENERAOTR_SERVICE = "peach-generator";

    /**
     * 调度服务在注册中心的服务名。
     */
    public static final String SCHEDULED_SERVICE = "peach-scheduled";





}
