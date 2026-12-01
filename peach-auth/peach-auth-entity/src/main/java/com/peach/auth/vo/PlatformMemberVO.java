package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 平台成员安全投影，不包含账号凭证或租户成员资料。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 18:10
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "平台成员")
public class PlatformMemberVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7041721389576710439L;

    @Schema(description = "平台成员主键")
    private String id;

    @Schema(description = "全局用户ID")
    private String userId;

    @Schema(description = "全局账号")
    private String userCode;

    @Schema(description = "用户名称")
    private String userName;

    @Schema(description = "成员状态")
    private String status;

    @Schema(description = "成员版本")
    private Long version;

    @Schema(description = "稳定角色ID")
    private String roleId;

    @Schema(description = "系统角色标识")
    private String roleKey;

    @Schema(description = "角色名称")
    private String roleName;

    @Schema(description = "加入时间")
    private String joinTime;
}
