package com.peach.common.constant;

/**
 * scheduled 服务接口路径。
 *
 * @Author Peach
 * @Version 1.0.0
 * @CreateTime 2026/12/29 00:00
 */
public final class ScheduledApiConstant {

    public static final String ROOT = "/scheduler";
    public static final String EXECUTIONS_ID_CLAIM = "/executions/{id}/claim";
    public static final String HANDLERS_REGISTER = "/handlers/register";
    public static final String EXECUTIONS_PREFIX = ROOT + "/executions";
    public static final String ID = "/{id}";
    public static final String ID_RETRY = "/{id}/retry";
    public static final String ID_CANCEL = "/{id}/cancel";
    public static final String HANDLERS_PREFIX = ROOT + "/handlers";
    public static final String INTERNAL_SCHEDULER_PREFIX = "/internal/scheduler";
    public static final String JOBS_PREFIX = ROOT + "/jobs";
    public static final String ID_ENABLE = "/{id}/enable";
    public static final String ID_PAUSE = "/{id}/pause";
    public static final String ID_RESUME = "/{id}/resume";
    public static final String ID_DISABLE = "/{id}/disable";
    public static final String ID_RUN = "/{id}/run";
    public static final String CRON_PREVIEW = "/cron/preview";

    public static final String CLAIM_PATTERN = INTERNAL_SCHEDULER_PREFIX + "/executions/*/claim";

    private ScheduledApiConstant() {
    }
}
