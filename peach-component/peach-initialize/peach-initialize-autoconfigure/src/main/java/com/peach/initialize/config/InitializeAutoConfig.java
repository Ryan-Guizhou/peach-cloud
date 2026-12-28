package com.peach.initialize.config;

import com.peach.initialize.execute.AppCommandLineExecute;
import com.peach.initialize.execute.AppInitializingBeanExecute;
import com.peach.initialize.execute.AppPostConstructExecute;
import com.peach.initialize.execute.AppStartEventExecute;
import com.peach.initialize.execute.InitializeTaskExecutor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;

/**
 * 为四个生命周期回调装配共享的任务执行器，允许应用按类型覆盖。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/16 15:00
 */
@AutoConfiguration
@ConditionalOnClass(ConfigurableApplicationContext.class)
@ConditionalOnProperty(prefix = "peach.initialize", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(InitializeProperties.class)
public class InitializeAutoConfig {

    @Bean
    @ConditionalOnMissingBean
    public InitializeTaskExecutor initializeTaskExecutor(InitializeProperties properties) {
        return new InitializeTaskExecutor(properties);
    }

    @Bean
    @ConditionalOnMissingBean
    public AppInitializingBeanExecute appInitializingBeanExecute(
            ConfigurableApplicationContext context, InitializeTaskExecutor executor) {
        return new AppInitializingBeanExecute(context, executor);
    }

    @Bean
    @ConditionalOnMissingBean
    public AppPostConstructExecute appPostConstructExecute(
            ConfigurableApplicationContext context, InitializeTaskExecutor executor) {
        return new AppPostConstructExecute(context, executor);
    }

    @Bean
    @ConditionalOnMissingBean
    public AppCommandLineExecute appCommandLineExecute(
            ConfigurableApplicationContext context, InitializeTaskExecutor executor) {
        return new AppCommandLineExecute(context, executor);
    }

    @Bean
    @ConditionalOnMissingBean
    public AppStartEventExecute appStartEventExecute(
            ConfigurableApplicationContext context, InitializeTaskExecutor executor) {
        return new AppStartEventExecute(context, executor);
    }
}
