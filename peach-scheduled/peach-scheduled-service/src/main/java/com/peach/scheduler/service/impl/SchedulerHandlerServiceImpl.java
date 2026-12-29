package com.peach.scheduler.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.scheduled.common.JobState;
import com.peach.scheduled.common.SyncStatus;
import com.peach.scheduled.dto.HandlerRegistrationDTO;
import com.peach.scheduled.entity.SchedulerHandlerDO;
import com.peach.scheduled.entity.SchedulerJobDO;
import com.peach.scheduled.qo.SchedulerHandlerQO;
import com.peach.scheduled.vo.SchedulerHandlerVO;
import com.peach.scheduler.dao.SchedulerHandlerDao;
import com.peach.scheduler.dao.SchedulerJobDao;
import com.peach.scheduler.dao.SchedulerJobVersionDao;
import com.peach.scheduler.service.ISchedulerHandlerService;
import org.springframework.beans.BeanUtils;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 接收业务实例上报的处理器能力与心跳，并向管理端提供在线状态。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
@Validated
public class SchedulerHandlerServiceImpl implements ISchedulerHandlerService {

    private final SchedulerHandlerDao handlerDao;

    private final SchedulerJobDao jobDao;

    private final SchedulerJobVersionDao jobVersionDao;
    private final ObjectMapper objectMapper;

    /**
     * 创建实例。
     *
     * @param handlerDao handler Dao。
     * @param jobDao 任务定义 DAO
     * @param jobVersionDao 任务版本 DAO
     */
    public SchedulerHandlerServiceImpl(SchedulerHandlerDao handlerDao, SchedulerJobDao jobDao,
                                       SchedulerJobVersionDao jobVersionDao, ObjectMapper objectMapper) {
        this.handlerDao = handlerDao;
        this.jobDao = jobDao;
        this.jobVersionDao = jobVersionDao;
        this.objectMapper = objectMapper;
    }

    @Transactional
    @Override
    public void register(HandlerRegistrationDTO request) {
        for (HandlerRegistrationDTO.Item item : request.getHandlers()) {
            SchedulerHandlerDO handler = new SchedulerHandlerDO();
            // Handler 主键是 BIGINT，不能依赖可能返回 UUID 的全局默认生成器。
            handler.setId(UniqueIdFacade.generateSnowflakeId());
            handler.setApplicationName(request.getApplicationName());
            handler.setHandlerName(item.getHandlerName());
            handler.setDescription(item.getDescription());
            handler.setInstanceId(request.getInstanceId());
            handlerDao.upsert(handler);
            registerDefaultJob(request.getApplicationName(), item);
        }
    }

    /**
     * 根据注册信息创建缺失的默认任务。
     *
     * @param applicationName 应用名称
     * @param item 当前条目
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private void registerDefaultJob(String applicationName, HandlerRegistrationDTO.Item item) {
        var definition = item.getTask();
        if (definition == null) {
            return;
        }
        if (!applicationName.equals(definition.getApplicationName())
                || !item.getHandlerName().equals(definition.getHandlerName())) {
            throw new IllegalArgumentException("Registered task identity must match its Handler");
        }
        String code = definition.getJobCode();
        SchedulerJobDO existing = jobDao.selectByCode(code);
        if (existing != null) {
            if (!applicationName.equals(existing.getApplicationName())
                    || !item.getHandlerName().equals(existing.getHandlerName())) {
                throw new IllegalArgumentException("Job code belongs to another Handler");
            }
            return;
        }
        SchedulerJobServiceImpl.validateDefinition(definition, objectMapper);
        SchedulerJobDO job = new SchedulerJobDO();
        BeanUtils.copyProperties(definition, job, "startAt");
        if (definition.getStartAt() != null && !definition.getStartAt().isBlank()) {
            job.setStartAt(LocalDateTime.parse(definition.getStartAt()));
        }
        job.setId(UniqueIdFacade.generateSnowflakeId());
        job.setState(JobState.DRAFT);
        job.setScheduleVersion(1L);
        job.setSyncStatus(SyncStatus.SYNCED);
        job.setVersion(0L);
        job.setCreatorId("handler-registration");
        job.setModifierId("handler-registration");
        jobDao.insertRegistered(job);
        SchedulerJobDO stored = jobDao.selectByCodeForUpdate(code);
        if (stored == null || !applicationName.equals(stored.getApplicationName())
                || !item.getHandlerName().equals(stored.getHandlerName())) {
            throw new IllegalArgumentException("Job code belongs to another Handler");
        }
        if (stored != null && job.getId().equals(stored.getId())) {
            jobVersionDao.insertSnapshot(stored);
        }
    }

    @Scheduled(fixedDelayString = "${peach.scheduler.service.handler-offline-scan-ms:60000}")
    @Override
    public void markStaleHandlersOffline() {
        handlerDao.markOfflineBefore(180);
    }


    @Override
    public List<SchedulerHandlerVO> list(SchedulerHandlerQO query) {
        List<SchedulerHandlerDO> handlers = handlerDao.selectFiltered(query);
        List<SchedulerHandlerVO> result = new ArrayList<SchedulerHandlerVO>(handlers.size());
        for (SchedulerHandlerDO handler : handlers) {
            SchedulerHandlerVO vo = new SchedulerHandlerVO();
            BeanUtils.copyProperties(handler, vo);
            result.add(vo);
        }
        return result;
    }
}
