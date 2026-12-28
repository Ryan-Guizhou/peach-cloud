package com.peach.auth.qo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.peach.common.constant.ValidationMessageKey;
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
 * 登录日志只读查询；机构与账户摘要由服务端计算，调用方不能指定。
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

    @Schema(description = "查询范围：ORG 或 UNASSIGNED")
    @Pattern(regexp = "ORG|UNASSIGNED", message = ValidationMessageKey.FIELD_PATTERN)
    private String scope = "ORG";

    @Schema(description = "登录账户")
    @Size(max = 128, message = ValidationMessageKey.FIELD_LENGTH)
    private String account;

    @Schema(description = "事件结果：SUCCESS 或 FAILED")
    @Pattern(regexp = "SUCCESS|FAILED", message = ValidationMessageKey.FIELD_PATTERN)
    private String result;

    @Schema(description = "事件类型：LOGIN、LOGOUT 或 CAPTCHA")
    @Pattern(regexp = "LOGIN|LOGOUT|CAPTCHA", message = ValidationMessageKey.FIELD_PATTERN)
    private String eventType;

    @Schema(description = "来源IP")
    @Pattern(regexp = "[0-9a-fA-F:.]{1,45}", message = ValidationMessageKey.FIELD_PATTERN)
    private String ipAddress;

    @Schema(description = "查询起始时间，格式 yyyy-MM-dd HH:mm:ss")
    @Size(max = 19, message = ValidationMessageKey.FIELD_LENGTH)
    private String startTime;

    @Schema(description = "查询结束时间，格式 yyyy-MM-dd HH:mm:ss")
    @Size(max = 19, message = ValidationMessageKey.FIELD_LENGTH)
    private String endTime;

    @JsonIgnore
    @Schema(description = "服务端计算的账户摘要")
    private String accountHash;

    @JsonIgnore
    @Schema(description = "服务端计算的机构范围")
    private String orgId;

    @Override
    @NotNull(message = ValidationMessageKey.PAGE_NUMBER)
    @Min(value = 1, message = ValidationMessageKey.PAGE_NUMBER)
    public Integer getPageNum() {
        return super.getPageNum();
    }

    @Override
    @NotNull(message = ValidationMessageKey.PAGE_SIZE)
    @Min(value = 1, message = ValidationMessageKey.PAGE_SIZE)
    @Max(value = 100, message = ValidationMessageKey.PAGE_SIZE)
    public Integer getPageSize() {
        return super.getPageSize();
    }
}
