package com.peach.auth.service.support;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 启动时废弃旧目录世代，周期恢复提交失败或 Redis 丢失的安全读模型。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class AuthorizationRecovery {

    private final AuthorizationChangeService changes;

    @EventListener(ApplicationReadyEvent.class)
    public void initialize() {
        recover(true);
    }

    @Scheduled(fixedDelayString = "${peach.security.recovery-delay-ms:5000}")
    public void retry() {
        recover(false);
    }

    /**
     * 执行权限域恢复；失败时保留待恢复状态并记录异常类型，不伪造成功。
     * @param invalidate 是否先失效现有授权世代
     */
    private void recover(boolean invalidate) {
        try {
            changes.recoverAll(invalidate);
        } catch (RuntimeException exception) {
            log.error("Authorization recovery pending, reason={}", exception.getClass().getSimpleName());
        }
    }
}
