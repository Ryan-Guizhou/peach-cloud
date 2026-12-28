package com.peach.scheduler.config;

/**
 * 从配置中心读取的首次任务登记定义；不包含运行状态或任务身份。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/21 15:00
 */
public class JobRegistrationDefinition {
    private String scheduleType;
    private String cronExpression;
    private Long intervalSeconds;
    private String startAt;
    private String timeZone;
    private String misfirePolicy;
    private String concurrencyPolicy;
    private Long timeoutMs;
    private Integer maxAttempts;
    private Integer retryIntervalSeconds;
    private String parametersJson;

    public String getScheduleType() { return scheduleType; }

    public void setScheduleType(String scheduleType) { this.scheduleType = scheduleType; }

    public String getCronExpression() { return cronExpression; }

    public void setCronExpression(String cronExpression) { this.cronExpression = cronExpression; }

    public Long getIntervalSeconds() { return intervalSeconds; }

    public void setIntervalSeconds(Long intervalSeconds) { this.intervalSeconds = intervalSeconds; }

    public String getStartAt() { return startAt; }

    public void setStartAt(String startAt) { this.startAt = startAt; }

    public String getTimeZone() { return timeZone; }

    public void setTimeZone(String timeZone) { this.timeZone = timeZone; }

    public String getMisfirePolicy() { return misfirePolicy; }

    public void setMisfirePolicy(String misfirePolicy) { this.misfirePolicy = misfirePolicy; }

    public String getConcurrencyPolicy() { return concurrencyPolicy; }

    public void setConcurrencyPolicy(String concurrencyPolicy) { this.concurrencyPolicy = concurrencyPolicy; }

    public Long getTimeoutMs() { return timeoutMs; }

    public void setTimeoutMs(Long timeoutMs) { this.timeoutMs = timeoutMs; }

    public Integer getMaxAttempts() { return maxAttempts; }

    public void setMaxAttempts(Integer maxAttempts) { this.maxAttempts = maxAttempts; }

    public Integer getRetryIntervalSeconds() { return retryIntervalSeconds; }

    public void setRetryIntervalSeconds(Integer retryIntervalSeconds) { this.retryIntervalSeconds = retryIntervalSeconds; }

    public String getParametersJson() { return parametersJson; }

    public void setParametersJson(String parametersJson) { this.parametersJson = parametersJson; }
}
