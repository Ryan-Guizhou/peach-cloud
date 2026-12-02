package com.peach.auth.rest.internal;

import com.peach.auth.dto.PlatformMemberAppointmentDTO;
import com.peach.auth.dto.PlatformMemberStatusDTO;
import com.peach.auth.qo.PlatformMemberQO;
import com.peach.auth.service.impl.PlatformMemberService;
import com.peach.common.response.Response;
import com.peach.log.annoation.UserOperLog;
import com.peach.log.enums.UserLogEnum;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Indexed;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 独立平台成员治理，不向租户管理接口开放。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 18:10
 */
@Indexed
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth/platform/member")
@Tag(name = "PlatformMemberController", description = "平台成员管理")
public class PlatformMemberController {

    private final PlatformMemberService platformMemberService;

    /**
     * 使用平台成员查询条件分页读取成员，未指定分页时采用默认页码和页大小。
     * @param query 平台成员查询条件
     * @return 平台成员分页响应
     */
    @PostMapping("/pageList")
    @Operation(summary = "分页查询平台成员")
    public Response pageList(@Validated @RequestBody PlatformMemberQO query) {
        int pageNum = query.getPageNum() == null ? 1 : query.getPageNum();
        int pageSize = query.getPageSize() == null ? 20 : query.getPageSize();
        return Response.success(platformMemberService.pageList(query.getKeyword(), pageNum, pageSize));
    }

    @PostMapping("/appoint")
    @Operation(summary = "显式任命另一现有账号为平台超管")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'任命平台超管'")
    public Response appoint(@Validated @RequestBody PlatformMemberAppointmentDTO input) {
        platformMemberService.appointSuperAdmin(input.getUsername().trim());
        return Response.success();
    }

    @PostMapping("/status")
    @Operation(summary = "启用或停用平台成员")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'变更平台成员状态'")
    public Response status(@Validated @RequestBody PlatformMemberStatusDTO input) {
        platformMemberService.changeStatus(input.getUserId(), input.getVersion(), input.getEnabled());
        return Response.success();
    }
}
