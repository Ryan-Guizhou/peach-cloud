package com.peach.auth.rest.internal;

import com.peach.auth.dto.ChangePasswordDTO;
import com.peach.common.constant.AuthApiConstant;
import cn.dev33.satoken.stp.StpUtil;
import com.peach.auth.LoginInfo;
import com.peach.auth.common.RsaPasswordUtil;
import com.peach.auth.dto.LoginDTO;
import com.peach.auth.dto.SwitchContextDTO;
import com.peach.auth.group.LoginGroup;
import com.peach.auth.service.IUserService;
import com.peach.auth.service.support.LoginAuditContext;
import com.peach.auth.service.support.LoginInitConfigSupport;
import com.peach.auth.service.support.LoginSessionCoordinator;
import com.peach.captcha.model.CaptchaVO;
import com.peach.captcha.service.CaptchaService;
import com.peach.common.constant.SaTokenConstant;
import com.peach.common.response.Response;
import com.peach.common.util.StringUtil;
import com.peach.satoken.context.SecurityContextHolder;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 提供登录、登出和验证码入口；尚未开放的账号变更明确返回失败，不声明写入成功。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/24 15:17
 */
@Slf4j
@Validated
@RestController
@RequestMapping(AuthApiConstant.ROOT)
@Tag(name = "LoginController", description = "用户登录")
@RequiredArgsConstructor
public class LoginController {

    private final IUserService userService;

    private final CaptchaService captchaService;
    private final LoginInitConfigSupport loginPolicy;
    private final LoginSessionCoordinator sessions;

    /**
     * 将登录结果写入本次审计上下文，只有业务认证成功才标记登录成功。
     *
     * @param loginDTO 已分组校验的登录请求
     * @return 认证结果与允许返回的登录信息
     */
    @Operation(summary = "用户登录", description = "已有在线会话时返回 LOGIN_CONFIRM_REQUIRED。确认后在 60 秒内携带 confirmationId 和原请求再次提交。")
    @PostMapping(AuthApiConstant.LOGIN)
    public Response login(@RequestBody @Validated(LoginGroup.Login.class) LoginDTO loginDTO) {
        LoginAuditContext.account(loginDTO.getUsername());
        Response response = userService.login(loginDTO);
        if (response.isSuccess()) {
            response.setMsg("Login succeeded");
            if (response.getData() instanceof LoginInfo info) {
                LoginAuditContext.identity(info.getUserId(), info.getOrgId());
            }
            LoginAuditContext.success();
        }
        return response;
    }

    @Operation(summary = "切换当前机构上下文")
    @PostMapping(AuthApiConstant.SWITCH_CONTEXT)
    public Response switchContext(@RequestBody @Validated SwitchContextDTO switchContextDTO) {
        return userService.switchContext(switchContextDTO);
    }

    @Operation(summary = "获取登录密码加密公钥")
    @GetMapping(AuthApiConstant.RSA_PUBLIC_KEY)
    public Response rsaPublicKey() {
        return Response.success(RsaPasswordUtil.getPublicKeyBase64());
    }

    /**
     * 从可信上下文或令牌会话取得审计身份，退出当前登录并记录结果。
     *
     * @return 登出结果
     */
    @PostMapping(AuthApiConstant.LOGOUT)
    @Operation(summary = "用户登出")
    public Response logout() {
        var actor = SecurityContextHolder.get();
        if (actor != null) {
            LoginAuditContext.account(actor.getUserCode());
            LoginAuditContext.identity(actor.getUserId(), actor.getOrgId());
        }
        // 被顶替或已退出时重复登出仍成功，审计读取不能重新创建旧会话。
        Object userId = StpUtil.getLoginIdDefaultNull();
        if (StringUtil.isNotBlank(userId)) {
            if (actor == null) {
                var session = StpUtil.getStpLogic().getTokenSessionByToken(StpUtil.getTokenValue(), false);
                LoginAuditContext.identity(String.valueOf(userId),
                        session == null ? null : session.getString(SaTokenConstant.TOKEN_SESSION_ORG_ID));
            }
            sessions.logout(String.valueOf(userId));
            log.info("User logout succeeded, userId={}", userId);
        } else {
            log.info("logout skipped, no active session");
        }
        Response success = Response.success();
        success.setMsg("Logout succeeded");
        LoginAuditContext.success();
        return success;
    }

    @PostMapping(AuthApiConstant.FORGET)
    @Operation(summary = "用户忘记密码")
    public Response forget() {
        return Response.fail("Password recovery is not available");
    }

    @PostMapping(AuthApiConstant.RESET)
    @Operation(summary = "用户重置密码")
    public Response reset() {
        return Response.fail("Password reset is not available");
    }

    @PostMapping(AuthApiConstant.CHANGE_PASSWORD)
    @Operation(summary = "用户修改密码")
    public Response changePassword(@RequestBody @Validated ChangePasswordDTO request) {
        return userService.changePassword(request);
    }

    @PostMapping(AuthApiConstant.CHANGE_INFO)
    @Operation(summary = "用户修改信息")
    public Response changeInfo() {
        return Response.fail("Account information changes are not available through this operation");
    }

    @PostMapping(AuthApiConstant.CHANGE_AVATAR)
    @Operation(summary = "用户修改头像")
    public Response changeAvatar() {
        return Response.fail("Avatar changes are not available through this operation");
    }

    @PostMapping(AuthApiConstant.INIT)
    @Operation(summary = "初始化系统配置")
    public Response init() {
        return Response.success(userService.initLogin());
    }

    /**
     * 预览指定类型的验证码，仅返回展示所需的图片。
     *
     * @param request 预览类型及绘图参数
     * @return 验证码图片或预览失败提示
     */
    @PostMapping(AuthApiConstant.PREVIEW_CAPTCHA)
    @Operation(summary = "预览登录验证码")
    public Response previewCaptcha(@RequestBody CaptchaVO request) {
        if (!"CLICKWORD".equals(request.getCaptchaType()) && !"BLOCKPUZZLE".equals(request.getCaptchaType())) {
            return Response.fail("Unsupported captcha type");
        }
        Response response = captchaService.get(request);
        if (!response.isSuccess() || !(response.getData() instanceof CaptchaVO source)) {
            return Response.fail("Captcha preview unavailable");
        }
        // 预览只返回图像，避免将验证令牌或密钥传给管理端。
        CaptchaVO preview = new CaptchaVO();
        preview.setSlidingOriginalImageBase64(source.getSlidingOriginalImageBase64());
        preview.setPicClickBase64(source.getPicClickBase64());
        preview.setPicClickpromptBase64(source.getPicClickpromptBase64());
        return Response.success(preview);
    }

    /**
     * 按照当前登录策略生成验证码。
     *
     * @param captchaVO 客户端请求的验证码参数，可省略
     * @return 验证码挑战或策略变更提示
     */
    @PostMapping(AuthApiConstant.GET_CAPTCHA)
    @Operation(summary = "获取登录验证码")
    public Response getCaptcha(@RequestBody(required = false) CaptchaVO captchaVO) {
        CaptchaVO request = captchaVO == null ? new CaptchaVO() : captchaVO;
        // 登录策略决定验证码类型，客户端只能请求与策略一致的类型。
        String required = loginPolicy.requiredCaptchaType();
        if (required == null || (StringUtil.isNotBlank(request.getCaptchaType())
                && !required.equals(request.getCaptchaType()))) {
            return Response.fail("Captcha policy changed, reload login settings");
        }
        request.setCaptchaType(required);
        return captchaService.get(request);
    }

    /**
     * 校验必要客户端标识与验证码；仅服务明确成功时更新本次审计结果。
     *
     * @param captchaVO 验证码请求
     * @return 验证码服务的校验结果或参数失败响应
     */
    @PostMapping(AuthApiConstant.CHECK_CAPTCHA)
    @Operation(summary = "校验登录验证码")
    public Response checkCaptcha(@RequestBody CaptchaVO captchaVO) {
        if (captchaVO == null) {
            return Response.fail("Captcha parameters must not be blank");
        }
        if (StringUtil.isBlank(captchaVO.getClientUid()) && StringUtil.isBlank(captchaVO.getBrowserInfo())) {
            return Response.fail("Client uid must not be blank");
        }
        String required = loginPolicy.requiredCaptchaType();
        if (required == null || (StringUtil.isNotBlank(captchaVO.getCaptchaType())
                && !required.equals(captchaVO.getCaptchaType()))) {
            return Response.fail("Captcha policy changed, reload login settings");
        }
        captchaVO.setCaptchaType(required);
        Response response = captchaService.check(captchaVO);
        if (response != null && response.isSuccess()) {
            response.setMsg("Captcha verified");
            LoginAuditContext.success();
        }
        return response;
    }
}
