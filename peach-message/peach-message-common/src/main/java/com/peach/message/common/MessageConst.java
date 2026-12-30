package com.peach.message.common;

import com.peach.common.constant.MessageApiConstant;

/**
 * 消息模块常量。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/23 14:45
 */
public final class MessageConst {

    /** 配置发布完成后通知客户端刷新的事件类型。 */
    public static final String SETTINGS_CHANGED = "SETTINGS_CHANGED";

    private MessageConst() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 消息模块在平台中的编码。
     */
    public static final String MODULE_CODE = "MESSAGE";

    /**
     * 客户端建立实时消息连接的端点。
     */
    public static final String WEBSOCKET_ENDPOINT = MessageApiConstant.WEBSOCKET_ENDPOINT;

    /**
     * 跨实例分发推送消息的 Redis 主题。
     */
    public static final String WEBSOCKET_REDIS_TOPIC = "peach:message:websocket:push";

    /**
     * 未指定推送通道时的默认值。
     */
    public static final String DEFAULT_WEBSOCKET_CHANNEL = "message";
}
