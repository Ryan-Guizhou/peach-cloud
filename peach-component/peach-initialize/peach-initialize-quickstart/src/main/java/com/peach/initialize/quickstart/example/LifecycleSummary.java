package com.peach.initialize.quickstart.example;

import com.peach.initialize.quickstart.status.InitializeStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 全部启动 Runner 完成后报告四阶段观察结果，避免提前读取未执行的 Runner 阶段。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LifecycleSummary {

    private final InitializeStatus status;

    @EventListener(ApplicationReadyEvent.class)
    public void reportStages() {
        log.info("Initialization lifecycle stages completed, stages={}", status.lifecycleStages());
    }
}
