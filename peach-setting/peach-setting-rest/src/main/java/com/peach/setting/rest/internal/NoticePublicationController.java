package com.peach.setting.rest.internal;

import com.peach.common.response.Response;
import com.peach.log.annoation.UserOperLog;
import com.peach.log.enums.UserLogEnum;
import com.peach.setting.qo.NoticePublicationQO;
import com.peach.setting.qo.SettingOptionQO;
import com.peach.setting.service.impl.NoticePublicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

/**
 * 公告版本、接收中心与阅读统计接口。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:41
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/setting/notice/publication")
public class NoticePublicationController {
    private final NoticePublicationService service;
    @GetMapping("/unreadCount")
    public Response unreadCount() {
        return Response.success(service.unreadCount());
    }
    @PostMapping("/history")
    public Response history(@Valid @RequestBody NoticePublicationQO query,
            @RequestHeader(value = "Accept-Language", defaultValue = "zh-CN") String locale) {
        return Response.success(service.history(query, locale));
    }
    @PostMapping("/inbox")
    public Response inbox(@Valid @RequestBody NoticePublicationQO query,
            @RequestHeader(value = "Accept-Language", defaultValue = "zh-CN") String locale) {
        return Response.success(service.inbox(query, locale));
    }
    @GetMapping("/detail")
    public Response detail(@RequestParam @NotBlank(message = "Publication id is required") String id,
            @RequestHeader(value = "Accept-Language", defaultValue = "zh-CN") String locale) {
        return Response.success(service.detail(id, locale));
    }
    @PostMapping("/read")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'Read notice publication'")
    public Response read(@RequestParam @NotBlank(message = "Publication id is required") String id) {
        service.read(id);
        return Response.success();
    }
    @PostMapping("/recipients")
    public Response recipients(@Valid @RequestBody NoticePublicationQO query) {
        return Response.success(service.recipients(query));
    }
    @GetMapping("/audience")
    public Response audience() {
        return Response.success(service.organizations());
    }
    @GetMapping("/options")
    public Response options(@RequestParam String kind, @RequestParam(required = false) String orgId,
            @RequestParam(required = false) String keyword) {
        return Response.success(service.options(kind, orgId, keyword));
    }

    /**
     * 分页查询已授权机构内的分发候选，不接受客户端自定授权范围。
     * @param query 候选查询条件
     * @return 候选分页响应
     */
    @PostMapping("/optionPage")
    public Response optionPage(@Validated @RequestBody SettingOptionQO query) {
        return Response.success(service.optionPage(query));
    }
}
