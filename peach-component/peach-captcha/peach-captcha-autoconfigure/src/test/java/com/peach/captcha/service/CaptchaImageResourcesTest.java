package com.peach.captcha.service;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.peach.captcha.util.CaptchaImageUtil;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证默认验证码资源齐备，旋转模式不加载其实现未使用的独立旋转块。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 19:35
 */
class CaptchaImageResourcesTest {

    /**
     * 验证默认图片加载成功且旋转验证资源可用。
     */
    @Test void defaultImagesLoadWithoutErrorsAndKeepRotationImageAvailable() {
        Logger logger = (Logger) LoggerFactory.getLogger(CaptchaImageUtil.class);
        var events = new ListAppender<ILoggingEvent>();
        events.start();
        logger.addAppender(events);
        try {
            var images = CaptchaImageUtil.loadImages("", "", "");
            assertThat(images.getSlidingImage()).isNotNull();
            assertThat(images.getSlidingBlockImage()).isNotNull();
            assertThat(images.getRotateImage()).isNotNull();
            assertThat(images.getPicClickImage()).isNotNull();
            assertThat(images.getRotateBlockImage()).isNull();
            assertThat(events.list).noneMatch(event -> event.getLevel().isGreaterOrEqual(Level.ERROR));
        } finally {
            logger.detachAppender(events);
            events.stop();
        }
    }
}
