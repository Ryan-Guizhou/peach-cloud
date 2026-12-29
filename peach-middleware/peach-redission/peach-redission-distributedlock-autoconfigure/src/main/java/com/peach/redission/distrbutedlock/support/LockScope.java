package com.peach.redission.distrbutedlock.support;

import com.peach.common.audit.AuditContext;
import com.peach.common.exception.LockException;
import com.peach.common.util.desensitize.DesensitizeUtil;
import com.peach.redission.distrbutedlock.locker.DistributedLocker;
import com.peach.redission.distrbutedlock.locker.LockType;
import io.micrometer.core.instrument.Metrics;
import lombok.extern.slf4j.Slf4j;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.concurrent.TimeUnit;

/**
 * 统一锁键编码和持锁范围，外层事务存在时延迟至事务完成释放。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/29 08:33
 */
@Slf4j
public final class LockScope implements AutoCloseable {

    /** 仅解析开发者在注解中声明的锁键表达式。 */
    private static final SpelExpressionParser PARSER = new SpelExpressionParser();
    private final DistributedLocker locker;
    private final String key;
    private final boolean transactional;

    /**
     * 按指定等待上限申请锁，仅将锁类型和结果写入计时指标。
     *
     * @param locker 实际获取锁的策略
     * @param key 完整资源键
     * @param type 指标中的锁类型
     * @param unit 等待时间单位
     * @param waitTime 等待上限，零表示立即尝试
     * @return 当前线程是否成功获取锁
     */
    public static boolean tryAcquire(DistributedLocker locker, String key, LockType type,
                                     TimeUnit unit, long waitTime) {
        long start = System.nanoTime();
        String result = "error";
        try {
            boolean acquired = locker.tryLock(key, unit, waitTime);
            result = acquired ? "acquired" : "busy";
            if (!acquired && Thread.currentThread().isInterrupted()) {
                result = "interrupted";
            }
            return acquired;
        } finally {
            try {
                Metrics.timer("peach.lock.wait", "type", type.name(), "result", result)
                        .record(System.nanoTime() - start, TimeUnit.NANOSECONDS);
            } catch (RuntimeException failure) {
                log.warn("Lock timing unavailable", DesensitizeUtil.forLog(failure));
            }
        }
    }

    /**
     * 接管当前线程已获得的锁，有外层事务时由事务完成回调释放。
     *
     * @param locker 获取该锁的策略
     * @param key 持有的完整锁键
     * @throws IllegalStateException 活跃事务无法注册同步回调
     */
    public LockScope(DistributedLocker locker, String key) {
        this.locker = locker;
        this.key = key;
        transactional = TransactionSynchronizationManager.isActualTransactionActive();
        if (transactional) {
            try {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        locker.unlock(key);
                    }
                });
            } catch (RuntimeException failure) {
                locker.unlock(key);
                throw failure;
            }
        }
    }

    /**
     * 在事务成功提交后执行动作，无外层事务时直接执行。
     *
     * @param action 成功后写入防重标记的动作
     */
    public void afterCommit(Runnable action) {
        if (!transactional) {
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

    @Override
    public void close() {
        if (!transactional) {
            locker.unlock(key);
        }
    }

    /**
     * 按长度编码各段后计算摘要，避免分隔符冲突和原始标识泄露。
     *
     * @param parts 按业务契约排列的非空资源标识
     * @return 可用于模板和注解的统一资源摘要
     * @throws IllegalArgumentException 任一标识为空
     * @throws IllegalStateException 摘要算法不可用
     */
    public static String resource(String... parts) {
        StringBuilder value = new StringBuilder();
        for (String part : parts) {
            if (part == null || part.isBlank()) {
                throw new IllegalArgumentException("Invalid request parameters");
            }
            value.append(part.length()).append(':').append(part);
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException failure) {
            throw new IllegalStateException("SHA-256 unavailable", failure);
        }
    }

    /**
     * 从审计上下文确定机构，仅执行注解预定义的参数表达式。
     *
     * @param prefix 锁类别前缀
     * @param name 业务操作名
     * @param keys 注解声明的表达式数组
     * @param args 本次方法实参
     * @return 包含业务名称和资源摘要的锁键
     * @throws IllegalStateException 当前机构缺失
     * @throws IllegalArgumentException 资源标识为空
     */
    public static String scopedKey(String prefix, String name, String[] keys, Object[] args) {
        StandardEvaluationContext context = new StandardEvaluationContext();
        for (int i = 0; i < args.length; i++) {
            context.setVariable("p" + i, args[i]);
        }
        String[] parts = new String[keys.length + 1];
        parts[0] = AuditContext.requireOrgId();
        for (int i = 0; i < keys.length; i++) {
            parts[i + 1] = PARSER.parseExpression(keys[i]).getValue(context, String.class);
        }
        return prefix + ":" + name + ":" + resource(parts);
    }

    /**
     * 区分资源竞争与等待中断，保留当前线程的中断标志。
     *
     * @return 可交由统一异常处理器翻译的繁忙异常
     * @throws IllegalStateException 等待期间线程被中断
     */
    public static LockException busy() {
        if (Thread.currentThread().isInterrupted()) {
            throw new IllegalStateException("Distributed lock wait interrupted");
        }
        return new LockException("Too many requests, try again later", null);
    }
}
