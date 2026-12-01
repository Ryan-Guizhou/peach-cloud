package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 租户初始化任务状态投影，不包含租约持有者、内部错误详情或凭证。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 17:00
 */
@Data
@Schema(description = "租户初始化任务")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TenantInitTaskVO implements Serializable {

    @Serial
    private static final long serialVersionUID = -6719023846295781321L;

    @Schema(description = "任务记录ID")
    private String id;

    @Schema(description = "租户业务ID")
    private String tenantId;

    @Schema(description = "步骤代码")
    private String taskCode;

    @Schema(description = "步骤名称")
    private String taskName;

    @Schema(description = "步骤顺序")
    private Integer taskSeq;

    @Schema(description = "任务状态")
    private String status;

    @Schema(description = "已失败尝试次数")
    private Integer retryCount;

    @Schema(description = "最大重试次数")
    private Integer maxRetry;

    @Schema(description = "下次重试时间")
    private String nextRetryTime;

    @Schema(description = "开始时间")
    private String startTime;

    @Schema(description = "完成时间")
    private String endTime;

    @Schema(description = "错误码")
    private String errorCode;

    @Schema(description = "版本")
    private Long version;
}
