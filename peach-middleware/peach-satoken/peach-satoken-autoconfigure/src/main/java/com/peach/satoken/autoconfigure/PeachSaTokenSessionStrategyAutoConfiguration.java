package com.peach.satoken.autoconfigure;

import cn.dev33.satoken.strategy.SaStrategy;
import com.peach.satoken.session.PeachSaSessionForJacksonCustomized;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import jakarta.annotation.PostConstruct;

/**
 * 会话策略的自动装配，用项目定制的会话实现替换 Sa-Token 默认创建策略。
 *
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/10/10 15:30
 */
@AutoConfiguration
@ConditionalOnClass(SaStrategy.class)
@ConditionalOnProperty(prefix = "peach.satoken.session-strategy", name = "enabled", havingValue = "true", matchIfMissing = true)
public class PeachSaTokenSessionStrategyAutoConfiguration {

    /**
     * 覆盖 Sa-Token 的会话创建策略。
     */
    @PostConstruct
    public void rewriteSaSessionStrategy() {
        SaStrategy.instance.createSession = PeachSaSessionForJacksonCustomized::new;
    }
}
