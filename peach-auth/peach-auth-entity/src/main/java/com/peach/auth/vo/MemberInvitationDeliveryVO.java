package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;

/**
 * 成员邀请投递内部投影，不返回邮箱密文或投递凭证。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/2 00:30
 */
@Getter
@Setter
public class MemberInvitationDeliveryVO {

    private String memberId;

    private String tenantId;

    private String userId;

    private String userCode;

    private Long version;

    private Integer attempts;

    @JsonIgnore
    private String email;
}
