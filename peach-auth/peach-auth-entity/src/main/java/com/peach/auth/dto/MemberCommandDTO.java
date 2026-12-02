package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 租户成员专用命令，账号联系方式与工作联系方式分离。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:30
 */
@Data
@ToString(onlyExplicitlyIncluded = true)
@Schema(description = "成员治理命令")
public class MemberCommandDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 6989519626864317204L;
    @Schema(description = "成员ID")
    @Size(max = 32, message = "Member ID is too long")
    private String memberId;
    @Schema(description = "当前成员版本")
    private Long version;
    @Schema(description = "被邀请的全局账号，不由租户代设密码")
    @Size(max = 32, message = "User code is too long")
    private String userCode;
    @Schema(description = "仅新账号使用的激活邮箱")
    @Size(max = 254, message = "Email is too long")
    private String invitationEmail;
    @Schema(description = "目标状态：ENABLE或DISABLE")
    private String status;
    @Schema(description = "机构归属完整集合，NONE必须为空")
    @Size(max = 100, message = "Too many organizations")
    private List<String> orgIds;
    @Schema(description = "默认工作机构，必须属于本次集合")
    private String defaultOrgId;
    @Schema(description = "本租户工作手机号，只在专用编辑许可下写入")
    @Size(max = 20, message = "Mobile number is too long")
    private String mobilePhone;
    @Schema(description = "本租户工作邮箱，只在专用编辑许可下写入")
    @Size(max = 254, message = "Work email is too long")
    private String workEmail;
}
