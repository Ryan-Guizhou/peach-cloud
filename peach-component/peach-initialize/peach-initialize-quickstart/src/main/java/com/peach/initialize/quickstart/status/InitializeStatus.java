package com.peach.initialize.quickstart.status;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 记录启动初始化的成功标记与同类型 Handler 实际执行顺序。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 18:20
 */
@Slf4j
@Component
public class InitializeStatus {

    /**
     * 执行缓存预热的处理器名称。
     */
    public static final String HANDLER_CACHE_WARMUP = "cache-warmup";

    /**
     * 执行资源检查的处理器名称。
     */
    public static final String HANDLER_RESOURCE_CHECK = "resource-check";

    /**
     * 示例预热任务输入。
     */
    public static final String WARMUP_PAYLOAD = "cache-ready";

    private final AtomicBoolean warmedUp = new AtomicBoolean(false);

    private final AtomicReference<String> warmupPayload = new AtomicReference<>();

    private final CopyOnWriteArrayList<String> executedHandlers = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<String> lifecycleStages = new CopyOnWriteArrayList<>();

    /**
     * 记录已实际到达的生命周期阶段，不将不同阶段的顺序当成 executeOrder 契约。
     *
     * @param stage 生命周期阶段
     */
    public void recordStage(String stage) {
        lifecycleStages.add(stage);
    }

    /**
     * 获取已实际执行的阶段快照。
     *
     * @return 阶段观察结果
     */
    public List<String> lifecycleStages() {
        return List.copyOf(lifecycleStages);
    }

    /**
     * 记录一次 Handler 执行，顺序即编排结果。
     *
     * @param handlerName 处理器标识
     */
    public void record(String handlerName) {
        executedHandlers.add(handlerName);
        log.info("initialize handler recorded, name={}, sequence={}", handlerName, executedHandlers.size());
    }

    /**
     * 写入预热成功标记。
     *
     * @param payload 预热结果摘要
     */
    public void markWarmedUp(String payload) {
        warmupPayload.set(payload);
        warmedUp.set(true);
        log.info("initialize warmup marked, payload={}", payload);
    }

    public boolean isWarmedUp() {
        return warmedUp.get();
    }

    public String getWarmupPayload() {
        return warmupPayload.get();
    }

    /**
     * @return 已按实际执行顺序记录的 Handler 标识
     */
    public List<String> executedHandlers() {
        return List.copyOf(executedHandlers);
    }
}
