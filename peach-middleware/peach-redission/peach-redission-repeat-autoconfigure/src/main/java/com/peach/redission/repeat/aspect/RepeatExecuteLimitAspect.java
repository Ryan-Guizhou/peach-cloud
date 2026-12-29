package com.peach.redission.repeat.aspect;

import com.peach.common.response.Response;
import com.peach.common.util.desensitize.DesensitizeUtil;
import com.peach.redission.common.LocalCacheLock;
import com.peach.redission.common.LockInfoHandle;
import com.peach.redission.common.LockInfoHandleFactory;
import com.peach.redission.common.LockInfoType;
import com.peach.redission.common.RedissionDataHandle;
import com.peach.redission.distrbutedlock.locker.DistributedLocker;
import com.peach.redission.distrbutedlock.locker.LockType;
import com.peach.redission.distrbutedlock.manage.DistrbutedLockerFactory;
import com.peach.redission.distrbutedlock.support.LockScope;
import com.peach.redission.repeat.annoation.RepeatLimit;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.annotation.Order;

import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;

/**
 * 防重放切面。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/4 17:29
 */
@Slf4j
@Aspect
@Order(100)
public class RepeatExecuteLimitAspect {

    /**
     * 区分防重复提交记录的前缀。
     */
    public static final String PREFIX_NAME = "repeat_flag";

    /**
     * 标记本次执行成功的值。
     */
    public static final String SUCCESS_FLAG = "success";

    private final RedissionDataHandle redissionDataHandle;

    private final LockInfoHandleFactory lockInfoHandleFactory;

    private final DistrbutedLockerFactory distrbutedLockerFactory;

    /**
     * 绑定防重复操作的执行依赖。
     *
     * @param lockInfoHandleFactory 锁信息工厂
     * @param redissionDataHandle 锁数据适配器
     * @param localCacheLock 本地缓存锁
     * @param distrbutedLockerFactory 分布式锁工厂
     */
    public RepeatExecuteLimitAspect(LockInfoHandleFactory lockInfoHandleFactory, RedissionDataHandle redissionDataHandle, LocalCacheLock localCacheLock, DistrbutedLockerFactory distrbutedLockerFactory) {
        this.lockInfoHandleFactory = lockInfoHandleFactory;
        this.redissionDataHandle = redissionDataHandle;
        this.distrbutedLockerFactory = distrbutedLockerFactory;
    }


    /**
     * 方法级防重优先于类级防重，类注解作用于经 Spring AOP 代理的方法。
     */
    @Around("@annotation(com.peach.redission.repeat.annoation.RepeatLimit) || "
            + "@within(com.peach.redission.repeat.annoation.RepeatLimit)")
    public Object aroundAnnotated(ProceedingJoinPoint joinPoint) throws Throwable {
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();
        Class<?> targetClass = joinPoint.getTarget().getClass();
        Method targetMethod = AopUtils.getMostSpecificMethod(method, targetClass);
        RepeatLimit annotation = AnnotatedElementUtils.findMergedAnnotation(targetMethod, RepeatLimit.class);
        if (annotation == null) {
            annotation = AnnotatedElementUtils.findMergedAnnotation(method, RepeatLimit.class);
        }
        if (annotation == null) {
            annotation = AnnotatedElementUtils.findMergedAnnotation(targetClass, RepeatLimit.class);
        }
        if (annotation == null) {
            return joinPoint.proceed();
        }
        return around(joinPoint, annotation);
    }

    /**
     * 执行已解析的防重策略，保留原有入口供兼容测试使用。
     */
    public Object around(ProceedingJoinPoint joinPoint, RepeatLimit repeatLimit) throws Throwable {

        long durationTime = repeatLimit.durationTime();
        String message = repeatLimit.message();
        LockInfoHandle lockHandle = lockInfoHandleFactory.getLockHandle(LockInfoType.REPEAT_EXECUTED);
        String lockName = repeatLimit.scoped()
                ? LockScope.scopedKey("REPEAT_EXECUTE_LIMIT", repeatLimit.name(), repeatLimit.keys(), joinPoint.getArgs())
                : lockHandle.getLockName(joinPoint, repeatLimit.name(), repeatLimit.keys());
        String repeatFlagName = PREFIX_NAME + lockName;
        String flagObject = redissionDataHandle.get(repeatFlagName);
        if (SUCCESS_FLAG.equals(flagObject)){
            throw repeatLimit.scoped() ? LockScope.busy() : new IllegalStateException(message);
        }

        // 只使用跨实例分布式锁；本地锁会增加锁排序与锁对象生命周期风险。
        DistributedLocker locker = distrbutedLockerFactory.getDistrbutedLocker(LockType.FAIR);
        boolean acquired = LockScope.tryAcquire(locker, lockName, LockType.FAIR, TimeUnit.SECONDS, 0);
        if (!acquired) {
            throw repeatLimit.scoped() ? LockScope.busy() : new IllegalStateException(message);
        }
        try (LockScope scope = new LockScope(locker, lockName)) {
            if (SUCCESS_FLAG.equals(redissionDataHandle.get(repeatFlagName))) {
                throw repeatLimit.scoped() ? LockScope.busy() : new IllegalStateException(message);
            }
            Object result = joinPoint.proceed();
            boolean completed = result != null || !repeatLimit.scoped()
                    || (joinPoint.getSignature() instanceof MethodSignature signature
                    && signature.getReturnType() == void.class);
            if (durationTime > 0 && completed && (!(result instanceof Response response)
                    || (response.getCode() != null && response.isSuccess()))) {
                scope.afterCommit(() -> markSuccessful(repeatFlagName, durationTime));
            }
            return result;
        }
    }

    /**
     * 业务已执行后写入短时标记，存储结果未知时禁止盲目重试。
     *
     * @param key 防重标记键
     * @param seconds 有效秒数
     * @throws IllegalStateException 标记写入失败
     */
    private void markSuccessful(String key, long seconds) {
        try {
            redissionDataHandle.set(key, SUCCESS_FLAG, seconds, TimeUnit.SECONDS);
        } catch (RuntimeException failure) {
            log.error("Repeat guard persistence failed after execution", DesensitizeUtil.forLog(failure));
            throw new IllegalStateException(
                    "Business action executed, but repeat guard state is unknown; do not retry blindly", failure);
        }
    }
}
