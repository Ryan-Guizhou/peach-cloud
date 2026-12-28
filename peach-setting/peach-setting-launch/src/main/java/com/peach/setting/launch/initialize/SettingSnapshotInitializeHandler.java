package com.peach.setting.launch.initialize;

import com.peach.initialize.base.AbstractAppCommandLineHandler;
import com.peach.initialize.base.InitializeFailurePolicy;
import com.peach.setting.service.support.SettingRevisionPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

/**
 * 按当前版本补齐网关策略和翻译快照，失败由配置发布任务补偿。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/28 10:58
 */
@Component
@RequiredArgsConstructor
public class SettingSnapshotInitializeHandler extends AbstractAppCommandLineHandler {

    private final SettingRevisionPublisher publisher;

    @Override
    public String taskName() {
        return "setting.snapshot.publish";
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
    public void executeInitialize(ConfigurableApplicationContext context) {
        publisher.publish();
    }
}
