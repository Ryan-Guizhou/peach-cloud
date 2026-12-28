package com.peach.initialize.base;

import com.peach.initialize.constant.InitializeHandlerType;

/**
 * 处理属性注入完成时的初始化任务。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/28 10:54
 */
public abstract class AbstractAppInitializingBeanHandler implements InitializeHandler {

    @Override
    public String type() {
        return InitializeHandlerType.APP_INITIALIZING_BEAN;
    }
}
