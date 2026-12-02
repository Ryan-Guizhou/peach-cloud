package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 成员邀请投递内部投影，不返回邮箱密文或投递凭证。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/2 00:30
 */
@Getter
@Setter
@Schema(description = "成员邀请投递内部投影", hidden = true)
public class MemberInvitationDeliveryVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 8362049781530072491L;


    @Schema(description = "成员业务ID")
    private String memberId;

    @Schema(description = "邀请所属租户ID")
    private String tenantId;

    @Schema(description = "被邀请账号ID")
    private String userId;

    @Schema(description = "被邀请账号编码")
    private String userCode;

    @Schema(description = "成员并发版本")
    private Long version;

    @Schema(description = "通知投递尝试次数")
    private Integer attempts;

    @JsonIgnore
    @Schema(description = "邀请投递所需的邮箱密文", hidden = true)
    private String email;
}
