package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 全局定义与指定租户能力记录的安全联合投影，不包含客户业务数据。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "租户能力目录")
public class TenantCapabilityVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 6832491754105627803L;

    @Schema(description = "全局或历史定义业务ID")
    private String definitionId;

    @Schema(description = "定义编码")
    private String definitionCode;

    @Schema(description = "定义名称")
    private String definitionName;

    @Schema(description = "父功能或所属功能ID")
    private String parentDefinitionId;

    @Schema(description = "定义范围")
    private String definitionScope;

    @Schema(description = "资源类别")
    private String resourceType;

    @Schema(description = "是否允许开通")
    private Integer isGrantable;

    @Schema(description = "是否新租户必需")
    private Integer isRequired;

    @Schema(description = "是否敏感资源")
    private Integer isPrivileged;

    @Schema(description = "定义是否禁用")
    private Integer isDisable;

    @Schema(description = "定义是否删除")
    private Integer isDelete;

    @Schema(description = "历史定义归属，空为全局")
    private String definitionTenantId;

    @Schema(description = "开通记录主键")
    private String entitlementId;

    @Schema(description = "能力状态，空为未开通")
    private String state;

    @Schema(description = "开通记录版本")
    private Long version;

    @Schema(description = "开通来源")
    private String grantSource;

    @Schema(description = "生效时间")
    private String startTime;

    @Schema(description = "失效时间")
    private String endTime;

    @Schema(description = "最近一次开通时间")
    private String grantTime;

    @Schema(description = "开通记录逻辑删除标记")
    private Integer entitlementDeleted;
}
