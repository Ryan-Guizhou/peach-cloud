package com.peach.satoken.starter;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.context.annotation.Import;
import com.peach.satoken.starter.fixture.example.LoginExample;
import com.peach.satoken.starter.fixture.web.AuthDemoController;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;

/**
 * Sa-Token Starter 真实 Redis 集成测试的最小装配入口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
@SpringBootConfiguration
@EnableAutoConfiguration
@Import({LoginExample.class, AuthDemoController.class})
class SaTokenStarterTestApplication {
}
