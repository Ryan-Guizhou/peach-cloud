package com.peach.auth.service.support;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 数据库提交成功后刷新权限，回滚时不发布权限变更。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 16:00
 */
public final class PermissionRefreshSupport {

    private PermissionRefreshSupport() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 注册提交后动作；无事务时立即执行，刷新失败向调用方传播。
     *
     * @param action 权限缓存刷新动作
     */
    public static void afterCommit(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }
}
