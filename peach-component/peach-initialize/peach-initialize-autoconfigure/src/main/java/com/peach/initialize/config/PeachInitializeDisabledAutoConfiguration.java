package com.peach.initialize.config;

import com.peach.initialize.base.InitializeHandler;
import com.peach.initialize.impl.composite.AbstractComposite;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;

/**
 * 禁用执行器时检查仍然依赖启动回调的组件，防止消费者静默停用。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/28 10:55
 */
@AutoConfiguration(after = InitializeAutoConfig.class)
@ConditionalOnMissingBean(InitializeAutoConfig.class)
@EnableConfigurationProperties(InitializeProperties.class)
public class PeachInitializeDisabledAutoConfiguration {

    /**
     * 等 Bean 定义就绪后拒绝与必要任务冲突的关闭配置。
     *
     * @param context 当前上下文
     * @param properties 初始化开关
     * @return 容器启动期检查
     */
    @Bean
    public SmartInitializingSingleton initializeDependencyGuard(
            ConfigurableApplicationContext context, InitializeProperties properties) {
        return () -> {
            if (properties.isEnabled()) {
                throw new IllegalStateException("Initialization is enabled but the execution configuration is missing");
            }
            if (context.getBeanNamesForType(AbstractComposite.class).length > 0
                    || context.getBeansOfType(InitializeHandler.class).values().stream().anyMatch(handler -> !handler.optional())) {
                throw new IllegalStateException("Required initialization tasks depend on peach.initialize.enabled");
            }
        };
    }
}
