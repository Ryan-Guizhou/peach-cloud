package com.peach.initialize.quickstart.handler;

import lombok.RequiredArgsConstructor;
import com.peach.initialize.quickstart.status.InitializeStatus;

import org.springframework.stereotype.Indexed;
import com.peach.initialize.base.AbstractAppCommandLineHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

/**
 * 记录 ApplicationRunner 阶段的初始化动作。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/16 15:33
 */
@Slf4j
@Indexed
@Component
@RequiredArgsConstructor
public class CustomCommandLineRunner extends AbstractAppCommandLineHandler {

    private final InitializeStatus initializeStatus;

    @Override
    public Integer executeOrder() {
        return 1;
    }

    @Override
    public void executeInitialize(ConfigurableApplicationContext context) {
        initializeStatus.recordStage("APP_COMMAND_LINE_RUNNER");
        log.info("ApplicationRunner initialization completed");
    }
}
