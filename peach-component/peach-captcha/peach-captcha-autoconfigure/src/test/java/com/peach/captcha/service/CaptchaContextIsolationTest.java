package com.peach.captcha.service;

import com.peach.captcha.CaptchaProperties;
import com.peach.captcha.key.CaptchaRedisKey;
import com.peach.captcha.model.PointVO;
import com.peach.captcha.util.AesUtil;
import com.peach.common.key.KeyBuilder;
import com.peach.captcha.CaptchaServiceAutoconfigure;
import com.peach.captcha.model.CaptchaVO;
import com.peach.captcha.constant.CaptchaEnum;
import com.peach.captcha.constant.CaptchaPropertiesConst;
import com.peach.captcha.factory.CaptchaServiceFactory;
import com.peach.captcha.service.impl.cache.MemoryCaptchaCacheService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 验证每个 CaptchaService 配置与内存缓存相互隔离，且容量耗尽不清空已有凭证。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/11 00:00
 */
class CaptchaContextIsolationTest {

    /**
     * 验证不同应用上下文的验证码配置相互隔离。
     */
    @Test
    void shouldCreateIndependentServicesPerContextWithoutSharingSettings() {
        Properties firstConfig = config("first-watermark");
        Properties secondConfig = config("second-watermark");
        MemoryCaptchaCacheService firstCache = new MemoryCaptchaCacheService(2);
        MemoryCaptchaCacheService secondCache = new MemoryCaptchaCacheService(2);

        CaptchaService first = CaptchaServiceFactory.getCaptchaService(firstConfig, firstCache);
        CaptchaService second = CaptchaServiceFactory.getCaptchaService(secondConfig, secondCache);

        assertThat(first).isNotSameAs(second);
        firstCache.set("shared-key", "first", 60);
        secondCache.set("shared-key", "second", 60);
        assertThat(firstCache.getAndDelete("shared-key")).isEqualTo("first");
        assertThat(secondCache.get("shared-key")).isEqualTo("second");
        assertThat(ReflectionTestUtils.getField(first, "WATER_MARK")).isEqualTo("first-watermark");
        assertThat(ReflectionTestUtils.getField(second, "WATER_MARK")).isEqualTo("second-watermark");
    }

    /**
     * 验证达到容量上限时保留仍有效的凭证。
     */
    @Test
    void capacityLimitMustRejectWithoutClearingActiveCredentials() {
        MemoryCaptchaCacheService cache = new MemoryCaptchaCacheService(1);
        cache.set("first", "code", 60);
        assertThatThrownBy(() -> cache.set("second", "other", 60))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("capacity");
        assertThat(cache.getAndDelete("first")).isEqualTo("code");
        assertThat(cache.getAndDelete("first")).isNull();
    }

    /**
     * 在同一缓存上下文中生成两类真实挑战，确认资源及响应字段均可用。
     */
    @Test
    void loginChallengesUseTheirOwnImages() {
        var cache = new MemoryCaptchaCacheService(20);
        var properties = new CaptchaProperties();
        for (String type : java.util.List.of("BLOCKPUZZLE", "CLICKWORD")) {
            var service = CaptchaServiceAutoconfigure.createService(properties, cache, type);
            var request = new CaptchaVO();
            request.setCaptchaType(type);
            request.setClientUid("component-test");
            var response = service.get(request);
            assertThat(response.isSuccess()).as(type).isTrue();
            var challenge = (CaptchaVO) response.getData();
            assertThat(challenge.getToken()).isNotBlank();
            assertThat(challenge.getSecretKey()).isNotBlank();
            if ("CLICKWORD".equals(type)) {
                assertThat(challenge.getPicClickBase64()).isNotBlank();
                assertThat(challenge.getPicClickpromptBase64()).isNotBlank();
            } else {
                assertThat(challenge.getSlidingOriginalImageBase64()).isNotBlank();
                assertThat(challenge.getNewSlidingBlockingImageBase64()).isNotBlank();
            }
        }
    }

    /**
     * 使用固定坐标的测试夹具验证点选回执仅可消费一次且不能混用滑块。
     */
    @Test
    void clickReceiptIsSingleUseAndTypeBound() throws Exception {
        var cache = new MemoryCaptchaCacheService(20);
        var properties = new CaptchaProperties();
        var click = CaptchaServiceAutoconfigure.createService(properties, cache, "CLICKWORD");
        var slider = CaptchaServiceAutoconfigure.createService(properties, cache, "BLOCKPUZZLE");
        var request = new CaptchaVO();
        request.setToken("click-fixture");
        request.setClientUid("test-browser");
        request.setCaptchaType("CLICKWORD");
        String key = AesUtil.getKey();
        String point = new PointVO(key, 70, 85).toJsonString();
        String answer = AesUtil.aesEncrypt(point, key);
        request.setAnswer("[\"" + answer + "\"]");
        cache.set(KeyBuilder.from(CaptchaRedisKey.CLICK_CHALLENGE, request.getToken()).getRealKey(),
                "[" + point + "]", 60);
        var checked = click.check(request);
        assertThat(checked.isSuccess()).isTrue();
        var receipt = (CaptchaVO) checked.getData();
        assertThat(receipt.getCaptchaVerification()).isNotBlank();
        receipt.setClientUid("test-browser");
        assertThat(slider.verification(receipt).isSuccess()).isFalse();
        assertThat(click.verification(receipt).isSuccess()).isTrue();
        assertThat(click.verification(receipt).isSuccess()).isFalse();
    }

    /**
     * 创建隔离测试使用的验证码配置。
     *
     * @param watermark 水印内容
     * @return 测试属性
     */
    private static Properties config(String watermark) {
        Properties properties = new Properties();
        properties.setProperty(CaptchaPropertiesConst.CAPTCHA_TYPE,
                CaptchaEnum.CaptchaServiceType.TEXT.getCode());
        properties.setProperty(CaptchaPropertiesConst.CAPTCHA_CACHETYPE,
                CaptchaEnum.CaptchaCacheType.MEMORY.getCode());
        properties.setProperty(CaptchaPropertiesConst.CAPTCHA_WATER_MARK, watermark);
        properties.setProperty(CaptchaPropertiesConst.REQ_FREQUENCY_LIMIT_ENABLE, "0");
        return properties;
    }
}
