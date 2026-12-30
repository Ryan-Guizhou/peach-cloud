package com.peach.message.rest.internal;

import com.peach.common.constant.MessageApiConstant;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.response.Response;

import com.peach.message.common.MessageCategoryConfig;
import com.peach.message.common.enums.MessageEnum;
import com.peach.message.dto.MessageReadDTO;
import com.peach.message.qo.SiteMessageQO;
import com.peach.message.service.IMessageService;
import com.peach.satoken.context.SecurityContextHolder;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.apache.commons.lang3.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.constraints.NotBlank;

/**
 * 站内信接口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/23 14:45
 */
@Validated
@RestController
@RequestMapping(MessageApiConstant.ROOT)
@Tag(name = "站内信接口", description = "站内信接口")
@RequiredArgsConstructor
public class MessageController {

    /**
     * 连接缺少登录身份时的提示。
     */
    private static final String USER_NOT_LOGGED_IN_MESSAGE = "当前用户未登录";

    private final IMessageService messageService;

    /**
     * 分页查询当前用户收到的站内信。
     *
     * @param pageNum 页码，从一开始
     * @param pageSize 每页条数
     * @param readFlag 已读状态，省略时查询全部状态
     * @return 站内信分页结果
     */
    @GetMapping(MessageApiConstant.QUERY)
    @Operation(summary = "查询站内信列表")
    public Response query(@RequestParam(value = "pageNum", required = false, defaultValue = "1") Integer pageNum,

                          @RequestParam(value = "pageSize", required = false, defaultValue = "20") Integer pageSize,
                          @RequestParam(value = "readFlag", required = false) Integer readFlag) {
        String userId = SecurityContextHolder.currentUserId();
        if (StringUtils.isBlank(userId)) {
            return Response.businessResponse(USER_NOT_LOGGED_IN_MESSAGE);
        }
        SiteMessageQO qo = new SiteMessageQO();
        qo.setPageNum(pageNum);
        qo.setPageSize(pageSize);
        qo.setReceiverId(userId);
        qo.setReadFlag(readFlag);
        return messageService.pageList(qo);
    }

    @GetMapping(MessageApiConstant.MESSAGE)
    @Operation(summary = "查询消息列表")
    public Response queryMessage(@RequestParam(value = "pageNum", required = false, defaultValue = "1") Integer pageNum,

                                 @RequestParam(value = "pageSize", required = false, defaultValue = "20") Integer pageSize,
                                 @RequestParam(value = "readFlag", required = false) Integer readFlag,
                                 @RequestParam(value = "messageType", required = false) String messageType) {
        return queryByCategory(MessageEnum.MessageCategory.MESSAGE.getCode(), messageType, pageNum, pageSize, readFlag);
    }

    @GetMapping(MessageApiConstant.ANNOUNCEMENT)
    @Operation(summary = "查询公告列表")
    public Response queryAnnouncement(@RequestParam(value = "pageNum", required = false, defaultValue = "1") Integer pageNum,

                                      @RequestParam(value = "pageSize", required = false, defaultValue = "20") Integer pageSize,
                                      @RequestParam(value = "readFlag", required = false) Integer readFlag,
                                      @RequestParam(value = "messageType", required = false) String messageType) {
        return queryByCategory(MessageEnum.MessageCategory.ANNOUNCEMENT.getCode(), messageType, pageNum, pageSize, readFlag);
    }

    @GetMapping(MessageApiConstant.TODO)
    @Operation(summary = "查询待办列表")
    public Response queryTodo(@RequestParam(value = "pageNum", required = false, defaultValue = "1") Integer pageNum,

                              @RequestParam(value = "pageSize", required = false, defaultValue = "20") Integer pageSize,
                              @RequestParam(value = "readFlag", required = false) Integer readFlag,
                              @RequestParam(value = "messageType", required = false) String messageType) {
        return queryByCategory(MessageEnum.MessageCategory.TODO.getCode(), messageType, pageNum, pageSize, readFlag);
    }

    @PostMapping(MessageApiConstant.PAGE_LIST)
    @Operation(summary = "分页查询站内信")
    public Response queryPage(@Valid @RequestBody SiteMessageQO qo) {
        return messageService.pageList(qo);
    }

    /**
     * 统计当前用户的未读站内信。
     *
     * @return 未读消息数量
     */
    @GetMapping(MessageApiConstant.UNREAD_COUNT)
    @Operation(summary = "查询未读数")
    public Response queryUnreadCount() {
        String userId = SecurityContextHolder.currentUserId();
        if (StringUtils.isBlank(userId)) {
            return Response.businessResponse(USER_NOT_LOGGED_IN_MESSAGE);
        }
        return messageService.unreadCount(userId);
    }

    @GetMapping(MessageApiConstant.MESSAGE_UNREAD_COUNT)
    @Operation(summary = "查询消息未读数")
    public Response queryMessageUnreadCount(@RequestParam(value = "messageType", required = false) String messageType) {
        return queryUnreadCountByCategory(MessageEnum.MessageCategory.MESSAGE.getCode(), messageType);
    }

    @GetMapping(MessageApiConstant.ANNOUNCEMENT_UNREAD_COUNT)
    @Operation(summary = "查询公告未读数")
    public Response queryAnnouncementUnreadCount(@RequestParam(value = "messageType", required = false) String messageType) {
        return queryUnreadCountByCategory(MessageEnum.MessageCategory.ANNOUNCEMENT.getCode(), messageType);
    }

    @GetMapping(MessageApiConstant.TODO_UNREAD_COUNT)
    @Operation(summary = "查询待办未读数")
    public Response queryTodoUnreadCount(@RequestParam(value = "messageType", required = false) String messageType) {
        return queryUnreadCountByCategory(MessageEnum.MessageCategory.TODO.getCode(), messageType);
    }

    /**
     * 标记当前用户接收的站内信为已读，未登录时返回统一业务响应。
     *
     * @param messageId 站内信 ID
     * @return 标记结果
     */
    @PostMapping(MessageApiConstant.MESSAGE_ID_READ)
    @Operation(summary = "标记站内信已读")
    public Response read(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) @PathVariable String messageId) {
        String userId = SecurityContextHolder.currentUserId();
        if (StringUtils.isBlank(userId)) {
            return Response.businessResponse(USER_NOT_LOGGED_IN_MESSAGE);
        }
        MessageReadDTO data = new MessageReadDTO();
        data.setMessageId(messageId);
        data.setReceiverId(userId);
        return messageService.read(data);
    }

    /**
     * 将当前用户的全部站内信标记为已读。
     *
     * @return 批量标记结果
     */
    @PostMapping(MessageApiConstant.READ_ALL)
    @Operation(summary = "全部标记已读")
    public Response readAll() {
        String userId = SecurityContextHolder.currentUserId();
        if (StringUtils.isBlank(userId)) {
            return Response.businessResponse(USER_NOT_LOGGED_IN_MESSAGE);
        }
        return messageService.readAll(userId);
    }

    @PostMapping(MessageApiConstant.MESSAGE_READ_ALL)
    @Operation(summary = "全部消息标记已读")
    public Response readAllMessage(@RequestParam(value = "messageType", required = false) String messageType) {
        return readAllByCategory(MessageEnum.MessageCategory.MESSAGE.getCode(), messageType);
    }

    @PostMapping(MessageApiConstant.ANNOUNCEMENT_READ_ALL)
    @Operation(summary = "全部公告标记已读")
    public Response readAllAnnouncement(@RequestParam(value = "messageType", required = false) String messageType) {
        return readAllByCategory(MessageEnum.MessageCategory.ANNOUNCEMENT.getCode(), messageType);
    }

    @PostMapping(MessageApiConstant.TODO_READ_ALL)
    @Operation(summary = "全部待办标记已读")
    public Response readAllTodo(@RequestParam(value = "messageType", required = false) String messageType) {
        return readAllByCategory(MessageEnum.MessageCategory.TODO.getCode(), messageType);
    }

    /**
     * 按消息类别查询收件列表。
     *
     * @param messageCategory 消息分类
     * @param messageType 消息类型
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @param readFlag 已读标记
     * @return 分类消息响应
     */
    private Response queryByCategory(String messageCategory, String messageType, Integer pageNum, Integer pageSize, Integer readFlag) {
        String userId = SecurityContextHolder.currentUserId();
        if (StringUtils.isBlank(userId)) {
            return Response.businessResponse(USER_NOT_LOGGED_IN_MESSAGE);
        }
        SiteMessageQO qo = new SiteMessageQO();
        qo.setPageNum(pageNum);
        qo.setPageSize(pageSize);
        qo.setReceiverId(userId);
        qo.setReadFlag(readFlag);
        qo.setMessageTypeList(MessageCategoryConfig.getTypes(MessageEnum.MessageCategory.valueOf(messageCategory)));
        qo.setMessageType(messageType);
        return messageService.pageList(qo);
    }

    /**
     * 按类别统计未读数量。
     *
     * @param messageCategory 消息分类
     * @param messageType 消息类型
     * @return 分类未读统计
     */
    private Response queryUnreadCountByCategory(String messageCategory, String messageType) {
        String userId = SecurityContextHolder.currentUserId();
        if (StringUtils.isBlank(userId)) {
            return Response.businessResponse(USER_NOT_LOGGED_IN_MESSAGE);
        }
        return messageService.unreadCount(userId, messageCategory, messageType);
    }

    /**
     * 批量标记指定类别为已读。
     *
     * @param messageCategory 消息分类
     * @param messageType 消息类型
     * @return 分类已读响应
     */
    private Response readAllByCategory(String messageCategory, String messageType) {
        String userId = SecurityContextHolder.currentUserId();
        if (StringUtils.isBlank(userId)) {
            return Response.businessResponse(USER_NOT_LOGGED_IN_MESSAGE);
        }
        return messageService.readAll(userId, messageCategory, messageType);
    }


}
