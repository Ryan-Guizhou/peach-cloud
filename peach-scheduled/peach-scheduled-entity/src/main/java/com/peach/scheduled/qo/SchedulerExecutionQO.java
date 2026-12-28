package com.peach.scheduled.qo;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

/**
 * 调度执行实例列表查询条件。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "调度执行实例列表查询条件")
public class SchedulerExecutionQO extends PageQuery implements Serializable {

    @Serial
    private static final long serialVersionUID = 8874475771206771148L;

    @Schema(description = "执行实例标识")
    private String executionId;

    @Schema(description = "触发来源")
    private String triggerType;

    @Schema(description = "执行器实例")
    private String executorInstance;

    @Schema(description = "计划时间下界，包含")
    private String scheduledFrom;

    @Schema(description = "计划时间上界，包含")
    private String scheduledTo;

    /**
     * 解析计划时间下界。 @return 本地时间
     */
    public LocalDateTime getScheduledFromValue() {
        return scheduledFrom == null || scheduledFrom.isBlank() ? null : LocalDateTime.parse(scheduledFrom);
    }

    /**
     * 解析计划时间上界。 @return 本地时间
     */
    public LocalDateTime getScheduledToValue() {
        return scheduledTo == null || scheduledTo.isBlank() ? null : LocalDateTime.parse(scheduledTo);
    }

    /**
     * 解析和查询使用相同的时间格式，允许只传一个边界。
     */
    @AssertTrue(message = ValidationMessageKey.TIME_RANGE)
    public boolean isTimeRangeValid() {
        try {
            LocalDateTime start = getScheduledFromValue();
            LocalDateTime end = getScheduledToValue();
            return start == null || end == null || !start.isAfter(end);
        } catch (DateTimeParseException exception) {
            return false;
        }
    }

    @Schema(description = "任务编码")
    private String jobCode;

    @Schema(description = "执行实例状态")
    private String state;

    /**
     * 获取经过边界修正后的 SQL 分页偏移量。
     *
     * @return 从 0 开始的分页偏移量
     */
    public long getOffset() {
        Integer pageNum = getPageNum();
        int safePageNum = pageNum == null || pageNum < 1 ? 1 : pageNum;
        return (safePageNum - 1L) * getSafePageSize();
    }

    /**
     * 获取经过边界修正后的每页数量。
     *
     * @return 1 到 100 之间的每页数量
     */
    public int getSafePageSize() {
        Integer pageSize = getPageSize();
        if (pageSize == null || pageSize < 1) {
            return 20;
        }
        return Math.min(pageSize, 100);
    }
}
