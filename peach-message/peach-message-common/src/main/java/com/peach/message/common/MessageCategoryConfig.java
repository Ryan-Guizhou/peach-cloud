package com.peach.message.common;

import com.peach.message.common.enums.MessageEnum;

import java.util.List;

/**
 * 消息大类与小类映射配置。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/23 15:26
 */
public class MessageCategoryConfig {

    /**
     * 归入普通消息的业务类型。
     */
    private static final List<String> MESSAGE_TYPES = List.of(
            MessageEnum.MessageType.SYSTEM.getCode(),
            MessageEnum.MessageType.NOTICE.getCode(),
            MessageEnum.MessageType.CUSTOM.getCode()
    );

    /**
     * 归入公告的业务类型。
     */
    private static final List<String> ANNOUNCEMENT_TYPES = List.of(
            "INFO",
            "WARNING",
            "MAINTENANCE",
            "PROMOTION"
    );

    /**
     * 归入待办的业务类型。
     */
    private static final List<String> TODO_TYPES = List.of(
            MessageEnum.MessageType.APPROVAL.getCode(),
            MessageEnum.MessageType.TASK.getCode()
    );

    private MessageCategoryConfig() {
    }

    /**
     * 读取消息分类包含的类型。
     *
     * @param category 消息类别
     * @return 消息类型列表
     */
    public static List<String> getTypes(MessageEnum.MessageCategory category) {
        if (MessageEnum.MessageCategory.MESSAGE.equals(category)) {
            return MESSAGE_TYPES;
        }
        if (MessageEnum.MessageCategory.ANNOUNCEMENT.equals(category)) {
            return ANNOUNCEMENT_TYPES;
        }
        if (MessageEnum.MessageCategory.TODO.equals(category)) {
            return TODO_TYPES;
        }
        return List.of();
    }
}
