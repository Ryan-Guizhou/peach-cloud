package com.peach.initialize.constant;

/**
 * InitializeHandlerType相关类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/16 14:57
 */
public final class InitializeHandlerType {

    private InitializeHandlerType() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 通过 InitializingBean 执行的初始化项标识。
     */
    public static final String APP_INITIALIZING_BEAN = "APP_INITIALIZING_BEAN";

    /**
     * 命令行启动回调的初始化项标识。
     */
    public static final String APP_COMMAND_LINE_RUNNER = "APP_COMMAND_LINE_RUNNER";

    /**
     * 组件构造后回调的初始化项标识。
     */
    public static final String APP_POSTCNSTRUCT = "APP_POSTCONSTRUCT";

    /**
     * 应用事件监听器的初始化项标识。
     */
    public static final String APP_EVENT_LISTENER = "APP_EVENT_LISTENER";
}
