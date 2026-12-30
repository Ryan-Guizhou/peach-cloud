package com.peach.scheduled.rest.internal;

import com.peach.common.constant.ScheduledApiConstant;
import lombok.extern.slf4j.Slf4j;

import com.peach.common.response.Response;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import com.peach.scheduled.common.JobEvent;
import com.peach.scheduled.dto.SchedulerJobSaveDTO;
import com.peach.scheduled.qo.SchedulerJobQO;
import com.peach.scheduler.service.ISchedulerJobService;
import com.peach.scheduler.service.SchedulerCronService;
import com.peach.scheduler.service.SchedulerTriggerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

/**
 * 调度任务管理。
 * 提供任务定义查询、创建、修改、生命周期操作、立即执行和 Cron 预览能力。
 * 所有写操作的操作人均从当前 Peach 安全上下文获取，禁止客户端伪造操作人标识。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
@Slf4j
@Validated
@RestController
@RequestMapping(ScheduledApiConstant.JOBS_PREFIX)
@Tag(name = "调度任务管理", description = "调度任务管理")
@RequiredArgsConstructor
public class SchedulerJobController {

    private final ISchedulerJobService schedulerJobService;
    private final SchedulerTriggerService schedulerTriggerService;
    private final SchedulerCronService schedulerCronService;

    /**
     * 查询符合条件的调度任务列表。
     *
     * @param query 查询条件
     * @return 调度任务列表响应
     */
    @GetMapping
    @Operation(summary = "查询调度任务列表")
    public Response list(@Valid SchedulerJobQO query) {
        return Response.success(schedulerJobService.list(query));
    }

    /**
     * 查询指定调度任务详情。
     *
     * @param id 任务主键
     * @return 调度任务详情响应
     */
    @GetMapping(ScheduledApiConstant.ID)
    @Operation(summary = "查询调度任务详情")
    public Response get(@PathVariable String id) {
        return Response.success(schedulerJobService.get(id));
    }

    /**
     * 创建草稿状态的调度任务。
     *
     * @param data 任务定义请求
     * @return 创建结果
     */
    @PostMapping
    @Operation(summary = "创建调度任务")
    public Response create(@Valid @RequestBody SchedulerJobSaveDTO data) {
        return Response.success(schedulerJobService.create(data, currentUserId()));
    }

    /**
     * 修改调度任务定义。
     *
     * @param id 任务主键
     * @param data 任务定义请求
     * @return 修改结果
     */
    @PutMapping(ScheduledApiConstant.ID)
    @Operation(summary = "更新调度任务")
    public Response update(@PathVariable String id, @Valid @RequestBody SchedulerJobSaveDTO data) {
        return Response.success(schedulerJobService.update(id, data, currentUserId()));
    }

    /**
     * 启用草稿或已停用的调度任务。
     *
     * @param id 任务主键
     * @return 状态迁移结果
     */
    @PostMapping(ScheduledApiConstant.ID_ENABLE)
    @Operation(summary = "启用调度任务")
    public Response enable(@PathVariable String id) {
        return transition(id, JobEvent.ENABLE);
    }

    /**
     * 暂停已启用的调度任务。
     *
     * @param id 任务主键
     * @return 状态迁移结果
     */
    @PostMapping(ScheduledApiConstant.ID_PAUSE)
    @Operation(summary = "暂停调度任务")
    public Response pause(@PathVariable String id) {
        return transition(id, JobEvent.PAUSE);
    }

    /**
     * 恢复已暂停的调度任务。
     *
     * @param id 任务主键
     * @return 状态迁移结果
     */
    @PostMapping(ScheduledApiConstant.ID_RESUME)
    @Operation(summary = "恢复调度任务")
    public Response resume(@PathVariable String id) {
        return transition(id, JobEvent.RESUME);
    }

    /**
     * 停用已启用或已暂停的调度任务。
     *
     * @param id 任务主键
     * @return 状态迁移结果
     */
    @PostMapping(ScheduledApiConstant.ID_DISABLE)
    @Operation(summary = "停用调度任务")
    public Response disable(@PathVariable String id) {
        return transition(id, JobEvent.DISABLE);
    }

    /**
     * 通过任务状态机逻辑删除调度任务。
     *
     * @param id 任务主键
     * @return 状态迁移结果
     */
    @DeleteMapping(ScheduledApiConstant.ID)
    @Operation(summary = "删除调度任务")
    public Response delete(@PathVariable String id) {
        return transition(id, JobEvent.DELETE);
    }

    /**
     * 立即创建一次人工触发执行实例，不修改原有调度计划。
     *
     * @param id 任务主键
     * @return 人工执行实例标识
     */
    @PostMapping(ScheduledApiConstant.ID_RUN)
    @Operation(summary = "立即触发调度任务")
    public Response runNow(@PathVariable String id) {
        return Response.success(schedulerTriggerService.triggerManual(id, currentUserId()));
    }

    /**
     * 预览 Quartz Cron 表达式未来触发时间。
     *
     * @param expression Quartz Cron 表达式
     * @param timeZone 调度时区
     * @param count 返回的未来触发时间数量
     * @return 未来触发时间列表
     */
    @GetMapping(ScheduledApiConstant.CRON_PREVIEW)
    @Operation(summary = "预览 Quartz Cron 触发时间")
    public Response previewCron(@RequestParam String expression,
                                @RequestParam(defaultValue = "Asia/Shanghai") String timeZone,
                                @RequestParam(defaultValue = "5") int count) {
        return Response.success(schedulerCronService.preview(expression, timeZone, count));
    }

    private Response transition(String id, JobEvent event) {
        return Response.success(schedulerJobService.transition(id, event, currentUserId()));
    }

    /**
     * 获取任务管理操作的当前用户标识。
     *
     * @return 操作用户标识
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    private String currentUserId() {
        UserContext context = SecurityContextHolder.get();
        String userId = context == null ? null : context.getUserId();
        if (StringUtils.isBlank(userId)) {
            throw new IllegalStateException("Authenticated scheduler operator is required");
        }
        return userId;
    }
}
