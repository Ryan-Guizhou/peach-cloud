package com.peach.redission.distrbutedlock;

import com.peach.redission.common.LockInfoHandle;
import com.peach.redission.common.LockInfoHandleFactory;
import com.peach.redission.common.LockInfoType;
import com.peach.redission.distrbutedlock.aspect.DistrbutedLockAspect;
import com.peach.redission.distrbutedlock.lockinfo.impl.DistributedLockInfoHandle;
import com.peach.redission.distrbutedlock.manage.DistrbutedLockerFactory;
import com.peach.redission.distrbutedlock.manage.DistrbutedLockerManager;
import com.peach.redission.distrbutedlock.support.DistributedLockTemplate;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.validation.beanvalidation.MethodValidationPostProcessor;

/**
 * 分布式锁的自动装配，注册 {@link LockInfoHandle} Bean 名 {@value LockInfoType#DISTRIBUTE}，
 * 供 {@link LockInfoHandleFactory#getLockHandle(String)} 按类型字符串解析。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/26 00:00
 */
@Slf4j
@AutoConfiguration
@AutoConfigureAfter(name = {
        "com.peach.redisson.autoconfigure.PeachRedissonAutoConfiguration",
        "com.peach.redission.common.RedissionCommonAutoconfiguration"
})
public class DistributedLockAutoConfiguration {


    @Bean(LockInfoType.DISTRIBUTE)
    public LockInfoHandle distributedLockInfoHandle() {
        return new DistributedLockInfoHandle();
    }

    @Bean
    @ConditionalOnBean(RedissonClient.class)
    @ConditionalOnMissingBean(DistrbutedLockerManager.class)
    public DistrbutedLockerManager distrbutedLockerManager(RedissonClient redissonClient) {
        return new DistrbutedLockerManager(redissonClient);
    }

    @Bean
    @ConditionalOnBean(DistrbutedLockerManager.class)
    @ConditionalOnMissingBean(DistrbutedLockerFactory.class)
    public DistrbutedLockerFactory distrbutedLockFactory(DistrbutedLockerManager distrbutedLockerManager) {
        return new DistrbutedLockerFactory(distrbutedLockerManager);
    }

    @Bean
    @ConditionalOnBean(DistrbutedLockerManager.class)
    @ConditionalOnMissingBean(DistrbutedLockAspect.class)
    public DistrbutedLockAspect distrbutedLockAspect(LockInfoHandleFactory lockInfoHandleFactory,
                                                     DistrbutedLockerFactory distrbutedLockFactory) {
        return new DistrbutedLockAspect(lockInfoHandleFactory, distrbutedLockFactory);
    }

    @Bean
    @ConditionalOnBean(DistrbutedLockerFactory.class)
    @ConditionalOnMissingBean(DistributedLockTemplate.class)
    public DistributedLockTemplate distributedLockTemplate(DistrbutedLockerFactory distrbutedLockerFactory) {
        return new DistributedLockTemplate(distrbutedLockerFactory);
    }


    /**
     * 将已启用的方法校验放在锁和防重切面之前，避免非法参数触发远端访问。
     *
     * @return 仅调整方法校验处理器的初始化顺序配置
     */
    @Bean
    @ConditionalOnClass(name = "jakarta.validation.Validator")
    public static BeanFactoryPostProcessor validationBeforeLocks() {
        return factory -> {
            for (String name : factory.getBeanNamesForType(MethodValidationPostProcessor.class, false, false)) {
                if (factory.containsBeanDefinition(name)) {
                    factory.getBeanDefinition(name).getPropertyValues().add("beforeExistingAdvisors", true);
                }
            }
        };
    }
}
