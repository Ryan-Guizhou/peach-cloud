package com.peach.common.constant;

/**
 * 服务间调用使用的路径前缀。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/18 17:21
 */
public final class ServicePathConstant {

    private ServicePathConstant() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 服务间路径使用的斜杠分隔。
     */
    public static final String PATH_PREFIX = "/";

    /**
     * 服务间接口路径中的 external 段。
     */
    private static final String EXTERNAL = "external";

    /**
     * 认证服务对外调用前缀。
     */
    public static final String AUTH_PATH_SERVICE = PATH_PREFIX + "auth" + PATH_PREFIX + EXTERNAL;

    /**
     * 监控服务对外调用前缀。
     */
    public static final String MONITOR_PATH_SERVICE = PATH_PREFIX + "monitor" + PATH_PREFIX + EXTERNAL;

    /**
     * 文件服务对外调用前缀。
     */
    public static final String FILE_PATH_SERVICE = PATH_PREFIX + "fileservice" + PATH_PREFIX + EXTERNAL;

    /**
     * 消息服务对外调用前缀。
     */
    public static final String MESSAGE_PATH_SERVICE = PATH_PREFIX + "message" + PATH_PREFIX + EXTERNAL;

    /**
     * 配置服务对外调用前缀。
     */
    public static final String SETTING_PATH_SERVICE = PATH_PREFIX + "setting" + PATH_PREFIX + EXTERNAL;

    /**
     * 调度服务对外调用前缀。
     */
    public static final String SCHEDULED_PATH_SERVICE = PATH_PREFIX + "scheduled" + PATH_PREFIX + EXTERNAL;

    /**
     * 代码生成服务对外调用前缀。
     */
    public static final String GENERATOR_PATH_SERVICE = PATH_PREFIX + "generator" + PATH_PREFIX + EXTERNAL;
}
