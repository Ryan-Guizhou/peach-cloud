package com.peach.initialize.base;

import org.springframework.context.ConfigurableApplicationContext;

/**
 * 声明启动任务的触发阶段、执行顺序与失败策略。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/16 14:50
 */
public interface InitializeHandler {

    /**
     * 指定由哪个生命周期回调触发任务。
     *
     * @return InitializeHandlerType 中声明的阶段标识
     */
    String type();

    /**
     * 提供稳定的任务标识。
     *
     * @return 返回空引用时使用 Spring Bean 名称
     */
    default String taskName() {
        return null;
    }

    /**
     * 指定任务异常的处理方式。
     *
     * @return 旧任务默认中断启动
     */
    default InitializeFailurePolicy failurePolicy() {
        return InitializeFailurePolicy.FAIL_FAST;
    }

    /**
     * 指定是否允许通过配置关闭任务。
     *
     * @return 默认禁止跳过必要初始化
     */
    default boolean optional() {
        return false;
    }

    /**
     * 指定没有外部配置时的执行意图。
     *
     * @return 可选任务默认启用
     */
    default boolean enabledByDefault() {
        return true;
    }

    /**
     * 同一阶段按顺序值升序执行，顺序相同时按任务名排序。
     *
     * @return 非空顺序值
     */
    Integer executeOrder();

    /**
     * 同步完成任务，运行时异常交由执行器按失败策略处理。
     *
     * @param context 触发任务的应用上下文
     */
    void executeInitialize(ConfigurableApplicationContext context);

    /**
     * 判断当前实例是否有需要初始化的资源。
     *
     * @return 无资源时返回 false 并记录跳过
     */
    default boolean applicable() {
        return true;
    }
}
