package com.peach.setting.service.support;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 协调事务提交时机和后续回调的执行。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/9 19:00
 */
public final class TransactionUtils {

    private TransactionUtils() {
    }

    /**
     * 在事务成功提交后执行回调。
     *
     * @param action 操作名称
     */
    public static void runAfterCommit(Runnable action) {
        if (action == null) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new AfterCommitSynchronization(action));
        } else {
            action.run();
        }
    }

    /**
     * 在事务成功提交后触发已登记的操作。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/9 19:00
     */
    private static final class AfterCommitSynchronization implements TransactionSynchronization {

        private final Runnable action;

        private AfterCommitSynchronization(Runnable action) {
            this.action = action;
        }

        @Override
        public void afterCommit() {
            action.run();
        }
    }
}
