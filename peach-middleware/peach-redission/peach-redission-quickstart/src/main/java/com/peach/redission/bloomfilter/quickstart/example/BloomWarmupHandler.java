package com.peach.redission.bloomfilter.quickstart.example;

import com.peach.initialize.base.AbstractAppStartedEventHandler;
import com.peach.redis.bloom.core.BloomFilterManager;
import com.peach.redis.bloom.core.BloomFilterOptions;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 启动期按命名空间预热；固定小数据集用于演示，生产应分页读取权威数据源。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "quickstart.bloomfilter.warmup.enabled", havingValue = "true")
public class BloomWarmupHandler extends AbstractAppStartedEventHandler {

    private final BloomFilterManager manager;

    @Override
    public Integer executeOrder() {
        return 30;
    }

    @Override
    public void executeInitialize(ConfigurableApplicationContext context) {
        for (String namespace : List.of("quickstart-user", "quickstart-order")) {
            manager.<String>getFilter(namespace).rebuild(new BloomFilterOptions(1000, 0.01),
                    sink -> List.of("1", "2", "3").forEach(sink));
            log.info("Bloom warmup completed, namespace={}", namespace);
        }
    }
}
