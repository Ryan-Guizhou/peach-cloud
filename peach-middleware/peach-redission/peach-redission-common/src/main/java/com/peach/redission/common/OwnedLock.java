package com.peach.redission.common;

import org.redisson.api.RLock;

import java.util.concurrent.TimeUnit;

/**
 * 保留原有 Redis 锁名，等待中断交给调用方处理，关闭时仅释放当前线程持有的锁。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/29 08:42
 */
public final class OwnedLock implements AutoCloseable {

    private final RLock lock;
    private final boolean acquired;

    /**
     * 沿用现有锁名和等待策略，未获取时关闭操作不释放其他线程的锁。
     *
     * @param lock 当前业务使用的锁句柄
     * @param waitSeconds 最长等待秒数
     * @throws InterruptedException 等待被中断，调用方需要恢复中断状态
     */
    public OwnedLock(RLock lock, long waitSeconds) throws InterruptedException {
        this.lock = lock;
        this.acquired = lock.tryLock(waitSeconds, TimeUnit.SECONDS);
    }

    public boolean acquired() {
        return acquired;
    }

    /**
     * 在替换旧会话之前再次检查当前线程的所有权。
     *
     * @return 本次获取成功且当前仍持有锁时为真
     */
    public boolean held() {
        return acquired && lock.isHeldByCurrentThread();
    }

    @Override
    public void close() {
        if (held()) {
            lock.unlock();
        }
    }
}
