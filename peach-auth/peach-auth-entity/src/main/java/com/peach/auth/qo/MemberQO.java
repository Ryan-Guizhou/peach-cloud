package com.peach.auth.qo;

import com.peach.common.PeachEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 租户成员安全分页条件，不允许请求提供租户范围。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:30
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "成员查询")
public class MemberQO extends PeachEntity implements Serializable {
    @Serial
    private static final long serialVersionUID = 6989519626864317205L;
    @Schema(description = "账号或姓名关键词")
    @Size(max = 50, message = "Keyword is too long")
    private String keyword;
    @Schema(description = "成员ID")
    private String memberId;

    @Schema(description = "当前许可范围内的全局账号ID筛选")
    @Size(max = 32, message = "User identifier is too long")
    private String userId;

    @Schema(description = "当前许可范围内的账号ID集合")
    @Size(max = 100, message = "Too many user identifiers")
    private List<String> userIds;

    @Schema(description = "可选机构筛选，不扩大角色分配范围")
    @Size(max = 32, message = "Organization identifier is too long")
    private String orgId;
}
