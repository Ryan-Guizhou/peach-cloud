package com.peach.scheduler.service;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.scheduled.vo.SchedulerExecutionVO;
import com.peach.scheduled.qo.SchedulerExecutionQO;
import com.peach.scheduler.transport.JobExecutionResultEvent;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 调度执行记录的查询契约，包含执行明细与重试结果。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
public interface ISchedulerExecutionService {

    /**
     * 原子抢占执行实例租约。
     *
     * @param executionId 执行实例 ID
     * @param executorInstance 执行器实例标识
     * @return 抢占成功返回 true
     */
    boolean claim(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String executionId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
            @Size(max = 160, message = ValidationMessageKey.FIELD_LENGTH) String executorInstance);

    /**
     * 处理执行结果事件。
     *
     * @param event 执行结果事件
     */
    void processResult(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) JobExecutionResultEvent event);

    /**
     * 人工重新投递等待重试的执行实例。
     *
     * @param executionId 执行实例 ID
     * @param operatorId 操作人 ID
     * @param reason 操作原因
     * @return 重新投递成功返回 true
     */
    boolean retry(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String executionId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String operatorId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String reason);

    /**
     * 取消尚未开始业务执行的执行实例。
     *
     * @param executionId 执行实例 ID
     * @param operatorId 操作人 ID
     * @param reason 操作原因
     * @return 取消后的执行实例
     */
    SchedulerExecutionVO cancel(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String executionId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String operatorId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String reason);

    /**
     * 查询执行实例列表。
     *
     * @param query 查询条件
     * @return 执行实例列表
     */
    List<SchedulerExecutionVO> list(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid SchedulerExecutionQO query);

    /**
     * 根据执行实例 ID 查询详情。
     *
     * @param executionId 执行实例 ID
     * @return 执行实例
     */
    SchedulerExecutionVO get(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String executionId);
}
