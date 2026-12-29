package com.peach.redission.distrbutedlock.strategy;

/**
 * 锁TimeOut策略。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/26 9:47
 */
public enum LockTimeOutStrategy implements LockTimeOutHandler{

    FAIL(){
        @Override
        public void handler(String lockName) {
            throw new IllegalStateException("Too many requests, try again later");
        }
    },

}
