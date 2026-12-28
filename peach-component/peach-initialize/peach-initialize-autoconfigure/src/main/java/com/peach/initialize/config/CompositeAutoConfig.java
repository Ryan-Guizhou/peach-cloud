package com.peach.initialize.config;

import com.peach.initialize.impl.composite.CompositeContainer;
import com.peach.initialize.impl.composite.init.CompositeInit;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;

/**
 * 在应用启动事件阶段组装已注册的组合处理器。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/16 16:28
 */
@AutoConfiguration
@ConditionalOnProperty(prefix = "peach.initialize", name = "enabled", havingValue = "true", matchIfMissing = true)
public class CompositeAutoConfig {

    @Bean
    @ConditionalOnMissingBean
    public CompositeContainer compositeContainer() {
        return new CompositeContainer();
    }

    @Bean
    @ConditionalOnMissingBean
    public CompositeInit compositeInit(CompositeContainer compositeContainer) {
        return new CompositeInit(compositeContainer);
    }
}
