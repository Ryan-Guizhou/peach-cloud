package com.peach.captcha.limit;

import com.peach.captcha.model.CaptchaVO;
import com.peach.common.response.Response;

/**
 * 验证码访问频率限制。
 *
 * 返回 {@code null} 表示放行；返回失败响应表示本次请求必须中止，调用方不得继续业务动作。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/30 10:31
 */
public interface FrequencyLimitHandler {

    /**
     * 限制获取验证码的频率，并在失败次数超限后暂时锁定该客户端。
     *
     * @param captchaVO 验证码请求
     * @return 放行时返回 {@code null}，否则返回失败响应
     */
    Response validateGet(CaptchaVO captchaVO);

    /**
     * 限制校验接口的频率。
     *
     * @param captchaVO 验证码请求
     * @return 放行时返回 {@code null}，否则返回失败响应
     */
    Response validateCheck(CaptchaVO captchaVO);

    /**
     * 限制二次校验接口的频率。
     *
     * @param captchaVO 验证码请求
     * @return 放行时返回 {@code null}，否则返回失败响应
     */
    Response validateVerify(CaptchaVO captchaVO);
}
