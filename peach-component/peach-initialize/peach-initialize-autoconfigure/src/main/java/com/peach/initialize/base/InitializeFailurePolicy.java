package com.peach.initialize.base;

/**
 * 控制单个初始化任务失败后是否继续启动。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/28 10:54
 */
public enum InitializeFailurePolicy {
    /**
     * 保留原始异常并终止启动。
     */
    FAIL_FAST,
    /**
     * 记录失败并继续后续任务。
     */
    CONTINUE
}
