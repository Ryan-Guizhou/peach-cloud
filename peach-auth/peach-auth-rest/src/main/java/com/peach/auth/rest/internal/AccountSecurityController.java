package com.peach.auth.rest.internal;

import com.peach.auth.dto.AccountChallengeDTO;
import com.peach.auth.dto.AccountVerificationDTO;
import com.peach.auth.service.impl.AccountSecurityService;
import com.peach.common.response.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Indexed;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 独立账号验证流程，匿名端点不能选择本人联系方式变更用途。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@Indexed
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth/security")
@Tag(name = "AccountSecurityController", description = "账号激活与安全验证")
public class AccountSecurityController {
    private final AccountSecurityService service;

    /**
     * 将账号激活请求限定为受邀账号及账号编码方式，再发放验证挑战。
     * @param input 受邀账号激活挑战请求
     * @return 挑战发放结果
     */
    @PostMapping("/activation/start")
    @Operation(summary = "发送受邀账号激活验证码")
    public Response activation(@Validated @RequestBody AccountChallengeDTO input) {
        input.setPurpose("ACTIVATE");
        input.setLoginType("USER_CODE");
        return Response.success(service.challenge(input));
    }

    @PostMapping("/activate")
    @Operation(summary = "验证邮箱并设置受邀账号密码")
    public Response activate(@Validated @RequestBody AccountVerificationDTO input) {
        service.verify("ACTIVATE", input);
        return Response.success();
    }

    @PostMapping("/recovery/start")
    @Operation(summary = "请求账号密码恢复")
    public Response recovery(@Validated @RequestBody AccountChallengeDTO input) {
        input.setPurpose("RECOVER");
        return Response.success(service.challenge(input));
    }

    @PostMapping("/reset")
    @Operation(summary = "兑换验证码重置密码")
    public Response reset(@Validated @RequestBody AccountVerificationDTO input) {
        service.verify("RECOVER", input);
        return Response.success();
    }

    @GetMapping("/status")
    @Operation(summary = "本人联系方式验证与登录状态")
    public Response status() {
        return Response.success(service.status());
    }

    @PostMapping("/contact/start")
    @Operation(summary = "验证本人新联系方式")
    public Response contact(@Validated @RequestBody AccountChallengeDTO input) {
        input.setPurpose("CONTACT");
        return Response.success(service.challenge(input));
    }

    @PostMapping("/contact/verify")
    @Operation(summary = "提交本人联系方式验证")
    public Response verifyContact(@Validated @RequestBody AccountVerificationDTO input) {
        service.verify("CONTACT", input);
        return Response.success();
    }
}
