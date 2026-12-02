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
 * AuthFunction实体。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 17:36
 */
@Data
@Entity
@Table(name = "PEACH_AUTH_FUNCTION")
@Schema(description = "AuthFunction实体")
@EqualsAndHashCode(callSuper = true)
public class AuthFunctionDO extends PeachDO implements Serializable {

    @Serial
    private static final long serialVersionUID = -516486235138255950L;

    @Id
    @Column(name = "ID")
    @Schema(description = "主键ID")
    private String id;

    @Column(name = "TENANT_ID")
    @Schema(description = "租户ID")
    private String tenantId;

    @Column(name = "ORG_ID")
    @Schema(description = "机构ID")
    private String orgId;

    @Column(name = "PARTY_CODE")
    @Schema(description = "参与者代码")
    private String partyCode;

    @Column(name = "PARTY_TYPE")
    @Schema(description = "参与者类型，角色编码")
    private String partyType;

    @Column(name = "FUNC_CODE")
    @Schema(description = "功能代码")
    private String funcCode;


    @Column(name = "STATE")
    @Schema(description = "功能状态")
    private String state;



    @Column(name = "IS_DELETE")
    @Schema(description = "是否删除")
    private Integer isDelete;


    @Column(name = "ROLE_ID")
    @Schema(description = "稳定角色业务ID")
    private String roleId;

    @Column(name = "FUNC_ID")
    @Schema(description = "全局功能业务ID")
    private String funcId;

    @Column(name = "CAN_DELEGATE")
    @Schema(description = "允许转授权")
    private Integer canDelegate;

    @Column(name = "START_TIME")
    @Schema(description = "生效时间")
    private String startTime;

    @Column(name = "END_TIME")
    @Schema(description = "失效时间")
    private String endTime;

    @Column(name = "VERSION")
    @Schema(description = "授权版本")
    private Long version;
}
