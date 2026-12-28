package com.peach.scheduler.model;

import java.time.Instant;

/**
 * 调度任务定义。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
public class JobDefinition {
    private String jobCode;
    private String applicationName;
    private String handlerName;
    private ScheduleType scheduleType;
    private String cronExpression;
    private long intervalSeconds;
    private Instant startAt;
    private String timezone = "Asia/Shanghai";
    private MisfirePolicy misfirePolicy = MisfirePolicy.FIRE_ONCE_NOW;
    private ConcurrencyPolicy concurrencyPolicy = ConcurrencyPolicy.DISALLOW;
    private String parameters;
    private boolean enabled;

    /**
     * 校验调度定义必填字段和不同调度类型的参数约束。
     *
     * @throws IllegalArgumentException 调度定义不完整或参数非法时抛出。
     */
    public void validate() {
        requireText(jobCode, "jobCode");
        requireText(applicationName, "applicationName");
        requireText(handlerName, "handlerName");
        if (scheduleType == null) {
            throw new IllegalArgumentException("scheduleType is required");
        }
        if (scheduleType == ScheduleType.CRON) {
            requireText(cronExpression, "cronExpression");
        }
        if (scheduleType == ScheduleType.FIXED_INTERVAL && intervalSeconds <= 0) {
            throw new IllegalArgumentException("intervalSeconds must be positive");
        }
        if (scheduleType == ScheduleType.ONE_TIME && startAt == null) {
            throw new IllegalArgumentException("startAt is required for ONE_TIME schedule");
        }
    }

    /**
     * 校验任务定义中的必填文本，异常只指出字段名。
     */
    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
    }

    public String getJobCode() {
        return jobCode;
    }
    public void setJobCode(String jobCode) {
        this.jobCode = jobCode;
    }
    public String getApplicationName() {
        return applicationName;
    }
    public void setApplicationName(String applicationName) {
        this.applicationName = applicationName;
    }
    public String getHandlerName() {
        return handlerName;
    }
    public void setHandlerName(String handlerName) {
        this.handlerName = handlerName;
    }
    public ScheduleType getScheduleType() {
        return scheduleType;
    }
    public void setScheduleType(ScheduleType scheduleType) {
        this.scheduleType = scheduleType;
    }
    public String getCronExpression() {
        return cronExpression;
    }
    public void setCronExpression(String cronExpression) {
        this.cronExpression = cronExpression;
    }
    /**
     * 获取固定间隔秒数。
     *
     * @return 固定间隔秒数。
     */
    public long getIntervalSeconds() {
        return intervalSeconds;
    }
    /**
     * 设置固定间隔秒数。
     *
     * @param intervalSeconds 固定间隔秒数。
     */
    public void setIntervalSeconds(long intervalSeconds) {
        this.intervalSeconds = intervalSeconds;
    }
    /**
     * 获取一次性调度开始时间。
     *
     * @return 一次性调度开始时间。
     */
    public Instant getStartAt() {
        return startAt;
    }
    /**
     * 设置一次性调度开始时间。
     *
     * @param startAt 一次性调度开始时间。
     */
    public void setStartAt(Instant startAt) {
        this.startAt = startAt;
    }
    /**
     * 获取调度时区。
     *
     * @return 调度时区。
     */
    public String getTimezone() {
        return timezone;
    }
    /**
     * 设置调度时区。
     *
     * @param timezone 调度时区。
     */
    public void setTimezone(String timezone) {
        this.timezone = timezone;
    }
    public MisfirePolicy getMisfirePolicy() {
        return misfirePolicy;
    }
    public void setMisfirePolicy(MisfirePolicy misfirePolicy) {
        this.misfirePolicy = misfirePolicy;
    }
    /**
     * 获取并发触发策略。
     *
     * @return 并发触发策略。
     */
    public ConcurrencyPolicy getConcurrencyPolicy() {
        return concurrencyPolicy;
    }
    /**
     * 设置并发触发策略。
     *
     * @param concurrencyPolicy 并发触发策略。
     */
    public void setConcurrencyPolicy(ConcurrencyPolicy concurrencyPolicy) {
        this.concurrencyPolicy = concurrencyPolicy;
    }
    public String getParameters() {
        return parameters;
    }
    public void setParameters(String parameters) {
        this.parameters = parameters;
    }
    public boolean isEnabled() {
        return enabled;
    }
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
