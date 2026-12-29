package com.peach.message.service;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.response.Response;
import com.peach.message.dto.MessagePublishDTO;
import com.peach.message.dto.MessageReadDTO;
import com.peach.message.dto.MessageRevokeDTO;
import com.peach.message.qo.SiteMessageQO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 发布和撤销普通消息、公告与待办，按接收人查询站内信、统计未读数并标记已读。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/23 14:45
 */
public interface IMessageService {

    /**
     * 发布消息
     *
     * @param data 消息发布DTO
     * @return 响应结果
     */
    Response publish(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid MessagePublishDTO data);

    /**
     * 发布普通消息
     *
     * @param data 消息发布DTO
     * @return 响应结果
     */
    Response publishMessage(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid MessagePublishDTO data);

    /**
     * 发布公告
     *
     * @param data 消息发布DTO
     * @return 响应结果
     */
    Response publishAnnouncement(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid MessagePublishDTO data);

    /**
     * 发布待办
     *
     * @param data 消息发布DTO
     * @return 响应结果
     */
    Response publishTodo(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid MessagePublishDTO data);

    /**
     * 分页查询站内信
     *
     * @param qo 查询对象
     * @return 响应结果
     */
    Response pageList(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid SiteMessageQO qo);

    /**
     * 查询未读数
     *
     * @param receiverId 接收人ID
     * @return 响应结果
     */
    Response unreadCount(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String receiverId);

    /**
     * 按分类查询未读数
     *
     * @param receiverId 接收人ID
     * @param messageCategory 消息大类
     * @param messageType 消息小类
     * @return 响应结果
     */
    Response unreadCount(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String receiverId,
            String messageCategory,
            String messageType);

    /**
     * 标记消息已读
     *
     * @param data 已读DTO
     * @return 响应结果
     */
    Response read(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid MessageReadDTO data);

    /**
     * 全部标记已读
     *
     * @param receiverId 接收人ID
     * @return 响应结果
     */
    Response readAll(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String receiverId);

    /**
     * 按分类全部标记已读
     *
     * @param receiverId 接收人ID
     * @param messageCategory 消息大类
     * @param messageType 消息小类
     * @return 响应结果
     */
    Response readAll(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String receiverId,
            String messageCategory,
            String messageType);

    /**
     * 按来源撤销消息
     *
     * @param data 撤销DTO
     * @return 响应结果
     */
    Response revoke(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid MessageRevokeDTO data);

    /**
     * 撤销普通消息
     *
     * @param data 撤销DTO
     * @return 响应结果
     */
    Response revokeMessage(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid MessageRevokeDTO data);

    /**
     * 撤销公告
     *
     * @param data 撤销DTO
     * @return 响应结果
     */
    Response revokeAnnouncement(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid MessageRevokeDTO data);

    /**
     * 撤销待办
     *
     * @param data 撤销DTO
     * @return 响应结果
     */
    Response revokeTodo(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid MessageRevokeDTO data);
}
