package com.peach.scheduled.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import com.peach.common.constant.ValidationMessageKey;

/**
 * 调度任务新增或修改请求。
 * 只承载控制面允许用户配置的任务定义字段，不允许客户端提交内部状态、
 * 乐观锁版本、执行租约等运行时字段。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
@Data
@Schema(description = "调度任务新增或修改请求")
public class SchedulerJobSaveDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 2807251448382400475L;

    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH)
    @Schema(description = "任务编码")
    private String jobCode;

    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 128, message = ValidationMessageKey.FIELD_LENGTH)
    @Schema(description = "任务名称")
    private String jobName;

    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 128, message = ValidationMessageKey.FIELD_LENGTH)
    @Schema(description = "目标业务应用名称")
    private String applicationName;

    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 128, message = ValidationMessageKey.FIELD_LENGTH)
    @Schema(description = "业务 Handler 名称")
    private String handlerName;

    @Size(max = 500, message = ValidationMessageKey.FIELD_LENGTH)
    @Schema(description = "任务说明")
    private String description;

    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 32, message = ValidationMessageKey.FIELD_LENGTH)
    @Schema(description = "调度类型")
    private String scheduleType;

    @Size(max = 128, message = ValidationMessageKey.FIELD_LENGTH)
    @Schema(description = "Quartz Cron 表达式")
    private String cronExpression;

    @Schema(description = "固定周期秒数")
    private Long intervalSeconds;

    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH)
    @Schema(description = "调度起始时间，使用 ISO 日期时间字符串")
    private String startAt;

    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH)
    @Schema(description = "调度时区")
    private String timeZone = "Asia/Shanghai";

    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 32, message = ValidationMessageKey.FIELD_LENGTH)
    @Schema(description = "错过触发处理策略")
    private String misfirePolicy = "FIRE_ONCE_NOW";

    @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
    @Size(max = 32, message = ValidationMessageKey.FIELD_LENGTH)
    @Schema(description = "并发执行策略")
    private String concurrencyPolicy = "DISALLOW";

    @NotNull(message = ValidationMessageKey.FIELD_REQUIRED)
    @Min(value = 1000, message = ValidationMessageKey.FIELD_RANGE)
    @Max(value = 86400000, message = ValidationMessageKey.FIELD_RANGE)
    @Schema(description = "单次执行超时时间，单位毫秒")
    private Long timeoutMs = 1800000L;

    @NotNull(message = ValidationMessageKey.FIELD_REQUIRED)
    @Min(value = 1, message = ValidationMessageKey.FIELD_RANGE)
    @Max(value = 20, message = ValidationMessageKey.FIELD_RANGE)
    @Schema(description = "最大执行次数，包含首次执行")
    private Integer maxAttempts = 1;

    @NotNull(message = ValidationMessageKey.FIELD_REQUIRED)
    @Min(value = 1, message = ValidationMessageKey.FIELD_RANGE)
    @Max(value = 86400, message = ValidationMessageKey.FIELD_RANGE)
    @Schema(description = "重试间隔秒数")
    private Integer retryIntervalSeconds = 60;

    @Size(max = 16384, message = ValidationMessageKey.FIELD_LENGTH)
    @Schema(description = "任务参数 JSON")
    private String parametersJson = "{}";
}
