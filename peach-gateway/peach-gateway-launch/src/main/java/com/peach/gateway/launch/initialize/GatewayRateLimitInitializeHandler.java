package com.peach.gateway.launch.initialize;

import com.peach.gateway.core.ratelimit.service.RateLimitScriptLoader;
import com.peach.initialize.base.AbstractAppCommandLineHandler;
import com.peach.initialize.base.InitializeFailurePolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

/**
 * 在运行器阶段加载限流脚本，保留网关请求级失败策略。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/28 10:58
 */
@Component
@RequiredArgsConstructor
public class GatewayRateLimitInitializeHandler extends AbstractAppCommandLineHandler {

    private final RateLimitScriptLoader loader;

    @Override
    public String taskName() {
        return "gateway.rate-limit.script-load";
    }

    @Override
    public Integer executeOrder() {
        return 100;
    }

    @Override
    public InitializeFailurePolicy failurePolicy() {
        return InitializeFailurePolicy.CONTINUE;
    }

    @Override
    public boolean applicable() {
        return loader.shouldLoadOnStartup();
    }

    @Override
    public void executeInitialize(ConfigurableApplicationContext context) {
        loader.loadOnStartup();
    }
}
