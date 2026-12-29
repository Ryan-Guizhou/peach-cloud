package com.peach.scheduler.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.scheduled.common.JobEvent;
import com.peach.scheduled.common.JobState;
import com.peach.scheduled.common.SyncStatus;
import com.peach.scheduled.dto.SchedulerJobSaveDTO;
import com.peach.scheduled.entity.SchedulerHandlerDO;
import com.peach.scheduled.entity.SchedulerJobDO;
import com.peach.scheduled.qo.SchedulerJobQO;
import com.peach.scheduled.vo.SchedulerJobVO;
import com.peach.scheduler.dao.SchedulerHandlerDao;
import com.peach.scheduler.dao.SchedulerJobDao;
import com.peach.scheduler.dao.SchedulerJobVersionDao;
import com.peach.scheduler.dao.SchedulerOperationLogDao;
import com.peach.scheduler.model.ConcurrencyPolicy;
import com.peach.scheduler.model.MisfirePolicy;
import com.peach.scheduler.model.ScheduleType;
import com.peach.scheduler.service.ISchedulerJobService;
import com.peach.scheduler.service.SchedulerJobLifecycleService;
import org.quartz.CronExpression;
import org.springframework.beans.BeanUtils;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 校验任务定义、参数和在线处理器，维护版本快照并通过生命周期服务变更任务状态。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
@Validated
public class SchedulerJobServiceImpl implements ISchedulerJobService {
    /**
     * 调度参数允许的最大长度。
     */
    private static final int MAX_PARAMETER_LENGTH = 16384;
    /**
     * 不允许出现在调度参数中的字段名。
     */
    private static final Set<String> DENIED_PARAMETER_NAMES = new HashSet<String>(Arrays.asList(
            "password", "passwd", "token", "secret", "accesskey", "access_key",
            "secretkey", "secret_key", "privatekey", "private_key", "credential", "credentials"));
    private final SchedulerJobDao jobDao;
    private final SchedulerHandlerDao handlerDao;
    private final SchedulerJobVersionDao jobVersionDao;
    private final SchedulerJobLifecycleService lifecycleService;
    private final ObjectMapper objectMapper;
    private final SchedulerOperationLogDao operationLogDao;

    /**
     * 创建实例。
     *
     * @param jobDao 任务定义数据访问对象
     * @param handlerDao Handler 注册数据访问对象
     * @param jobVersionDao 任务定义版本快照数据访问对象
     * @param lifecycleService 生命周期服务
     * @param objectMapper JSON 序列化器
     * @param operationLogDao 操作审计日志数据访问对象
     */
    public SchedulerJobServiceImpl(SchedulerJobDao jobDao,
                               SchedulerHandlerDao handlerDao,
                               SchedulerJobVersionDao jobVersionDao,
                               SchedulerJobLifecycleService lifecycleService,
                               ObjectMapper objectMapper,
                               SchedulerOperationLogDao operationLogDao) {
        this.jobDao = jobDao;
        this.handlerDao = handlerDao;
        this.jobVersionDao = jobVersionDao;
        this.lifecycleService = lifecycleService;
        this.objectMapper = objectMapper;
        this.operationLogDao = operationLogDao;
    }

    @Transactional
    @Override
    public SchedulerJobVO create(SchedulerJobSaveDTO data, String operatorId) {
        validate(data);
        if (jobDao.selectByCode(data.getJobCode()) != null) {
            throw new IllegalArgumentException("Job code already exists");
        }
        SchedulerJobDO job = map(data, new SchedulerJobDO());
        // 任务主键及引用它的 JOB_ID 是 BIGINT，明确使用数字型 Snowflake ID。
        job.setId(UniqueIdFacade.generateSnowflakeId());
        job.setState(JobState.DRAFT);
        job.setScheduleVersion(1L);
        job.setSyncStatus(SyncStatus.PENDING);
        job.setVersion(0L);
        job.setCreatorId(operatorId);
        job.setModifierId(operatorId);
        jobDao.insert(job);
        jobVersionDao.insertSnapshot(job);
        operationLogDao.insertSuccess("CREATE", "JOB", String.valueOf(job.getId()), operatorId, null);
        return toVO(job);
    }

    @Transactional
    @Override
    public SchedulerJobVO update(String jobId, SchedulerJobSaveDTO data, String operatorId) {
        validate(data);
        SchedulerJobDO job = required(jobId);
        if (!job.getJobCode().equals(data.getJobCode())) {
            throw new IllegalArgumentException("Job code cannot be changed after creation");
        }
        map(data, job);
        job.setModifierId(operatorId);
        if (jobDao.updateDefinition(job) != 1) {
            throw new IllegalStateException("Concurrent scheduler job update detected");
        }
        SchedulerJobDO refreshed = required(jobId);
        jobVersionDao.insertSnapshot(refreshed);
        operationLogDao.insertSuccess("UPDATE", "JOB", String.valueOf(jobId), operatorId, null);
        return toVO(refreshed);
    }

    @Override
    public List<SchedulerJobVO> list(SchedulerJobQO query) {
        return toVOList(jobDao.selectPage(query));
    }

    @Override
    public SchedulerJobVO get(String jobId) {
        return toVO(required(jobId));
    }

    @Transactional
    @Override
    public SchedulerJobVO transition(String jobId, JobEvent event, String operatorId) {
        SchedulerJobDO job = lifecycleService.transition(jobId, event, operatorId);
        operationLogDao.insertSuccess(event.name(), "JOB", String.valueOf(jobId), operatorId, null);
        return toVO(job);
    }

    /**
     * 生成任务详情展示数据。
     *
     * @param job 任务记录
     * @return 任务视图
     */
    private SchedulerJobVO toVO(SchedulerJobDO job) {
        SchedulerJobVO vo = new SchedulerJobVO();
        BeanUtils.copyProperties(job, vo);
        return vo;
    }

    /**
     * 批量转换调度任务列表。
     *
     * @param jobs 任务集合
     * @return 任务视图列表
     */
    private List<SchedulerJobVO> toVOList(List<SchedulerJobDO> jobs) {
        ArrayList<SchedulerJobVO> result = new ArrayList<SchedulerJobVO>(jobs.size());
        for (SchedulerJobDO job : jobs) {
            result.add(toVO(job));
        }
        return result;
    }

    /**
     * 检查调度类型及其触发参数。
     *
     * @param data 业务数据
     * @param type 目标类型
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private static void validateScheduleType(SchedulerJobSaveDTO data, ScheduleType type) {
        if (type == ScheduleType.CRON && !CronExpression.isValidExpression(data.getCronExpression())) {
            throw new IllegalArgumentException("Invalid Quartz cron expression");
        }
        if (type == ScheduleType.FIXED_INTERVAL && (data.getIntervalSeconds() == null || data.getIntervalSeconds() <= 0)) {
            throw new IllegalArgumentException("intervalSeconds must be positive");
        }
        if (type == ScheduleType.ONE_TIME && (data.getStartAt() == null || data.getStartAt().isBlank())) {
            throw new IllegalArgumentException("startAt is required for ONE_TIME schedule");
        }
    }

    /**
     * 校验超时、重试与并发策略。
     *
     * @param data 业务数据
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private static void validateExecutionPolicy(SchedulerJobSaveDTO data) {
        if (data.getTimeoutMs() == null || data.getTimeoutMs() < 1000L || data.getTimeoutMs() > 86400000L) {
            throw new IllegalArgumentException("timeoutMs must be between 1000 and 86400000");
        }
        if (data.getMaxAttempts() == null || data.getMaxAttempts() < 1 || data.getMaxAttempts() > 20) {
            throw new IllegalArgumentException("maxAttempts must be between 1 and 20");
        }
        if (data.getRetryIntervalSeconds() == null
                || data.getRetryIntervalSeconds() < 1
                || data.getRetryIntervalSeconds() > 86400) {
            throw new IllegalArgumentException("retryIntervalSeconds must be between 1 and 86400");
        }
    }

    /**
     * 核验调度任务定义的完整性。
     *
     * @param data 业务数据
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private void validate(SchedulerJobSaveDTO data) {
        SchedulerHandlerDO handler = handlerDao.selectOne(data.getApplicationName(), data.getHandlerName());
        if (handler == null || !"ONLINE".equals(handler.getStatus())) {
            throw new IllegalArgumentException("Handler is not registered and online for target application");
        }
        validateDefinition(data, objectMapper);
    }

    /**
     * 校验管理端与服务注册端共用的调度定义。
     */
    static void validateDefinition(SchedulerJobSaveDTO data, ObjectMapper objectMapper) {
        ScheduleType type;
        try {
            type = ScheduleType.valueOf(data.getScheduleType());
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("Unsupported schedule type", ex);
        }
        validateScheduleType(data, type);
        try {
            ZoneId.of(data.getTimeZone());
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("Invalid IANA time zone", ex);
        }
        validateExecutionPolicy(data);
        MisfirePolicy.valueOf(data.getMisfirePolicy());
        ConcurrencyPolicy.valueOf(data.getConcurrencyPolicy());
        if (data.getStartAt() != null && !data.getStartAt().isBlank()) {
            LocalDateTime.parse(data.getStartAt());
        }
        validateParameters(data.getParametersJson(), objectMapper);
    }

    /**
     * 检查任务参数格式及长度。
     *
     * @param parametersJson 任务参数文本
     * @param objectMapper 对象映射器
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private static void validateParameters(String parametersJson, ObjectMapper objectMapper) {
        if (parametersJson == null || parametersJson.isBlank()) {
            return;
        }
        if (parametersJson.length() > MAX_PARAMETER_LENGTH) {
            throw new IllegalArgumentException("parametersJson exceeds 16 KiB limit");
        }
        try {
            JsonNode root = objectMapper.readTree(parametersJson);
            rejectSensitiveKeys(root);
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalArgumentException("parametersJson must be valid JSON");
        }
    }

    /**
     * 递归拒绝参数中的敏感键。
     *
     * @param node 当前节点
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private static void rejectSensitiveKeys(JsonNode node) {
        if (node == null) {
            return;
        }
        if (node.isObject()) {
            Iterator<Map.Entry<String, JsonNode>> fields = node.properties().iterator();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                if (DENIED_PARAMETER_NAMES.contains(field.getKey().toLowerCase())) {
                    throw new IllegalArgumentException("Sensitive credential fields are not allowed in scheduler parameters");
                }
                rejectSensitiveKeys(field.getValue());
            }
        } else if (node.isArray()) {
            for (JsonNode child : node) {
                rejectSensitiveKeys(child);
            }
        }
    }

    /**
     * 映射任务定义中的可写属性。
     *
     * @param data 业务数据
     * @param job 任务记录
     * @return 待写入的任务记录
     */
    private SchedulerJobDO map(SchedulerJobSaveDTO data, SchedulerJobDO job) {
        job.setJobCode(data.getJobCode());
        job.setJobName(data.getJobName());
        job.setApplicationName(data.getApplicationName());
        job.setHandlerName(data.getHandlerName());
        job.setDescription(data.getDescription());
        job.setScheduleType(data.getScheduleType());
        job.setCronExpression(data.getCronExpression());
        job.setIntervalSeconds(data.getIntervalSeconds());
        job.setStartAt(data.getStartAt() == null || data.getStartAt().isBlank()
                ? null : LocalDateTime.parse(data.getStartAt()));
        job.setTimeZone(data.getTimeZone());
        job.setMisfirePolicy(data.getMisfirePolicy());
        job.setConcurrencyPolicy(data.getConcurrencyPolicy());
        job.setTimeoutMs(data.getTimeoutMs());
        job.setMaxAttempts(data.getMaxAttempts());
        job.setRetryIntervalSeconds(data.getRetryIntervalSeconds());
        job.setParametersJson(data.getParametersJson());
        return job;
    }

    /**
     * 按标识查找待管理的任务。
     *
     * @param jobId 任务标识
     * @return 指定任务
     * @throws IllegalArgumentException 未找到指定记录
     */
    private SchedulerJobDO required(String jobId) {
        SchedulerJobDO job = jobDao.selectById(jobId);
        if (job == null) {
            throw new IllegalArgumentException("Scheduler job not found: " + jobId);
        }
        return job;
    }
}
