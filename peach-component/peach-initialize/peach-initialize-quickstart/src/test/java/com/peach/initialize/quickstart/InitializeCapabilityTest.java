package com.peach.initialize.quickstart;

import com.peach.initialize.constant.InitializeHandlerType;
import com.peach.initialize.quickstart.example.HandlerOrderExample;
import com.peach.initialize.quickstart.example.WarmupStatusExample;
import com.peach.initialize.quickstart.handler.CacheWarmupInitializeHandler;
import com.peach.initialize.quickstart.status.InitializeStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证自定义 {@code InitializeHandler} 在启动编排中写入成功标记，并按 {@code executeOrder} 执行。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 18:20
 */
@SpringBootTest(properties = "quickstart.initialize.demo.enabled=false")
class InitializeCapabilityTest {

    private final WarmupStatusExample warmupStatusExample;

    private final HandlerOrderExample handlerOrderExample;

    private final CacheWarmupInitializeHandler cacheWarmupInitializeHandler;

    private final InitializeStatus initializeStatus;

    /**
     * 使用应用启动后的预热处理器和状态记录核对执行次序。
     */
    @Autowired
    InitializeCapabilityTest(WarmupStatusExample warmupStatusExample,
            HandlerOrderExample handlerOrderExample,
            CacheWarmupInitializeHandler cacheWarmupInitializeHandler,
            InitializeStatus initializeStatus) {
        this.warmupStatusExample = warmupStatusExample;
        this.handlerOrderExample = handlerOrderExample;
        this.cacheWarmupInitializeHandler = cacheWarmupInitializeHandler;
        this.initializeStatus = initializeStatus;
    }

    @Test
    void shouldObserveAllFourLifecycleStagesAfterStartup() {
        assertThat(initializeStatus.lifecycleStages()).containsExactlyInAnyOrder(
                "APP_INITIALIZING_BEAN", "APP_POSTCONSTRUCT", "APP_EVENT_LISTENER", "APP_COMMAND_LINE_RUNNER");
    }

    /**
     * 验证启动后可观测预热成功状态。
     */
    @Test
    void shouldMarkWarmupSuccessAfterStartedEvent() {
        assertThat(cacheWarmupInitializeHandler.type()).isEqualTo(InitializeHandlerType.APP_EVENT_LISTENER);
        assertThat(warmupStatusExample.isWarmedUp()).isTrue();
        assertThat(warmupStatusExample.warmupPayload()).isEqualTo(InitializeStatus.WARMUP_PAYLOAD);
    }

    /**
     * 验证同类型处理器按配置顺序运行。
     */
    @Test
    void shouldExecuteSameTypeHandlersByExecuteOrder() {
        assertThat(handlerOrderExample.warmupOrder()).isLessThan(handlerOrderExample.resourceCheckOrder());
        assertThat(handlerOrderExample.executedHandlers()).isEqualTo(List.of(
                InitializeStatus.HANDLER_CACHE_WARMUP,
                InitializeStatus.HANDLER_RESOURCE_CHECK));
    }
}
