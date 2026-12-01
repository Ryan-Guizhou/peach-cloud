package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 登录账户的锁定状态，供登录前判断是否还允许继续校验密码。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 20:00
 */
@Data
@Schema(description = "登录锁定状态")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LoginLockStatusVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 6738291048573629104L;

    @Schema(description = "是否处于锁定状态")
    private boolean locked;

    @Schema(description = "是否永久锁定")
    private boolean permanent;

    @Schema(description = "累计密码错误次数")
    private int failCount;

    @Schema(description = "临时锁定截止时间，毫秒时间戳；永久锁定时为空")
    private Long lockUntilEpochMs;

    @Schema(description = "剩余锁定秒数，未锁定时为 0")
    private long remainingLockSeconds;
}
