package com.peach.message.rest.external;

import com.peach.common.constant.MessageApiConstant;
import lombok.RequiredArgsConstructor;

import com.peach.common.response.Response;
import com.peach.message.dto.MessagePublishDTO;
import com.peach.message.dto.MessageRevokeDTO;
import com.peach.message.service.IMessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 消息服务外部接口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/23 14:45
 */
@Slf4j
@Validated
@RestController
@RequestMapping(MessageApiConstant.EXTERNAL_PREFIX)
@Tag(name = "消息服务外部接口", description = "消息服务外部接口")
@RequiredArgsConstructor
public class MessageExternalController {

    private final IMessageService messageService;

    @PostMapping(MessageApiConstant.PUBLISH)
    @Operation(summary = "发布消息")
    public Response publish(@Validated @RequestBody MessagePublishDTO data) {
        return messageService.publish(data);
    }

    @PostMapping(MessageApiConstant.PUBLISH_MESSAGE)
    @Operation(summary = "发布消息")
    public Response publishMessage(@Validated @RequestBody MessagePublishDTO data) {
        return messageService.publishMessage(data);
    }

    @PostMapping(MessageApiConstant.PUBLISH_ANNOUNCEMENT)
    @Operation(summary = "发布公告")
    public Response publishAnnouncement(@Validated @RequestBody MessagePublishDTO data) {
        return messageService.publishAnnouncement(data);
    }

    @PostMapping(MessageApiConstant.PUBLISH_TODO)
    @Operation(summary = "发布待办")
    public Response publishTodo(@Validated @RequestBody MessagePublishDTO data) {
        return messageService.publishTodo(data);
    }

    @PostMapping(MessageApiConstant.REVOKE)
    @Operation(summary = "撤销消息")
    public Response revoke(@Validated @RequestBody MessageRevokeDTO data) {
        return messageService.revoke(data);
    }

    @PostMapping(MessageApiConstant.REVOKE_MESSAGE)
    @Operation(summary = "撤销消息")
    public Response revokeMessage(@Validated @RequestBody MessageRevokeDTO data) {
        return messageService.revokeMessage(data);
    }

    @PostMapping(MessageApiConstant.REVOKE_ANNOUNCEMENT)
    @Operation(summary = "撤销公告")
    public Response revokeAnnouncement(@Validated @RequestBody MessageRevokeDTO data) {
        return messageService.revokeAnnouncement(data);
    }

    @PostMapping(MessageApiConstant.REVOKE_TODO)
    @Operation(summary = "撤销待办")
    public Response revokeTodo(@Validated @RequestBody MessageRevokeDTO data) {
        return messageService.revokeTodo(data);
    }
}
