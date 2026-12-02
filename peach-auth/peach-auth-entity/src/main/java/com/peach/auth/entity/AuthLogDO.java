package com.peach.auth.entity;

import java.io.Serial;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.io.Serializable;

/**
 * 授权变更日志，记录操作人、被授权用户和授权说明。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 17:36
 */
@Data
@Entity
@Schema(description = "授权日志")
@Table(name = "PEACH_AUTH_LOG")
public class AuthLogDO implements Serializable {

    @Serial
    private static final long serialVersionUID = -2722983120034541958L;

    @Id
    @Column(name = "LOG_ID")
    @Schema(description = "日志ID")
    private String logId;

    @Column(name = "TENANT_ID")
    @Schema(description = "租户ID")
    private String tenantId;

    @Column(name = "ORG_ID")
    @Schema(description = "机构ID")
    private String orgId;

    @Column(name = "OPERATOR_USER_ID")
    @Schema(description = "操作人用户ID")
    private String operatorUserId;

    @Column(name = "OPERATOR_CODE")
    @Schema(description = "操作人账号")
    private String operatorCode;

    @Column(name = "OPERATOR_NAME")
    @Schema(description = "操作人名称")
    private String operatorName;

    @Column(name = "USER_CODE")
    @Schema(description = "被授权用户账号")
    private String userCode;

    @Column(name = "USER_ID")
    @Schema(description = "被授权用户ID")
    private String userId;

    @Column(name = "USER_NAME")
    @Schema(description = "被授权用户名称")
    private String userName;

    @Column(name = "AUTH_DESCRIBE")
    @Schema(description = "授权描述")
    private String authDescribe;

    @Column(name = "OPERAT_TIME")
    @Schema(description = "操作时间")
    private String operatTime;

    @Column(name = "ACTOR_DOMAIN")
    @Schema(description = "操作人权限域")
    private String actorDomain;

    @Column(name = "TARGET_TENANT_ID")
    @Schema(description = "目标真实租户")
    private String targetTenantId;

    @Column(name = "ACTION_CODE")
    @Schema(description = "注册安全动作")
    private String actionCode;

    @Column(name = "FIELD_CODES")
    @Schema(description = "字段编码，不含值")
    private String fieldCodes;

    @Column(name = "REASON_CODE")
    @Schema(description = "受控理由或工单编码")
    private String reasonCode;

    @Column(name = "RESULT_CODE")
    @Schema(description = "安全结果")
    private String resultCode;


}
