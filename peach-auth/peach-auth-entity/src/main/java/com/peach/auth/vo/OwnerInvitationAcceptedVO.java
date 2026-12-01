package com.peach.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 初始管理员邀请确认结果；不包含任何业务令牌或权限快照。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 17:30
 */
@Getter
@Schema(description = "管理员邀请确认结果")
public class OwnerInvitationAcceptedVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 6207648321562103361L;

    @Schema(description = "邀请确认状态")
    private final String loginState = "INVITATION_ACCEPTED";

    @Schema(description = "租户业务ID")
    private final String tenantId;

    @Schema(description = "租户名称")
    private final String tenantName;

    public OwnerInvitationAcceptedVO(String tenantId, String tenantName) {
        this.tenantId = tenantId;
        this.tenantName = tenantName;
    }
}
