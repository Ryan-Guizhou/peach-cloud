package com.peach.scheduled.vo;

import com.peach.scheduled.common.JobState;
import com.peach.scheduled.common.SyncStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 调度任务视图对象。
 * 该对象只用于接口响应和页面展示，不参与数据库持久化。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
@Data
@Schema(description = "调度任务视图对象")
public class SchedulerJobVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 7442446588340152273L;

    @Schema(description = "任务主键")
    private String id;

    @Schema(description = "稳定任务编码")
    private String jobCode;

    @Schema(description = "任务名称")
    private String jobName;

    @Schema(description = "目标业务应用名称")
    private String applicationName;

    @Schema(description = "业务处理器名称")
    private String handlerName;

    @Schema(description = "任务说明")
    private String description;

    @Schema(description = "调度类型")
    private String scheduleType;

    @Schema(description = "Cron 表达式")
    private String cronExpression;

    @Schema(description = "固定周期秒数")
    private Long intervalSeconds;

    @Schema(description = "一次性任务或固定调度的起始时间")
    private LocalDateTime startAt;

    @Schema(description = "调度时区")
    private String timeZone;

    @Schema(description = "错过触发处理策略")
    private String misfirePolicy;

    @Schema(description = "并发执行策略")
    private String concurrencyPolicy;

    @Schema(description = "单次执行超时时间，单位毫秒")
    private Long timeoutMs;

    @Schema(description = "最大执行次数，包含首次执行")
    private Integer maxAttempts;

    @Schema(description = "重试间隔秒数")
    private Integer retryIntervalSeconds;

    @Schema(description = "任务参数 JSON")
    private String parametersJson;

    @Schema(description = "任务生命周期状态")
    private JobState state;

    @Schema(description = "调度定义版本号")
    private Long scheduleVersion;

    @Schema(description = "调度引擎同步状态")
    private SyncStatus syncStatus;

    @Schema(description = "最近一次同步失败摘要")
    private String lastSyncError;

    @Schema(description = "下次计划触发时间")
    private LocalDateTime nextFireTime;

    @Schema(description = "最近一次计划触发时间")
    private LocalDateTime lastFireTime;

    @Schema(description = "乐观锁版本号")
    private Long version;

    @Schema(description = "创建人 ID")
    private String creatorId;

    @Schema(description = "创建时间")
    private LocalDateTime createdTime;

    @Schema(description = "修改人 ID")
    private String modifierId;

    @Schema(description = "修改时间")
    private LocalDateTime modifyTime;
}
