package com.peach.setting.launch.scheduler;

import com.peach.scheduler.annotation.PeachJob;
import com.peach.scheduler.core.JobContext;
import com.peach.scheduler.core.JobHandler;
import com.peach.scheduler.core.JobResult;
import com.peach.setting.service.support.SettingRevisionPublisher;
import com.peach.setting.service.impl.NoticeDispatchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 补偿配置发布与公告触达，业务状态支持重复领取。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:41
 */
@Slf4j
@Component
@RequiredArgsConstructor
@PeachJob(value = "settingPublication", jobCode = "setting_publication_retry",
        jobName = "平台配置发布与公告触达补偿", description = "重试待发布版本与公告接收事件")
public class SettingPublicationJob implements JobHandler {

    private final SettingRevisionPublisher publisher;

    private final NoticeDispatchService dispatch;

    @Override
    public JobResult execute(JobContext context) {
        boolean settingsPublished = false;
        boolean noticesDelivered = false;
        try {
            publisher.publish();
            settingsPublished = true;
        } catch (RuntimeException exception) {
            log.warn("Setting publication remains pending, reason={}", exception.getClass().getSimpleName());
        }
        try {
            noticesDelivered = dispatch.dispatch();
        } catch (RuntimeException exception) {
            log.warn("Notice delivery remains pending, reason={}", exception.getClass().getSimpleName());
        }
        return settingsPublished && noticesDelivered ? JobResult.success()
                : JobResult.failure("PUBLICATION_PENDING", "Settings or notice deliveries remain pending");
    }
}
