package com.peach.satoken.autoconfigure;

import cn.dev33.satoken.strategy.SaStrategy;
import com.peach.common.util.PeachSecureRandom;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import jakarta.annotation.PostConstruct;
import java.util.HexFormat;

/**
 * Sa-Token 策略组件的自动装配，按条件注册可替换的会话与权限策略实现。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/13 16:30
 */
@AutoConfiguration
@ConditionalOnClass(SaStrategy.class)
@ConditionalOnProperty(prefix = "peach.satoken.token-strategy", name = "enabled",
        havingValue = "true", matchIfMissing = true)
public class PeachSaTokenStrategyAutoConfiguration {

    /**
     * Override Sa-Token token creation strategy and keep it consistent with gateway.
     */
    @PostConstruct
    public void rewriteSaTokenStrategy() {
        SaStrategy.instance.createToken = (loginId, loginType) -> {
            byte[] tokenBytes = new byte[32];
            PeachSecureRandom.get().nextBytes(tokenBytes);
            return HexFormat.of().formatHex(tokenBytes);
        };
    }
}
