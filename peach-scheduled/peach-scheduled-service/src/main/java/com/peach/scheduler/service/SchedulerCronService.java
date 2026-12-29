package com.peach.scheduler.service;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.scheduler.service.internal.QuartzCronPreviewBridge;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.List;


/**
 * 调度Cron服务类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
@Validated
public class SchedulerCronService {

    public SchedulerCronService() {
        // Intentionally empty.
    }

    /**
     * 预览表达式对应的后续触发时间。
     *
     * @param expression 表达式
     * @param timeZone 时区
     * @param count 数量
     * @return 预期触发时刻列表
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    public List<Instant> preview(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String expression,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String timeZone,
            int count) {
        try {
            int limit = Math.clamp(count, 1, 20);
            return QuartzCronPreviewBridge.preview(expression, timeZone, limit);
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid Quartz cron expression", ex);
        }
    }
}
