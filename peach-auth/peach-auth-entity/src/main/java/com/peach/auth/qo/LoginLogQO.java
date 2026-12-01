package com.peach.auth.qo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.peach.common.PeachEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;

/**
 * 登录日志只读查询；租户与账户摘要由服务端计算，调用方不能指定。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 20:00
 */
@Data
@Schema(description = "登录日志查询条件")
@EqualsAndHashCode(callSuper = true)
public class LoginLogQO extends PeachEntity implements Serializable {

    @Serial
    private static final long serialVersionUID = 4261809375426180937L;

    @Schema(description = "查询范围：TENANT 或 UNASSIGNED")
    @Pattern(regexp = "TENANT|UNASSIGNED", message = "Scope must be TENANT or UNASSIGNED")
    private String scope = "TENANT";

    @Schema(description = "登录账户")
    @Size(max = 128, message = "Account must not exceed 128 characters")
    private String account;

    @Schema(description = "事件结果：SUCCESS 或 FAILED")
    @Pattern(regexp = "SUCCESS|FAILED", message = "Result must be SUCCESS or FAILED")
    private String result;

    @Schema(description = "事件类型：LOGIN、LOGOUT 或 CAPTCHA")
    @Pattern(regexp = "LOGIN|LOGOUT|CAPTCHA", message = "Event type must be LOGIN, LOGOUT, or CAPTCHA")
    private String eventType;

    @Schema(description = "来源IP")
    @Pattern(regexp = "[0-9a-fA-F:.]{1,45}", message = "IP address format is invalid")
    private String ipAddress;

    @Schema(description = "查询起始时间，格式 yyyy-MM-dd HH:mm:ss")
    @Size(max = 19, message = "Start time must not exceed 19 characters")
    private String startTime;

    @Schema(description = "查询结束时间，格式 yyyy-MM-dd HH:mm:ss")
    @Size(max = 19, message = "End time must not exceed 19 characters")
    private String endTime;

    @JsonIgnore
    @Schema(description = "服务端写入的租户ID")
    private String tenantId;

    @JsonIgnore
    @Schema(description = "服务端计算的账户摘要")
    private String accountHash;

    @Override
    @NotNull(message = "Page number must not be null")
    @Min(value = 1, message = "Page number must be at least 1")
    public Integer getPageNum() {
        return super.getPageNum();
    }

    @Override
    @NotNull(message = "Page size must not be null")
    @Min(value = 1, message = "Page size must be at least 1")
    @Max(value = 100, message = "Page size must not exceed 100")
    public Integer getPageSize() {
        return super.getPageSize();
    }
}
