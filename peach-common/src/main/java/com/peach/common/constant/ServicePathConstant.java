package com.peach.common.constant;

/**
 * 服务间调用使用的路径前缀。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/18 17:21
 */
public final class ServicePathConstant {

    public static final String ALL_PATHS = "/**";
    public static final String KNIFE4J_DOC = "/doc.html";
    public static final String SWAGGER_RESOURCES = "/swagger-resources";
    public static final String WEBJARS = "/webjars";
    public static final String SWAGGER_V2_DOCS = "/v2/api-docs";
    public static final String ACTUATOR = "/actuator";
    public static final String HEALTH = "/health";
    public static final String SSE = "/sse";
    public static final String FAVICON = "/favicon.ico";
    public static final String ACTUATOR_PATHS = ACTUATOR + ALL_PATHS;
    public static final String RELATIVE_HEALTH = "health";

    /** 网关聚合业务服务的公共前缀。 */
    public static final String GATEWAY_PREFIX = "/api";
    /** 业务服务 OpenAPI JSON 入口。 */
    public static final String OPEN_API_DOCS = "/v3/api-docs";
    /** 文件服务现行路由根路径。 */
    public static final String FILE_ROOT = "/file";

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
