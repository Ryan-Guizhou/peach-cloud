package com.peach.auth.rest.internal;

import com.peach.common.util.StringUtil;
import com.peach.common.constant.SaTokenConstant;
import com.peach.auth.LoginInfo;
import com.peach.auth.service.support.LoginAuditContext;
import com.peach.satoken.context.SecurityContextHolder;
import lombok.RequiredArgsConstructor;

import cn.dev33.satoken.stp.StpUtil;
import com.peach.auth.common.RsaPasswordUtil;
import com.peach.auth.dto.RegisterDTO;
import com.peach.auth.dto.ChangePasswordDTO;
import com.peach.auth.dto.AccountChallengeDTO;
import com.peach.auth.dto.AccountVerificationDTO;
import com.peach.auth.service.impl.AccountSecurityService;
import com.peach.log.annoation.UserOperLog;
import com.peach.log.enums.UserLogEnum;
import com.peach.auth.dto.SwitchContextDTO;
import com.peach.auth.dto.SelectContextDTO;
import com.peach.auth.service.IUserService;
import com.peach.captcha.constant.CaptchaEnum;
import com.peach.captcha.model.CaptchaVO;
import com.peach.captcha.service.CaptchaService;
import com.peach.common.response.Response;
import com.peach.auth.dto.LoginDTO;
import com.peach.auth.group.LoginGroup;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

/**
 * 提供登录、登出和验证码入口；尚未开放的账号变更明确返回失败，不声明写入成功。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/24 15:17
 */
@Slf4j
@Indexed
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth")
@Tag(name = "LoginController", description = "用户登录")
public class LoginController {

    private final IUserService userService;

    private final CaptchaService captchaService;

    private final AccountSecurityService accountSecurityService;

    /**
     * 将登录结果写入本次审计上下文，只有业务认证成功才标记登录成功。
     * @param loginDTO 已分组校验的登录请求
     * @return 认证结果与允许返回的登录信息
     */
    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public Response login(@RequestBody @Validated(LoginGroup.Login.class) LoginDTO loginDTO) {
        if (loginDTO.getLoginType() == null || "USER_CODE".equals(loginDTO.getLoginType())) {
            LoginAuditContext.account(loginDTO.getUsername());
        }
        Response response = userService.login(loginDTO);
        if (response.isSuccess() && response.getData() instanceof LoginInfo info) {
            response.setMsg("Login succeeded");
            LoginAuditContext.identity(info.getUserId(), info.getTenantId(), info.getOrgId());
            LoginAuditContext.success();
        }
        return response;
    }

    /**
     * 按一次性票据选择已认证空间，仅成功签发登录信息后记录审计身份。
     * @param input 登录空间选择请求
     * @return 本次空间选择响应
     */
    @PostMapping("/selectContext")
    @Operation(summary = "选择登录空间")
    public Response selectContext(@RequestBody @Validated SelectContextDTO input) {
        Response response = userService.selectContext(input);
        if (response.isSuccess() && response.getData() instanceof LoginInfo info) {
            LoginAuditContext.identity(info.getUserId(), info.getTenantId(), info.getOrgId());
            LoginAuditContext.success();
        }
        return response;
    }

    @Operation(summary = "切换当前租户机构上下文")
    @PostMapping("/switchContext")
    public Response switchContext(@RequestBody @Validated SwitchContextDTO switchContextDTO) {
        return userService.switchContext(switchContextDTO);
    }

    @GetMapping("/context")
    @Operation(summary = "读取当前身份及可切换空间")
    public Response context() {
        return userService.context();
    }

    @GetMapping("/permissions")
    @Operation(summary = "读取当前令牌已签发权限快照")
    public Response permissions() {
        return userService.permissions();
    }

    @Operation(summary = "获取登录密码加密公钥")
    @GetMapping("/rsa-public-key")
    public Response rsaPublicKey() {
        return Response.success(RsaPasswordUtil.getPublicKeyBase64());
    }

    /**
     * 从可信上下文或令牌会话取得审计身份，退出当前登录并记录结果。
     * @return 登出结果
     */
    @PostMapping("/logout")
    @Operation(summary = "用户登出")
    public Response logout() {
        var actor = SecurityContextHolder.get();
        if (actor != null) {
            LoginAuditContext.account(actor.getUserCode());
            LoginAuditContext.identity(actor.getUserId(), actor.getTenantId(), actor.getOrgId());
        }
        Object userId = StpUtil.getLoginIdDefaultNull();
        if (userId != null) {
            if (actor == null) {
                var session = StpUtil.getTokenSession();
                LoginAuditContext.identity(String.valueOf(userId),
                        session.getString(SaTokenConstant.TOKEN_SESSION_TENANT_ID),
                        session.getString(SaTokenConstant.TOKEN_SESSION_ORG_ID));
            }

            // 只退出当前请求对应的令牌，不撤销同账号其他设备的会话。
            StpUtil.logout();
            log.info("User logout succeeded, userId={}", userId);
        } else {
            log.info("Logout skipped, no active session");
        }
        Response success = Response.success();
        success.setMsg("Logout succeeded");
        LoginAuditContext.success();
        return success;
    }

    @PostMapping("/register")
    @Operation(summary = "用户注册")
    public Response register(@Parameter(description = "注册信息", required = true) @RequestBody RegisterDTO registerDTO) {
        return userService.register(registerDTO);
    }

    @PostMapping("/forget")
    @Operation(summary = "用户忘记密码")
    public Response forget(@Validated @RequestBody AccountChallengeDTO input) {
        input.setPurpose("RECOVER");
        return Response.success(accountSecurityService.challenge(input));
    }

    @PostMapping("/reset")
    @Operation(summary = "用户重置密码")
    public Response reset(@Validated @RequestBody AccountVerificationDTO input) {
        accountSecurityService.verify("RECOVER", input);
        return Response.success();
    }

    @PostMapping("/changePassword")
    @Operation(summary = "用户修改密码")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'当前用户修改密码'")
    public Response changePassword(@Validated @RequestBody ChangePasswordDTO input) {
        return userService.changePassword(input);
    }

    @PostMapping("/changeInfo")
    @Operation(summary = "用户修改信息")
    public Response changeInfo() {
        return Response.fail("Account information changes are not available through this operation");
    }

    @PostMapping("/changeAvatar")
    @Operation(summary = "用户修改头像")
    public Response changeAvatar() {
        return Response.fail("Avatar changes are not available through this operation");
    }

    @PostMapping("/init")
    @Operation(summary = "初始化系统配置")
    public Response init() {
        return Response.success(userService.initLogin());
    }

    /**
     * 未指定类型时使用滑块验证码，并交由已有验证码服务生成挑战。
     * @param captchaVO 可选的验证码请求
     * @return 验证码服务的挑战结果
     */
    @PostMapping("/getCaptcha")
    @Operation(summary = "获取滑块验证码")
    public Response getCaptcha(@RequestBody(required = false) CaptchaVO captchaVO) {
        CaptchaVO request = captchaVO == null ? new CaptchaVO() : captchaVO;
        if (StringUtil.isBlank(request.getCaptchaType())) {
            request.setCaptchaType(CaptchaEnum.CaptchaServiceType.BLOCKPUZZLE.getCode());
        }
        return captchaService.get(request);
    }

    /**
     * 校验必要客户端标识与验证码；仅服务明确成功时更新本次审计结果。
     * @param captchaVO 验证码请求
     * @return 验证码服务的校验结果或参数失败响应
     */
    @PostMapping("/checkCaptcha")
    @Operation(summary = "校验滑块验证码")
    public Response checkCaptcha(@RequestBody CaptchaVO captchaVO) {
        if (captchaVO == null) {
            return Response.fail("Captcha parameters must not be blank");
        }
        if (StringUtil.isBlank(captchaVO.getClientUid()) && StringUtil.isBlank(captchaVO.getBrowserInfo())) {
            return Response.fail("Client uid must not be blank");
        }
        if (StringUtil.isBlank(captchaVO.getCaptchaType())) {
            captchaVO.setCaptchaType(CaptchaEnum.CaptchaServiceType.BLOCKPUZZLE.getCode());
        }
        Response response = captchaService.check(captchaVO);
        if (response != null && response.isSuccess()) {
            response.setMsg("Captcha verified");
            LoginAuditContext.success();
        }
        return response;
    }
}
