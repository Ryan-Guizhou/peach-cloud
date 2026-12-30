package com.peach.captcha.service;

import com.peach.captcha.CaptchaProperties;
import com.peach.captcha.model.CaptchaVO;
import com.peach.common.response.Response;

/**
 * 验证码服务。
 *
 * 一次完整校验由三步组成：{@link #get} 下发挑战，{@link #check} 校验前端作答并换取一次性回执，
 * {@link #verification} 在受保护动作前消费回执。挑战与回执都只能消费一次。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/30 14:52
 */
public interface CaptchaService {

    /**
     * 绑定配置并完成图片、字体与限流器的初始化。
     *
     * 由工厂在创建实例后调用一次；重复调用会按最后一次配置重建内部状态。
     *
     * @param properties 验证码配置
     */
    void init(CaptchaProperties properties);

    /**
     * 生成验证码挑战。
     *
     * @param captchaVO 请求数据，可携带客户端标识用于频控隔离
     * @return 成功时返回携带 token 与图片的 {@link CaptchaVO}；命中限流时返回对应失败码
     */
    Response get(CaptchaVO captchaVO);

    /**
     * 校验前端作答。
     *
     * @param captchaVO 请求数据，需携带 token 与加密后的答案
     * @return 成功时返回携带 {@code captchaVerification} 回执的 {@link CaptchaVO}
     */
    Response check(CaptchaVO captchaVO);

    /**
     * 消费二次校验回执。
     *
     * @param captchaVO 请求数据，需携带 {@code captchaVerification}
     * @return 回执有效且未被消费时成功
     */
    Response verification(CaptchaVO captchaVO);
}
