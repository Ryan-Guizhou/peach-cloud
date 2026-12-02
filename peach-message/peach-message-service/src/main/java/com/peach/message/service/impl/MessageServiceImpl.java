package com.peach.message.service.impl;

import com.github.pagehelper.page.PageMethod;

import lombok.RequiredArgsConstructor;

import com.github.pagehelper.PageInfo;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.PageResult;
import com.peach.common.constant.PubCommonConst;
import com.peach.common.response.Response;
import com.peach.common.util.DateUtil;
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
import com.peach.common.audit.AuditContext;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.data.DataAuthorizationProvider;
import com.peach.satoken.data.AuthorizationWriteGuard;
import com.peach.satoken.data.RecordOwnership;
import com.peach.common.exception.BusinessException;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
 * @Description 消息服务实现
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements IMessageService {

    private final DataAuthorizationProvider authorizationProvider;

    private final AuthorizationWriteGuard writeGuard;

    private final SiteMessageDao siteMessageDao;

    private final IWebSocketPushService webSocketPushService;

    private final ObjectProvider<IMessageService> self;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Response publish(MessagePublishDTO data) {
        writeGuard.requireCurrent();
        authorizationProvider.authorize("MESSAGE", "PUBLISH").requireRecord(new RecordOwnership(
                AuditContext.requireTenantId(), SecurityContextHolder.get().getOrgId(), null, SecurityContextHolder.currentUserId()));
        if (data.getReceiverIds() == null || data.getReceiverIds().isEmpty() || data.getReceiverIds().size() > 1000
                || data.getReceiverIds().stream().distinct().count() != data.getReceiverIds().size()
                || siteMessageDao.countActiveReceivers(AuditContext.requireTenantId(), data.getReceiverIds()) != data.getReceiverIds().size()) {
            throw new BusinessException("Receivers must be active members of the target tenant");
        }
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
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    dispatchRealtimeNotifications(data, messages);
                }
            });
        }
        return Response.success(messages);
    }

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
    @Transactional(rollbackFor = Exception.class)
    public Response publishMessage(MessagePublishDTO data) {
        fillMessageCategory(data, MessageEnum.MessageCategory.MESSAGE, MessageEnum.MessageSourceType.MESSAGE);
        return self.getObject().publish(data);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Response publishAnnouncement(MessagePublishDTO data) {
        fillMessageCategory(data, MessageEnum.MessageCategory.ANNOUNCEMENT, MessageEnum.MessageSourceType.ANNOUNCEMENT);
        return self.getObject().publish(data);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Response publishTodo(MessagePublishDTO data) {
        fillMessageCategory(data, MessageEnum.MessageCategory.TODO, MessageEnum.MessageSourceType.TODO);
        return self.getObject().publish(data);
    }

    @Override
    public Response pageList(SiteMessageQO qo) {
        fillCurrentTenantOrg(qo);
        qo.setReceiverId(SecurityContextHolder.currentUserId());
        authorizationProvider.authorize("MESSAGE", "LIST");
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
        requireCurrentReceiver(receiverId);
        authorizationProvider.authorize("MESSAGE", "READ");
        if (StringUtils.isBlank(receiverId)) {
            return Response.paramError("接收人ID不能为空");
        }
        return Response.success(siteMessageDao.countUnread(receiverId, resolveMessageTypes(messageCategory), messageType));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Response read(MessageReadDTO data) {
        writeGuard.requireCurrent();
        requireCurrentReceiver(data.getReceiverId() == null ? SecurityContextHolder.currentUserId() : data.getReceiverId());
        authorizationProvider.authorize("MESSAGE", "READ");
        SiteMessageVO db = siteMessageDao.selectById(data.getMessageId());
        if (db == null) {
            return Response.businessResponse("站内信不存在");
        }
        if (StringUtils.isNotBlank(data.getReceiverId()) && !data.getReceiverId().equals(db.getReceiverId())) {
            return Response.businessResponse("无权操作该站内信");
        }
        if (!Objects.equals(db.getReceiverId(), SecurityContextHolder.currentUserId())
                || !Objects.equals(db.getTenantId(), AuditContext.requireTenantId())) {
            throw new BusinessException("Message does not belong to the current member");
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
    @Transactional(rollbackFor = Exception.class)
    public Response readAll(String receiverId) {
        return self.getObject().readAll(receiverId, null, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Response readAll(String receiverId, String messageCategory, String messageType) {
        writeGuard.requireCurrent();
        requireCurrentReceiver(receiverId);
        authorizationProvider.authorize("MESSAGE", "READ");
        if (StringUtils.isBlank(receiverId)) {
            return Response.paramError("接收人ID不能为空");
        }
        siteMessageDao.readAllByReceiver(receiverId, resolveMessageTypes(messageCategory), messageType, DateUtil.nowTime());
        pushUnreadCountChanged(receiverId, messageCategory, messageType);
        return Response.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Response revoke(MessageRevokeDTO data) {
        writeGuard.requireCurrent();
        var authorization = authorizationProvider.authorize("MESSAGE", "REVOKE");
        var records = siteMessageDao.lockSource(data.getSourceType(), data.getSourceCode());
        if (records.isEmpty() || records.size() > 1000) {
            throw new BusinessException("Message source is unavailable or exceeds the permitted batch size");
        }
        for (SiteMessageVO record : records) {
            authorization.requireRecord(new RecordOwnership(record.getTenantId(), record.getOrgId(),
                    record.getOrgPath(), record.getCreatorId()));
        }
        siteMessageDao.revokeBySource(data.getSourceType(), data.getSourceCode());
        return Response.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Response revokeMessage(MessageRevokeDTO data) {
        data.setSourceType(MessageEnum.MessageSourceType.MESSAGE.getCode());
        return self.getObject().revoke(data);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Response revokeAnnouncement(MessageRevokeDTO data) {
        data.setSourceType(MessageEnum.MessageSourceType.ANNOUNCEMENT.getCode());
        return self.getObject().revoke(data);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Response revokeTodo(MessageRevokeDTO data) {
        data.setSourceType(MessageEnum.MessageSourceType.TODO.getCode());
        return self.getObject().revoke(data);
    }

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
        message.fillCreateTime(SecurityContextHolder.currentUserId());
        message.setTenantId(AuditContext.requireTenantId());
        message.setOrgId(SecurityContextHolder.get().getOrgId());
        return message;
    }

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
        webSocketPushService.pushToUser(receiverId, MessageEnum.WebSocketEventType.MESSAGE_CREATED.getCode(), payload);
    }

    private void pushUnreadCountChanged(String receiverId, String messageCategory, String messageType) {
        if (StringUtils.isBlank(receiverId)) {
            return;
        }
        long count = siteMessageDao.countUnread(receiverId, resolveMessageTypes(messageCategory), messageType);
        Map<String, Object> payload = new HashMap<>();
        payload.put("count", count);
        payload.put("messageCategory", messageCategory);
        payload.put("messageType", messageType);
        webSocketPushService.pushToUser(receiverId, MessageEnum.WebSocketEventType.UNREAD_COUNT_CHANGED.getCode(), payload);
    }

    private void fillCurrentTenantOrg(SiteMessageQO qo) {
        qo.setTenantId(AuditContext.requireTenantId());
        qo.setOrgId(SecurityContextHolder.get().getOrgId());
    }


    /**
     * 要求个人消息的接收者与当前可信账号一致。
     * @param receiverId 消息接收者标识
     */
    private void requireCurrentReceiver(String receiverId) {
        if (!Objects.equals(receiverId, SecurityContextHolder.currentUserId())) {
            throw new BusinessException("Only the current member may access personal messages");
        }
    }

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
}
