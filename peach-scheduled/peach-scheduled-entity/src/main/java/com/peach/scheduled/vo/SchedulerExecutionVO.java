package com.peach.scheduled.vo;

import com.peach.scheduled.common.ExecutionState;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 调度执行视图对象。
 * 该对象只用于接口响应和页面展示，不参与数据库持久化。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
@Data
@Schema(description = "调度执行视图对象")
public class SchedulerExecutionVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 6818378331623793838L;

    @Schema(description = "执行实例唯一标识")
    private String executionId;

    @Schema(description = "关联任务主键")
    private String jobId;

    @Schema(description = "稳定任务编码")
    private String jobCode;

    @Schema(description = "逻辑触发唯一键")
    private String occurrenceKey;

    @Schema(description = "触发来源类型")
    private String triggerType;

    @Schema(description = "计划执行时间")
    private LocalDateTime scheduledTime;

    @Schema(description = "执行生命周期状态")
    private ExecutionState state;

    @Schema(description = "当前尝试次数，从 1 开始")
    private Integer attempt;

    @Schema(description = "当前持有执行租约的实例标识")
    private String executorInstance;

    @Schema(description = "当前租约失效时间")
    private LocalDateTime leaseUntil;

    @Schema(description = "下次允许重试时间")
    private LocalDateTime nextRetryTime;

    @Schema(description = "实际开始时间")
    private LocalDateTime startTime;

    @Schema(description = "实际结束时间")
    private LocalDateTime finishTime;

    @Schema(description = "执行耗时，单位毫秒")
    private Long durationMs;

    @Schema(description = "链路追踪标识")
    private String traceId;

    @Schema(description = "失败类型")
    private String errorType;

    @Schema(description = "脱敏后的失败摘要")
    private String errorMessage;

    @Schema(description = "乐观锁版本号")
    private Long version;

    @Schema(description = "创建时间")
    private LocalDateTime createdTime;

    @Schema(description = "修改时间")
    private LocalDateTime modifyTime;
}
