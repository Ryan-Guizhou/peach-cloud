package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;

/**
 * 组织移动影响预览，不输出成员个人资料或业务记录。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 21:00
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "组织移动影响预览")
public class OrganizationImpactVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 718326490112630184L;

    @Schema(description = "预览修订号")
    private String revision;

    @Schema(description = "将移动的机构数量")
    private int organizationCount;

    @Schema(description = "受影响组织范围角色分配数量")
    private int assignmentCount;

    @Schema(description = "提示旧会话将因权限变更失效")
    private boolean signInRequired = true;
}
