package com.peach.message.service.impl;

import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.common.PageResult;
import com.peach.common.audit.AuditContext;
import com.peach.common.constant.PubCommonConst;
import com.peach.common.response.Response;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.common.util.desensitize.DesensitizeUtil;
import com.peach.message.common.MessageCategoryConfig;
import com.peach.message.common.enums.MessageEnum;
import com.peach.message.dao.SiteMessageDao;
import com.peach.message.dto.MessagePublishDTO;
import com.peach.message.dto.MessageReadDTO;
import com.peach.message.dto.MessageRevokeDTO;
import com.peach.message.entity.SiteMessageDO;
import com.peach.message.qo.SiteMessageQO;
import com.peach.message.service.IMessageService;
import com.peach.message.service.IWebSocketPushService;
import com.peach.message.vo.SiteMessageVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 消息服务实现。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/23 14:45
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Validated
public class MessageServiceImpl implements IMessageService {

    private final SiteMessageDao siteMessageDao;

    private final IWebSocketPushService webSocketPushService;

    private final ObjectProvider<IMessageService> self;

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Response publish(MessagePublishDTO data) {
        Response validationError = validatePublishRequest(data);
        if (validationError != null) {
            return validationError;
        }
        boolean persistent = data.getPersistent() == null || data.getPersistent();
        boolean realtime = data.getRealtime() == null || data.getRealtime();
        List<SiteMessageDO> messages = buildPersistentMessages(data, persistent);
        if (!messages.isEmpty()) {
            siteMessageDao.batchInsert(messages);
        }
        if (realtime) {
            dispatchRealtimeNotifications(data, messages);
        }
        return Response.success(messages);
    }

    /**
     * 校验当前支持的接收人类型和接收人集合，失败返回业务响应。
     *
     * @param data 当前业务发布命令
     * @return 校验失败响应；命令合法时为空
     */
    private Response validatePublishRequest(MessagePublishDTO data) {
        MessageEnum.ReceiverType receiverType = data.getReceiverType() == null
                ? MessageEnum.ReceiverType.USER : data.getReceiverType();
        if (!MessageEnum.ReceiverType.USER.equals(receiverType)) {
            return Response.businessResponse("当前仅支持 USER 接收人类型");
        }
        if (data.getReceiverIds() == null || data.getReceiverIds().isEmpty()) {
            return Response.paramError("接收人ID列表不能为空");
        }
        return null;
    }

    /**
     * 仅在要求持久化时为有效接收人构造站内信，跳过空接收人。
     *
     * @param data 当前业务发布命令
     * @param persistent 是否要求持久化
     * @return 待持久化的消息集合，非持久化请求返回空集合
     */
    private List<SiteMessageDO> buildPersistentMessages(MessagePublishDTO data, boolean persistent) {
        List<SiteMessageDO> messages = new ArrayList<>();
        if (!persistent) {
            return messages;
        }
        for (String receiverId : data.getReceiverIds()) {
            if (StringUtils.isNotBlank(receiverId)) {
                messages.add(buildSiteMessage(data, receiverId));
            }
        }
        return messages;
    }

    /**
     * 按已持久化消息通知接收人并刷新未读数，临时消息仅发送在线提醒。
     *
     * @param data 当前业务发布命令
     * @param messages 已构造的接收人消息
     */
    private void dispatchRealtimeNotifications(MessagePublishDTO data, List<SiteMessageDO> messages) {
        if (!messages.isEmpty()) {
            for (SiteMessageDO message : messages) {
                pushMessageCreated(message.getReceiverId(), data, message);
                pushUnreadCountChanged(message.getReceiverId(), null, message.getMessageType());
            }
            return;
        }
        for (String receiverId : data.getReceiverIds()) {
            if (StringUtils.isNotBlank(receiverId)) {
                pushMessageCreated(receiverId, data, null);
            }
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Response publishMessage(MessagePublishDTO data) {
        fillMessageCategory(data, MessageEnum.MessageCategory.MESSAGE, MessageEnum.MessageSourceType.MESSAGE);
        return self.getObject().publish(data);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Response publishAnnouncement(MessagePublishDTO data) {
        fillMessageCategory(data, MessageEnum.MessageCategory.ANNOUNCEMENT, MessageEnum.MessageSourceType.ANNOUNCEMENT);
        return self.getObject().publish(data);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Response publishTodo(MessagePublishDTO data) {
        fillMessageCategory(data, MessageEnum.MessageCategory.TODO, MessageEnum.MessageSourceType.TODO);
        return self.getObject().publish(data);
    }

    @Override
    public Response pageList(SiteMessageQO qo) {
        qo.setOrgId(AuditContext.requireOrgId());
        qo.setSendStatus("SENT");
        PageInfo<SiteMessageVO> pageInfo = PageMethod.startPage(qo.getPageNum(), qo.getPageSize())
                .doSelectPageInfo(() -> siteMessageDao.selectByQO(qo));
        return Response.success(new PageResult<SiteMessageVO>(pageInfo.getList(), pageInfo.getTotal()));
    }

    @Override
    public Response unreadCount(String receiverId) {
        return unreadCount(receiverId, null, null);
    }

    @Override
    public Response unreadCount(String receiverId, String messageCategory, String messageType) {
        if (StringUtils.isBlank(receiverId)) {
            return Response.paramError("接收人ID不能为空");
        }
        return Response.success(siteMessageDao.countUnreadInOrg(receiverId, resolveMessageTypes(messageCategory), messageType, AuditContext.requireOrgId()));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Response read(MessageReadDTO data) {
        SiteMessageVO db = siteMessageDao.selectById(data.getMessageId());
        if (db == null) {
            return Response.businessResponse("站内信不存在");
        }
        if (!AuditContext.requireOrgId().equals(db.getOrgId()) || !"SENT".equals(db.getSendStatus())) {
            return Response.businessResponse("Message is unavailable");
        }
        if (StringUtils.isNotBlank(data.getReceiverId()) && !data.getReceiverId().equals(db.getReceiverId())) {
            return Response.businessResponse("无权操作该站内信");
        }
        if (!PubCommonConst.LOGIC_TRUE.equals(db.getReadFlag())) {
            SiteMessageDO update = new SiteMessageDO();
            update.setId(data.getMessageId());
            update.setReadFlag(PubCommonConst.LOGIC_TRUE);
            update.setModifyTime(DateUtil.nowTime());
            siteMessageDao.updateById(update);
            pushUnreadCountChanged(db.getReceiverId(), null, db.getMessageType());
        }
        return Response.success();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Response readAll(String receiverId) {
        return self.getObject().readAll(receiverId, null, null);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Response readAll(String receiverId, String messageCategory, String messageType) {
        if (StringUtils.isBlank(receiverId)) {
            return Response.paramError("接收人ID不能为空");
        }
        siteMessageDao.readAllInOrg(receiverId, resolveMessageTypes(messageCategory), messageType, DateUtil.nowTime(), AuditContext.requireOrgId());
        pushUnreadCountChanged(receiverId, messageCategory, messageType);
        return Response.success();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Response revoke(MessageRevokeDTO data) {
        siteMessageDao.revokeBySource(data.getSourceType(), data.getSourceCode());
        return Response.success();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Response revokeMessage(MessageRevokeDTO data) {
        data.setSourceType(MessageEnum.MessageSourceType.MESSAGE.getCode());
        return self.getObject().revoke(data);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Response revokeAnnouncement(MessageRevokeDTO data) {
        data.setSourceType(MessageEnum.MessageSourceType.ANNOUNCEMENT.getCode());
        return self.getObject().revoke(data);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public Response revokeTodo(MessageRevokeDTO data) {
        data.setSourceType(MessageEnum.MessageSourceType.TODO.getCode());
        return self.getObject().revoke(data);
    }

    /**
     * 仅为未指定的来源与消息类型填充当前业务分类的默认值。
     *
     * @param data 当前业务发布命令
     * @param messageCategory 业务消息分类
     * @param sourceType 业务来源类型
     */
    private void fillMessageCategory(MessagePublishDTO data,
                                     MessageEnum.MessageCategory messageCategory,
                                     MessageEnum.MessageSourceType sourceType) {
        if (StringUtils.isBlank(data.getSourceType())) {
            data.setSourceType(sourceType.getCode());
        }
        if (StringUtils.isBlank(data.getMessageType())) {
            List<String> types = MessageCategoryConfig.getTypes(messageCategory);
            if (types != null && !types.isEmpty()) {
                data.setMessageType(types.get(0));
            }
        }
    }

    /**
     * 从发布命令创建未读且已发送的站内信，审计归属取当前上下文。
     *
     * @param data 当前业务发布命令
     * @param receiverId 目标接收人用户ID
     * @return 待持久化的接收人消息
     */
    private SiteMessageDO buildSiteMessage(MessagePublishDTO data, String receiverId) {
        SiteMessageDO message = new SiteMessageDO();
        message.setId(UniqueIdFacade.nextId());
        message.setMessageCode(UniqueIdFacade.nextId());
        message.setReceiverId(receiverId);
        message.setTitleMessageKey(StringUtils.defaultIfBlank(data.getTitleMessageKey(), data.getTitle()));
        message.setContentMessageKey(StringUtils.defaultIfBlank(data.getContentMessageKey(), data.getContent()));
        message.setMessageType(data.getMessageType());
        message.setSourceType(StringUtils.defaultIfBlank(data.getSourceType(), data.getBizType()));
        message.setSourceCode(StringUtils.defaultIfBlank(data.getSourceCode(), data.getBizId()));
        message.setReadFlag(PubCommonConst.LOGIC_FLASE);
        message.setSendStatus(MessageEnum.SendStatus.SENT.getCode());
        message.fillCreateTime();
        return message;
    }

    /**
     * 构造新消息的在线提醒，持久化消息附带可回查的消息标识。
     *
     * @param receiverId 目标接收人用户ID
     * @param data 当前业务发布命令
     * @param message 可选的持久化消息
     */
    private void pushMessageCreated(String receiverId, MessagePublishDTO data, SiteMessageDO message) {
        Map<String, Object> payload = new HashMap<String, Object>();
        if (message != null) {
            payload.put("messageId", message.getId());
            payload.put("messageCode", message.getMessageCode());
        }
        payload.put("title", StringUtils.defaultIfBlank(data.getTitle(), data.getTitleMessageKey()));
        payload.put("content", StringUtils.defaultIfBlank(data.getContent(), data.getContentMessageKey()));
        payload.put("messageType", data.getMessageType());
        payload.put("bizType", data.getBizType());
        payload.put("bizId", data.getBizId());
        payload.put("url", data.getUrl());
        payload.put("extra", data.getExtra());
        String event = MessageEnum.WebSocketEventType.MESSAGE_CREATED.getCode();
        if (message == null) {
            webSocketPushService.pushToUser(receiverId, event, payload);
        } else {
            pushAfterCommit(receiverId, event, payload);
        }
    }

    /**
     * 按当前机构统计指定接收人的未读消息并发送计数变更提醒。
     *
     * @param receiverId 目标接收人用户ID
     * @param messageCategory 业务消息分类
     * @param messageType 消息类型过滤
     */
    private void pushUnreadCountChanged(String receiverId, String messageCategory, String messageType) {
        if (StringUtils.isBlank(receiverId)) {
            return;
        }
        long count = siteMessageDao.countUnreadInOrg(receiverId, resolveMessageTypes(messageCategory), messageType, AuditContext.requireOrgId());
        Map<String, Object> payload = new HashMap<>();
        payload.put("count", count);
        payload.put("messageCategory", messageCategory);
        payload.put("messageType", messageType);
        pushAfterCommit(receiverId, MessageEnum.WebSocketEventType.UNREAD_COUNT_CHANGED.getCode(), payload);
    }


    /**
     * 将已知消息分类转换为类型集合，空值或未知分类返回空集合。
     *
     * @param messageCategory 业务消息分类
     * @return 当前分类对应的消息类型集合
     */
    private List<String> resolveMessageTypes(String messageCategory) {
        if (StringUtils.isBlank(messageCategory)) {
            return List.of();
        }
        try {
            return MessageCategoryConfig.getTypes(MessageEnum.MessageCategory.valueOf(messageCategory));
        } catch (Exception e) {
            return List.of();
        }
    }

    /**
     * 事务提交后发送站内消息提醒，失败时保留站内记录供客户端补查。
     *
     * @param receiverId 接收人标识
     * @param event 提醒事件类型
     * @param payload 提交前组装的事件内容
     */
    private void pushAfterCommit(String receiverId, String event, Map<String, Object> payload) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    webSocketPushService.pushToUser(receiverId, event, payload);
                } catch (RuntimeException failure) {
                    log.warn("Message hint failed after commit, event={}", event, DesensitizeUtil.forLog(failure));
                }
            }
        });
    }
}
