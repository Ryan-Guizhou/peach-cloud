package com.peach.setting.service.impl;

import com.alibaba.fastjson.JSON;
import com.peach.message.common.enums.MessageEnum;
import com.peach.message.dto.WebSocketMessageDTO;
import com.peach.redis.tool.RedisTextDao;
import com.peach.setting.dao.NoticePublicationDao;
import com.peach.setting.vo.NoticeRecipientVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 以接收记录作为可重试触达事实源；在线通知不承诺客户端已收到。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:39
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NoticeDispatchService {
    private final NoticePublicationDao dao;
    private final RedisTextDao redis;

    /** 有界发送待发布或撤回事件，失败保留重试状态。 */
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

    /** 只发送变更标识，接收端回查权限受控接口获取正文和统计。 */
    public void notifyUser(String userId, String eventType, String publicationId, String orgId) {
        WebSocketMessageDTO event = new WebSocketMessageDTO();
        event.setMode(MessageEnum.WsPushMode.SINGLE);
        event.setType(eventType);
        event.setUserIds(List.of(userId));
        event.setPayload(Map.of("publicationId", publicationId, "orgId", orgId));
        event.setTimestamp(System.currentTimeMillis());
        redis.publish("peach:message:websocket:push", JSON.toJSONString(event));
    }
}
