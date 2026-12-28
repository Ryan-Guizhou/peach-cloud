package com.peach.message.openfeign;

import com.peach.common.constant.ServiceContextConstant;
import com.peach.common.constant.ServiceNameConstant;
import com.peach.common.constant.ServicePathConstant;
import com.peach.common.response.Response;
import com.peach.message.dto.MessagePublishDTO;
import com.peach.message.dto.MessageRevokeDTO;
import com.peach.message.openfeign.fallback.MessageFeignClientFallbackFactory;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 消息服务Feign客户端。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/23 14:45
 */
@FeignClient(
        contextId = ServiceContextConstant.MESSAGE_SERVICE_CONTEXT,
        name = ServiceNameConstant.MESSAGE_SERVICE,
        path = ServicePathConstant.MESSAGE_PATH_SERVICE,
        fallbackFactory = MessageFeignClientFallbackFactory.class
)
public interface MessageFeignClient {

    /**
     * 按请求类型发布站内消息。
     *
     * @param data 业务数据
     * @return 发布响应
     */
    @PostMapping("/publish")
    Response publish(@RequestBody MessagePublishDTO data);

    /**
     * 发布普通站内消息。
     *
     * @param data 业务数据
     * @return 普通消息发布响应
     */
    @PostMapping("/publish/message")
    Response publishMessage(@RequestBody MessagePublishDTO data);

    /**
     * 向目标受众发布公告。
     *
     * @param data 业务数据
     * @return 公告发布响应
     */
    @PostMapping("/publish/announcement")
    Response publishAnnouncement(@RequestBody MessagePublishDTO data);

    /**
     * 创建待办通知。
     *
     * @param data 业务数据
     * @return 待办发布响应
     */
    @PostMapping("/publish/todo")
    Response publishTodo(@RequestBody MessagePublishDTO data);

    /**
     * 按请求撤销已发布内容。
     *
     * @param data 业务数据
     * @return 撤销响应
     */
    @PostMapping("/revoke")
    Response revoke(@RequestBody MessageRevokeDTO data);

    /**
     * 撤回普通站内消息。
     *
     * @param data 业务数据
     * @return 消息撤回响应
     */
    @PostMapping("/revoke/message")
    Response revokeMessage(@RequestBody MessageRevokeDTO data);

    /**
     * 撤回已发布的公告。
     *
     * @param data 业务数据
     * @return 公告撤回响应
     */
    @PostMapping("/revoke/announcement")
    Response revokeAnnouncement(@RequestBody MessageRevokeDTO data);

    /**
     * 撤销待办通知。
     *
     * @param data 业务数据
     * @return 待办撤销响应
     */
    @PostMapping("/revoke/todo")
    Response revokeTodo(@RequestBody MessageRevokeDTO data);
}
