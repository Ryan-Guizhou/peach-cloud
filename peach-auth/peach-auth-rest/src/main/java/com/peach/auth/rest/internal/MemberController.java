package com.peach.auth.rest.internal;

import com.peach.auth.dto.MemberCommandDTO;
import com.peach.auth.dto.MemberRevealDTO;
import com.peach.auth.qo.MemberQO;
import com.peach.auth.service.impl.MemberService;
import com.peach.common.response.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Indexed;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 租户成员业务命令入口，不提供删除全局账号或代设密码能力。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:30
 */
@Indexed
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth/member")
@Tag(name = "MemberController", description = "企业成员治理")
public class MemberController {
    private final MemberService members;

    @PostMapping("/administrator")
    @Operation(summary = "任免租户管理员并保护最后一位有效管理员")
    public Response administrator(@Validated @RequestBody MemberCommandDTO input) {
        members.administrator(input);
        return Response.success();
    }

    @PostMapping("/pageList")
    @Operation(summary = "分页读取允许范围内的成员")
    public Response pageList(@Validated @RequestBody MemberQO query) {
        return Response.success(members.pageList(query));
    }

    @GetMapping("/selectById")
    @Operation(summary = "查询允许范围内的成员详情")
    public Response selectById(@RequestParam String memberId) {
        return Response.success(members.selectById(memberId));
    }

    @PostMapping("/invite")
    @Operation(summary = "邀请成员，本人激活并接受")
    public Response invite(@Validated @RequestBody MemberCommandDTO input) {
        members.invite(input);
        return Response.success();
    }

    @PostMapping("/resend")
    @Operation(summary = "重发待接受的成员邀请通知")
    public Response resend(@Validated @RequestBody MemberCommandDTO input) {
        members.resend(input);
        return Response.success();
    }

    @PostMapping("/status")
    @Operation(summary = "修改成员状态")
    public Response status(@Validated @RequestBody MemberCommandDTO input) {
        members.status(input);
        return Response.success();
    }

    @PostMapping("/update")
    @Operation(summary = "按独立字段许可修改工作联系方式")
    public Response update(@Validated @RequestBody MemberCommandDTO input) {
        members.update(input);
        return Response.success();
    }

    @PostMapping("/organizations")
    @Operation(summary = "维护机构归属与默认工作机构")
    public Response organizations(@Validated @RequestBody MemberCommandDTO input) {
        members.organizations(input);
        return Response.success();
    }

    @PostMapping("/reveal")
    @Operation(summary = "经同步审计查看单个成员允许的工作联系方式")
    public Response reveal(@Validated @RequestBody MemberRevealDTO input, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        return Response.success(members.reveal(input));
    }
}
