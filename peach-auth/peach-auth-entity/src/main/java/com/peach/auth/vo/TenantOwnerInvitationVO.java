package com.peach.auth.vo;

import lombok.Data;

/**
 * 当前账号可接受的待激活租户管理员邀请投影。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 17:30
 */
@Data
public class TenantOwnerInvitationVO {

    private String memberId;

    private Long version;

    private String tenantId;

    private String tenantName;

    private String orgId;

    private String orgName;
}
