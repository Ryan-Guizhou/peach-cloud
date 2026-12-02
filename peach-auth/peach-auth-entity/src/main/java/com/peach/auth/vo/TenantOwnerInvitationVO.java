package com.peach.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 当前账号可接受的待激活租户管理员邀请投影。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 17:30
 */
@Data
@Schema(description = "待接受的租户管理员邀请")
public class TenantOwnerInvitationVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 6705942813807124683L;


    @Schema(description = "邀请绑定的成员业务ID")
    private String memberId;

    @Schema(description = "邀请成员并发版本")
    private Long version;

    @Schema(description = "目标租户业务ID")
    private String tenantId;

    @Schema(description = "目标租户名称")
    private String tenantName;

    @Schema(description = "邀请对应机构ID")
    private String orgId;

    @Schema(description = "邀请对应机构名称")
    private String orgName;
}
