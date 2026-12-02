package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 成员目录安全投影，工作联系方式输出前依据同路径字段许可处理。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:30
 */
@Data
@ToString(onlyExplicitlyIncluded = true)
@Schema(description = "租户成员")
public class MemberVO implements Serializable {

    @Schema(description = "是否为当前有效租户管理员")
    private boolean administrator;

    @Schema(description = "邀请通知投递状态")
    private String invitationDeliveryState;
    @Serial
    private static final long serialVersionUID = 6989519626864317206L;
    @Schema(description = "成员ID")
    private String memberId;
    @Schema(description = "用户ID")
    private String userId;
    @Schema(description = "用户账号")
    private String userCode;
    @Schema(description = "用户姓名")
    private String userName;
    @Schema(description = "成员类型")
    private String memberType;
    @Schema(description = "成员状态")
    private String status;
    @Schema(description = "成员版本")
    private Long version;
    @Schema(description = "工作手机号，普通目录最多脱敏展示")
    private String mobilePhone;
    @Schema(description = "工作邮箱，普通目录最多脱敏展示")
    private String workEmail;
    @Schema(description = "机构归属")
    private List<String> orgIds;
    @JsonIgnore
    @Schema(description = "成员所属租户ID", hidden = true)
    private String tenantId;
    @JsonIgnore
    @Schema(description = "当前机构业务ID", hidden = true)
    private String orgId;
    @JsonIgnore
    @Schema(description = "当前机构层级路径", hidden = true)
    private String orgPath;
}
