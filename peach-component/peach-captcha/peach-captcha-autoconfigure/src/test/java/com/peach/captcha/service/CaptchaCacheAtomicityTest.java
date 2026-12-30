package com.peach.captcha.service;

import com.peach.captcha.CaptchaProperties;
import com.peach.captcha.limit.DefaultFrequencyLimitHandler;
import com.peach.captcha.model.CaptchaVO;
import com.peach.captcha.service.impl.cache.MemoryCaptchaCacheService;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 验证码缓存原子消费与频率计数测试。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/11 00:00
 */
class CaptchaCacheAtomicityTest {

    /**
     * 验证并发请求只能消费同一凭证一次。
     */
    @Test
    void shouldConsumeCredentialOnlyOnceAcrossConcurrentRequests() throws Exception {
        CaptchaCacheService cache = new MemoryCaptchaCacheService();
        cache.set("captcha-test-once", "payload", 60);

        List<Future<String>> tasks = new ArrayList<>();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 64; i++) {
                tasks.add(executor.submit(() -> cache.getAndDelete("captcha-test-once")));
            }
            int consumed = 0;
            for (Future<String> task : tasks) {
                if ("payload".equals(task.get())) {
                    consumed++;
                }
            }
            assertEquals(1, consumed);
        }
        assertNull(cache.get("captcha-test-once"));
    }

    /**
     * 验证获取验证码时使用原子计数限流。
     */
    @Test
    void shouldApplyGetLimitUsingAtomicCounter() {
        CaptchaCacheService cache = new MemoryCaptchaCacheService();
        CaptchaProperties.RateLimit limit = new CaptchaProperties.RateLimit();
        limit.setGetPerMinute(2);
        DefaultFrequencyLimitHandler handler = new DefaultFrequencyLimitHandler(limit, cache);

        CaptchaVO request = new CaptchaVO();
        request.setClientUid("captcha-limit-test");

        assertNull(handler.validateGet(request));
        assertNull(handler.validateGet(request));
        assertNotNull(handler.validateGet(request));
    }

    /**
     * 验证校验失败次数达到阈值后锁定获取接口。
     */
    @Test
    void shouldLockGetAfterFailureThresholdReached() {
        CaptchaCacheService cache = new MemoryCaptchaCacheService();
        CaptchaProperties.RateLimit limit = new CaptchaProperties.RateLimit();
        limit.setFailureThreshold(1);
        DefaultFrequencyLimitHandler handler = new DefaultFrequencyLimitHandler(limit, cache);

        CaptchaVO request = new CaptchaVO();
        request.setClientUid("captcha-lock-test");

        handler.recordFailure(request.getClientUid());
        handler.recordFailure(request.getClientUid());
        assertNotNull(handler.validateGet(request));
    }
}
