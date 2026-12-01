package com.peach.auth.entity;

import java.io.Serial;

import com.peach.common.PeachDO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.io.Serializable;

/**
 * 机构实体。
 * <p>对应机构主数据表，记录租户下的组织编码、名称、状态以及基础审计信息。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/8 14:10
 */
@Data
@Entity
@Table(name = "PEACH_ORGANIZATION")
@Schema(description = "机构实体")
@EqualsAndHashCode(callSuper = true)
public class OrganizationDO extends PeachDO implements Serializable {

    @Serial
    private static final long serialVersionUID = -3347676039473972911L;

    @Id
    @Column(name = "ORG_ID")
    @Schema(description = "机构ID")
    private String orgId;

    @Column(name = "TENANT_ID")
    @Schema(description = "租户ID")
    private String tenantId;

    @Column(name = "PARENT_ORG_ID")
    @Schema(description = "父机构业务ID")
    private String parentOrgId;

    @Column(name = "ORG_TYPE")
    @Schema(description = "机构类型")
    private String orgType;

    @Column(name = "ORG_PATH")
    @Schema(description = "机构物化路径，未迁移历史记录为空")
    private String orgPath;

    @Column(name = "ORG_LEVEL")
    @Schema(description = "机构层级，技术根为0")
    private Integer orgLevel;

    @Column(name = "MANAGER_USER_ID")
    @Schema(description = "机构负责人业务ID")
    private String managerUserId;

    @Column(name = "VERSION")
    @Schema(description = "乐观锁版本")
    private Long version = 0L;

    @Column(name = "ORG_CODE")
    @Schema(description = "机构编码")
    private String orgCode;

    @Column(name = "ORG_NAME")
    @Schema(description = "机构名称")
    private String orgName;

    @Column(name = "STATUS")
    @Schema(description = "状态")
    private String status;

    @Column(name = "SORT_NUM")
    @Schema(description = "排序")
    private Integer sortNum;

    @Column(name = "IS_DELETE")
    @Schema(description = "是否删除")
    private Integer isDelete;
}
