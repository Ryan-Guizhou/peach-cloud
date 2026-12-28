package com.peach.setting.launch.initialize;

import com.peach.initialize.base.AbstractCacheWarmupHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * 限制每类预热的编码数量与调度时间，单个编码异常不影响其余编码。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/28 11:00
 */
@Slf4j
abstract class AbstractCatalogWarmupHandler extends AbstractCacheWarmupHandler {

    /**
     * 每类目录一次启动最多处理的去重编码数。
     */
    private static final int MAX_CODES = 32;

    /**
     * 仅限制发起新查询的时间窗口，已发出的查询由客户端超时控制。
     */
    private static final long BUDGET_NANOS = Duration.ofSeconds(5).toNanos();

    private final List<String> codes;

    private final Consumer<String> loader;

    /**
     * 固定本次启动的预热清单，只保留一条超限记录用于判断是否拒绝该批任务。
     *
     * @param configuredCodes 配置中的原始编码
     * @param loader 业务缓存加载入口
     */
    protected AbstractCatalogWarmupHandler(Stream<String> configuredCodes, Consumer<String> loader) {
        this.codes = configuredCodes.filter(StringUtils::hasText).map(String::trim)
                .distinct().limit(MAX_CODES + 1L).toList();
        this.loader = loader;
    }

    @Override
    public boolean applicable() {
        return !codes.isEmpty();
    }

    @Override
    protected void warmUp() {
        if (codes.size() > MAX_CODES) {
            throw new IllegalArgumentException("Catalog warmup code limit exceeded");
        }
        long start = System.nanoTime();
        RuntimeException firstFailure = null;
        for (int index = 0; index < codes.size(); index++) {
            if (System.nanoTime() - start >= BUDGET_NANOS) {
                throw new IllegalStateException("Catalog warmup time budget exhausted");
            }
            try {
                loader.accept(codes.get(index));
            } catch (RuntimeException exception) {
                if (firstFailure == null) {
                    firstFailure = exception;
                }
                log.warn("Catalog warmup item failed, task={}, itemIndex={}, errorType={}",
                        taskName(), index, exception.getClass().getName());
            }
        }
        if (firstFailure != null) {
            throw firstFailure;
        }
    }
}
