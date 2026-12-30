package com.peach.common.constant;

/**
 * message 服务接口路径。
 *
 * @Author Peach
 * @Version 1.0.0
 * @CreateTime 2026/12/29 00:00
 */
public final class MessageApiConstant {

    public static final String ROOT = "/message";
    public static final String EXTERNAL_PREFIX = ServicePathConstant.MESSAGE_PATH_SERVICE;
    public static final String HEALTH = "/health";
    public static final String PUBLISH = "/publish";
    public static final String PUBLISH_MESSAGE = "/publish/message";
    public static final String PUBLISH_ANNOUNCEMENT = "/publish/announcement";
    public static final String PUBLISH_TODO = "/publish/todo";
    public static final String REVOKE = "/revoke";
    public static final String REVOKE_MESSAGE = "/revoke/message";
    public static final String REVOKE_ANNOUNCEMENT = "/revoke/announcement";
    public static final String REVOKE_TODO = "/revoke/todo";
    public static final String QUERY = "/query";
    public static final String MESSAGE = "/message";
    public static final String ANNOUNCEMENT = "/announcement";
    public static final String TODO = "/todo";
    public static final String PAGE_LIST = "/pageList";
    public static final String UNREAD_COUNT = "/unread-count";
    public static final String MESSAGE_UNREAD_COUNT = "/message/unread-count";
    public static final String ANNOUNCEMENT_UNREAD_COUNT = "/announcement/unread-count";
    public static final String TODO_UNREAD_COUNT = "/todo/unread-count";
    public static final String MESSAGE_ID_READ = "/{messageId}/read";
    public static final String READ_ALL = "/read-all";
    public static final String MESSAGE_READ_ALL = "/message/read-all";
    public static final String ANNOUNCEMENT_READ_ALL = "/announcement/read-all";
    public static final String TODO_READ_ALL = "/todo/read-all";

    public static final String WEBSOCKET_ENDPOINT = "/webSocket/message";

    private MessageApiConstant() {
    }
}
