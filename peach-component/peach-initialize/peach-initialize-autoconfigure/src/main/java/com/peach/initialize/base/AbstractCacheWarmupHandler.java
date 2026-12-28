package com.peach.initialize.base;

import org.springframework.context.ConfigurableApplicationContext;

/**
 * 在应用运行器阶段预热可回源的缓存，失败由执行器记录。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/28 10:54
 */
public abstract class AbstractCacheWarmupHandler extends AbstractAppCommandLineHandler {

    @Override
    public InitializeFailurePolicy failurePolicy() {
        return InitializeFailurePolicy.CONTINUE;
    }

    @Override
    public boolean optional() {
        return true;
    }

    @Override
    public void executeInitialize(ConfigurableApplicationContext context) {
        warmUp();
    }

    /**
     * 通过业务查询入口预热缓存，未获得有效数据时向执行器报告异常。
     */
    protected abstract void warmUp();
}
