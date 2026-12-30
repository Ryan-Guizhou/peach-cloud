package com.peach.setting.service.impl;

import com.alibaba.fastjson.JSON;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.message.common.MessageConst;
import com.peach.message.common.enums.MessageEnum;
import com.peach.message.dto.WebSocketMessageDTO;
import com.peach.redis.tool.RedisDao;
import com.peach.setting.dao.NoticePublicationDao;
import com.peach.setting.vo.NoticeRecipientVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;

/**
 * 以接收记录作为可重试触达事实源；在线通知不承诺客户端已收到。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:39
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Validated
public class NoticeDispatchService {

    private final RedisDao redis;

    private final NoticePublicationDao dao;

    /**
     * 在独立事务内领取待触达记录并逐条发送，单条失败只记录延后重试，不回滚其他已发送结果。
     *
     * @return 是否存在需要后续补偿的失败记录
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW,
            isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public boolean dispatch() {
        boolean failed = false;
        for (NoticeRecipientVO recipient : dao.selectPendingDelivery()) {
            try {
                notifyUser(recipient.getUserId(), recipient.getEventType(), recipient.getPublicationId(), recipient.getOrgId());
                dao.markDelivered(recipient.getPublicationId(), recipient.getOrgId(), recipient.getUserId(), recipient.getEventType());
            } catch (RuntimeException exception) {
                dao.markDeliveryFailure(recipient.getPublicationId(), recipient.getOrgId(), recipient.getUserId());
                log.warn("Notice delivery failed, publicationId={}, reason={}",
                        recipient.getPublicationId(), exception.getClass().getSimpleName());
                failed = true;
            }
        }
        return !failed;
    }

    /**
     * 只发送变更标识，接收端回查权限受控接口获取正文和统计。
     */
    public void notifyUser(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String userId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String eventType,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String publicationId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String orgId) {
        WebSocketMessageDTO event = new WebSocketMessageDTO();
        event.setMode(MessageEnum.WsPushMode.SINGLE);
        event.setType(eventType);
        event.setUserIds(List.of(userId));
        event.setPayload(Map.of("publicationId", publicationId, "orgId", orgId));
        event.setTimestamp(System.currentTimeMillis());
        redis.convertAndSend(MessageConst.WEBSOCKET_REDIS_TOPIC, JSON.toJSONString(event));
    }
}
