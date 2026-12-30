package com.peach.common.constant;

/**
 * monitor 服务接口路径。
 *
 * @Author Peach
 * @Version 1.0.0
 * @CreateTime 2026/12/29 00:00
 */
public final class MonitorApiConstant {

    public static final String ROOT = "/monitor";
    public static final String HEALTH = "/health";
    public static final String EXTERNAL_MONITOR_PREFIX = "/external/monitor";
    public static final String ID = "/{id}";
    public static final String SNAPSHOT = "/snapshot";
    public static final String HOST = "/host";
    public static final String JVM = "/jvm";
    public static final String DATABASE = "/database";
    public static final String MIDDLEWARE = "/middleware";
    public static final String ROUTER_INFO_ROUTER_ID = "/routerInfo/{routerId}";
    public static final String ROLE_INFO_ROLE_ID = "/roleInfo/{roleId}";

    public static final String EXTERNAL_CLIENT_PREFIX = ServicePathConstant.MONITOR_PATH_SERVICE;

    private MonitorApiConstant() {
    }
}
