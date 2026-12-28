package com.peach.code.quickstart.runner;

import com.peach.code.quickstart.example.IsolatedCodeExample;
import com.peach.code.quickstart.example.SequentialCodeExample;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 启动后演示 {@code CodeGenerator} 的顺序发号与按类型隔离。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 17:55
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "quickstart.code.demo", name = "enabled", havingValue = "true", matchIfMissing = false)
public class CodeDemoRunner implements ApplicationRunner {

    private final SequentialCodeExample sequentialCodeExample;
    private final IsolatedCodeExample isolatedCodeExample;

    @Override
    public void run(ApplicationArguments args) {
        runSequentialDemo();
        runIsolationDemo();
        log.info("code demo finished");
    }

    /**
     * 演示相同业务连续取号。
     */
    private void runSequentialDemo() {
        log.info("=== sequential CodeGenerator.next demo ===");
        String first = sequentialCodeExample.nextMenu();
        String second = sequentialCodeExample.nextMenu();
        log.info("sequential first={}, second={}", first, second);
    }

    /**
     * 演示不同业务序列相互隔离。
     */
    private void runIsolationDemo() {
        log.info("=== type isolation demo ===");
        String menu = isolatedCodeExample.next("MENU");
        String role = isolatedCodeExample.next("ROLE");
        log.info("isolation menu={}, role={}", menu, role);
    }
}
