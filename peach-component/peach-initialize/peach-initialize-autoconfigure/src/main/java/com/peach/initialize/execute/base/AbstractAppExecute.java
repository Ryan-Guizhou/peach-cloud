package com.peach.initialize.execute.base;

import com.peach.initialize.config.InitializeProperties;
import com.peach.initialize.execute.InitializeTaskExecutor;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * 将当前容器的生命周期回调交给对应阶段的任务执行器。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/16 14:55
 */
public abstract class AbstractAppExecute {

    protected final ConfigurableApplicationContext context;

    private final InitializeTaskExecutor executor;

    protected AbstractAppExecute(ConfigurableApplicationContext context) {
        this(context, new InitializeTaskExecutor(new InitializeProperties()));
    }

    protected AbstractAppExecute(ConfigurableApplicationContext context, InitializeTaskExecutor executor) {
        this.context = context;
        this.executor = executor;
    }

    /**
     * 通过同一执行器记录当前阶段的任务结果。
     */
    protected void executeInit() {
        executor.execute(context, type());
    }

    /**
     * 确定本次回调负责的初始化阶段。
     *
     * @return 与处理器匹配的阶段标识
     */
    public abstract String type();
}
