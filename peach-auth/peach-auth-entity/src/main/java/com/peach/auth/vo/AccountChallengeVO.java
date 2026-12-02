package com.peach.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;

/**
 * 仅返回挑战定位符，不回传验证码、账号存在性或联系方式。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@Schema(description = "账号挑战结果")
public record AccountChallengeVO(String challengeId, int expiresInSeconds) implements Serializable {
    @Serial
    private static final long serialVersionUID = 6989519626864317203L;
}
