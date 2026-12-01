package com.peach.common.constant;

/**
 * Feign 客户端使用的 contextId。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 16:52
 */
public final class ServiceContextConstant {

    private ServiceContextConstant() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 认证服务 Feign 客户端的 contextId。
     */
    public static final String AUTH_SERVICE_CONTEXT = "authFeignClient";

    /**
     * 监控服务 Feign 客户端的 contextId。
     */
    public static final String MONITOR_SERVICE_CONTEXT = "monitorFeignClient";

    /**
     * 文件服务 Feign 客户端的 contextId。
     */
    public static final String FILE_SERVICE_CONTEXT = "fileFeignClient";

    /**
     * 消息服务 Feign 客户端的 contextId。
     */
    public static final String MESSAGE_SERVICE_CONTEXT = "messageFeignClient";

    /**
     * 配置服务 Feign 客户端的 contextId。
     */
    public static final String SETTING_SERVICE_CONTEXT = "settingFeginClient";

    /**
     * 代码生成服务 Feign 客户端的 contextId。
     */
    public static final String GENERATOR_SERVICE_CONTEXT = "generatorFeginClient";

    /**
     * 调度服务 Feign 客户端的 contextId。
     */
    public static final String SCHEDULED_SERVICE_CONTEXT = "scheduledFeginClient";

}
