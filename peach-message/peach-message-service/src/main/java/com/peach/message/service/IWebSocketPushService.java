package com.peach.message.service;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.message.dto.WebSocketMessageDTO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

/**
 * 通过 WebSocket 向指定用户推送事件或向所有用户广播。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/23 14:45
 */
public interface IWebSocketPushService {

    /**
     * 发布推送消息
     *
     * @param message 推送消息
     */
    void publish(@Valid WebSocketMessageDTO message);

    /**
     * 推送给指定用户
     *
     * @param userId 用户ID
     * @param type 事件类型
     * @param payload 消息体
     */
    void pushToUser(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String userId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String type,
            Object payload);

    /**
     * 广播给全部在线用户
     *
     * @param type 事件类型
     * @param payload 消息体
     */
    void broadcast(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String type, Object payload);
}
