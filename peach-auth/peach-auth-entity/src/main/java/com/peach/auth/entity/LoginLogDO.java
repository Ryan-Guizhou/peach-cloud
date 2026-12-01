package com.peach.auth.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 登录审计记录，只保留可对外查询的白名单字段，不保存认证凭据。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 20:00
 */
@Data
@Entity
@Schema(description = "登录审计记录")
@Table(name = "PEACH_LOGIN_LOG")
public class LoginLogDO implements Serializable {

    @Serial
    private static final long serialVersionUID = 8152736409815273640L;

    @Id
    @Column(name = "LOG_ID")
    @Schema(description = "日志ID")
    private String logId;

    @Column(name = "OCCURRED_AT")
    @Schema(description = "事件时间，格式 yyyy-MM-dd HH:mm:ss")
    private String occurredAt;

    @Column(name = "EVENT_TYPE")
    @Schema(description = "事件类型：LOGIN、LOGOUT 或 CAPTCHA")
    private String eventType;

    @Column(name = "RESULT")
    @Schema(description = "事件结果：SUCCESS 或 FAILED")
    private String result;

    @Column(name = "REASON_CODE")
    @Schema(description = "白名单原因码")
    private String reasonCode;

    @Column(name = "ACCOUNT")
    @Schema(description = "脱敏账户")
    private String account;

    @JsonIgnore
    @Column(name = "ACCOUNT_HASH")
    @Schema(description = "账户摘要，仅用于精确筛选")
    private String accountHash;

    @Column(name = "USER_ID")
    @Schema(description = "已认证用户ID")
    private String userId;

    @Column(name = "TENANT_ID")
    @Schema(description = "已确认租户ID")
    private String tenantId;

    @Column(name = "ORG_ID")
    @Schema(description = "已确认机构ID")
    private String orgId;

    @Column(name = "IP_ADDRESS")
    @Schema(description = "可信来源IP或直连对端地址")
    private String ipAddress;

    @Column(name = "BROWSER")
    @Schema(description = "浏览器和操作系统类别")
    private String browser;

    @Column(name = "DURATION_MS")
    @Schema(description = "请求耗时毫秒")
    private Long durationMs;

    @Column(name = "TRACE_ID")
    @Schema(description = "服务端追踪ID")
    private String traceId;
}
