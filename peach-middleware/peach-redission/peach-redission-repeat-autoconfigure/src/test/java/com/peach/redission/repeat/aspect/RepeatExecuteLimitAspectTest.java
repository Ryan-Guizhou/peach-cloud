package com.peach.redission.repeat.aspect;

import com.peach.redission.common.LocalCacheLock;
import com.peach.redission.common.LockInfoHandle;
import com.peach.redission.common.LockInfoHandleFactory;
import com.peach.redission.common.LockInfoType;
import com.peach.redission.common.RedissionDataHandle;
import com.peach.redission.distrbutedlock.locker.DistributedLocker;
import com.peach.redission.distrbutedlock.locker.LockType;
import com.peach.redission.distrbutedlock.manage.DistrbutedLockerFactory;
import com.peach.redission.repeat.annoation.RepeatLimit;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * 防重复成功标记保存失败的状态可见性测试。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/10 00:00
 */
class RepeatExecuteLimitAspectTest {

    /**
     * 验证业务成功后标记保存失败可被感知。
     */
    @Test
    void markerPersistenceFailureAfterBusinessSuccessMustBeVisible() throws Throwable {
        LockInfoHandleFactory infoFactory = mock(LockInfoHandleFactory.class);
        LockInfoHandle info = mock(LockInfoHandle.class);
        RedissionDataHandle data = mock(RedissionDataHandle.class);
        DistrbutedLockerFactory lockerFactory = mock(DistrbutedLockerFactory.class);
        DistributedLocker locker = mock(DistributedLocker.class);
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        RepeatLimit repeatLimit = mock(RepeatLimit.class);

        when(infoFactory.getLockHandle(LockInfoType.REPEAT_EXECUTED)).thenReturn(info);
        when(info.getLockName(eq(joinPoint), anyString(), any(String[].class))).thenReturn("order:1");
        when(repeatLimit.name()).thenReturn("order");
        when(repeatLimit.keys()).thenReturn(new String[]{"id"});
        when(repeatLimit.message()).thenReturn("Duplicate request");
        when(repeatLimit.durationTime()).thenReturn(30L);
        when(lockerFactory.getDistrbutedLocker(LockType.FAIR)).thenReturn(locker);
        when(locker.tryLock("order:1", TimeUnit.SECONDS, 0L)).thenReturn(true);
        when(joinPoint.proceed()).thenReturn("accepted");
        doThrow(new IllegalStateException("redis unavailable"))
                .when(data).set("repeat_flagorder:1", "success", 30L, TimeUnit.SECONDS);

        RepeatExecuteLimitAspect aspect = new RepeatExecuteLimitAspect(
                infoFactory, data, new LocalCacheLock(), lockerFactory);

        assertThatThrownBy(() -> aspect.around(joinPoint, repeatLimit))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Business action executed")
                .hasCauseInstanceOf(IllegalStateException.class);
        verify(joinPoint).proceed();
        verify(locker).unlock("order:1");
    }

    /**
     * 为切面测试提供带限次注解的方法。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/11/10 11:22
     */
    @RepeatLimit(name = "class-rule", keys = {"class"}, durationTime = 0)
    static class AnnotatedExample {
        public String inherited() { return "ok"; }

        @RepeatLimit(name = "method-rule", keys = {"method"}, durationTime = 0)
        public String overridden() { return "ok"; }
    }

    /**
     * 验证方法防重优先且不会执行两次。
     */
    @Test
    void resolvesClassLevelAndPrefersMethodLevelWithoutDoubleExecution() throws Throwable {
        LockInfoHandleFactory infoFactory = mock(LockInfoHandleFactory.class);
        LockInfoHandle info = mock(LockInfoHandle.class);
        RedissionDataHandle data = mock(RedissionDataHandle.class);
        DistrbutedLockerFactory lockerFactory = mock(DistrbutedLockerFactory.class);
        DistributedLocker locker = mock(DistributedLocker.class);
        when(infoFactory.getLockHandle(LockInfoType.REPEAT_EXECUTED)).thenReturn(info);
        when(info.getLockName(any(), eq("class-rule"), any(String[].class))).thenReturn("class:key");
        when(info.getLockName(any(), eq("method-rule"), any(String[].class))).thenReturn("method:key");
        when(lockerFactory.getDistrbutedLocker(LockType.FAIR)).thenReturn(locker);
        when(locker.tryLock(anyString(), eq(TimeUnit.SECONDS), eq(0L))).thenReturn(true);
        RepeatExecuteLimitAspect aspect = new RepeatExecuteLimitAspect(
                infoFactory, data, new LocalCacheLock(), lockerFactory);

        ProceedingJoinPoint inherited = pointcut(AnnotatedExample.class.getMethod("inherited"));
        ProceedingJoinPoint overridden = pointcut(AnnotatedExample.class.getMethod("overridden"));
        Assertions.assertThat(aspect.aroundAnnotated(inherited)).isEqualTo("ok");
        Assertions.assertThat(aspect.aroundAnnotated(overridden)).isEqualTo("ok");
        verify(inherited, times(1)).proceed();
        verify(overridden, times(1)).proceed();
        verify(locker).unlock("class:key");
        verify(locker).unlock("method:key");
        verify(info, times(1)).getLockName(any(), eq("class-rule"), any(String[].class));
        verify(info, times(1)).getLockName(any(), eq("method-rule"), any(String[].class));
    }

    /**
     * 获取防重切点用于匹配断言。
     *
     * @param method 调用方法
     * @return 测试连接点
     */
    private static ProceedingJoinPoint pointcut(Method method) throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getMethod()).thenReturn(method);
        when(joinPoint.getTarget()).thenReturn(new AnnotatedExample());
        when(joinPoint.proceed()).thenReturn("ok");
        return joinPoint;
    }

}
