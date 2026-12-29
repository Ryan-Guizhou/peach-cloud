package com.peach.scheduler.service;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.scheduled.common.JobEvent;
import com.peach.scheduled.dto.SchedulerJobSaveDTO;
import com.peach.scheduled.vo.SchedulerJobVO;
import com.peach.scheduled.qo.SchedulerJobQO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * 调度任务的维护契约，承载定义、启停与手动触发。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
public interface ISchedulerJobService {

    /**
     * 创建草稿任务。
     *
     * @param data 任务定义请求
     * @param operatorId 操作人 ID
     * @return 创建后的任务定义
     */
    SchedulerJobVO create(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid SchedulerJobSaveDTO data,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String operatorId);

    /**
     * 更新任务定义。
     *
     * @param jobId 任务 ID
     * @param data 任务定义请求
     * @param operatorId 操作人 ID
     * @return 更新后的任务定义
     */
    SchedulerJobVO update(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String jobId,
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid SchedulerJobSaveDTO data,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String operatorId);

    /**
     * 查询任务列表。
     *
     * @param query 查询条件
     * @return 任务列表
     */
    List<SchedulerJobVO> list(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid SchedulerJobQO query);

    /**
     * 根据主键查询任务。
     *
     * @param jobId 任务 ID
     * @return 任务定义
     */
    SchedulerJobVO get(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String jobId);

    /**
     * 执行任务生命周期状态迁移。
     *
     * @param jobId 任务 ID
     * @param event 状态机事件
     * @param operatorId 操作人 ID
     * @return 状态迁移后的任务定义
     */
    SchedulerJobVO transition(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String jobId,
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) JobEvent event,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String operatorId);
}
