package com.peach.message.websocket;

import com.alibaba.fastjson.JSON;
import com.peach.message.common.enums.MessageEnum;
import com.peach.message.dto.WebSocketMessageDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * WebSocket Redis订阅处理器。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/23 14:45
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisWebSocketSubscriber implements MessageListener {

    private final WebSocketSessionManager sessionManager;

    @Override
    public void onMessage(Message message, byte[] pattern) {
        WebSocketMessageDTO pushMessage;
        try {
            byte[] body = message.getBody();
            if (body.length > 0 && body[0] == '"') {
                pushMessage = JSON.parseObject(JSON.parseObject(body, String.class), WebSocketMessageDTO.class);
            } else {
                pushMessage = JSON.parseObject(body, WebSocketMessageDTO.class);
            }
        } catch (Exception e) {
            log.error("Deserialize WebSocket push message failed, reason={}", e.getClass().getSimpleName());
            return;
        }
        if (pushMessage == null) {
            return;
        }
        String jsonMsg = JSON.toJSONString(pushMessage);
        MessageEnum.WsPushMode mode = pushMessage.getMode() == null
                ? MessageEnum.WsPushMode.SINGLE : pushMessage.getMode();
        if (MessageEnum.WsPushMode.BROADCAST.equals(mode)) {
            sessionManager.broadcastAll(jsonMsg);
            return;
        }
        List<String> userIds = pushMessage.getUserIds();
        if (userIds != null && !userIds.isEmpty()) {
            for (String userId : userIds) {
                if (pushMessage.getPayload() instanceof Map<?, ?> payload && payload.get("orgId") instanceof String orgId) {
                    sessionManager.pushToUserInOrg(userId, orgId, jsonMsg);
                } else {
                    sessionManager.pushToUser(userId, jsonMsg);
                }
            }
        }
        List<String> channels = pushMessage.getChannels();
        if (channels != null && !channels.isEmpty()) {
            for (String channel : channels) {
                sessionManager.pushToChannel(channel, jsonMsg);
            }
        }
    }
}
