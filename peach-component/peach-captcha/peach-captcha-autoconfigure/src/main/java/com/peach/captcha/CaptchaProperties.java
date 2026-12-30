package com.peach.captcha;

import com.peach.captcha.constant.CaptchaConst;
import com.peach.captcha.constant.CaptchaEnum;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * 验证码配置属性。
 *
 * 这是验证码组件唯一的配置入口：所有开关、阈值和资源路径都在这里按用途分组声明为强类型字段，
 * 服务实现直接读取本对象，不再经过 {@code Properties} 字符串中转，也不再维护第二套配置键常量。
 *
 * 根下只保留每次部署都必须表态的两项选择（{@code cache-type}、{@code service-type}），
 * 其余按「资源 / 水印 / 各验证方式 / 限流 / 缓存」分组，避免扁平键名继续膨胀。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/30 17:06
 */
@ConfigurationProperties(prefix = CaptchaConst.CAPTCHA_PREFIX)
public class CaptchaProperties {

    /**
     * 是否装配验证码能力；关闭后不注册任何验证码 Bean，业务方需自行处理登录校验。
     */
    private boolean enabled = true;

    /**
     * 挑战与回执的存储位置。单实例可用 MEMORY，多实例必须用 REDIS。
     */
    private CaptchaEnum.CaptchaCacheType cacheType = CaptchaEnum.CaptchaCacheType.MEMORY;

    /**
     * 默认验证方式；业务显式指定类型时以业务请求为准。
     */
    private CaptchaEnum.CaptchaServiceType serviceType = CaptchaEnum.CaptchaServiceType.BLOCKPUZZLE;

    /**
     * 挑战与二次校验回执的有效期；挑战和回执都是一次性消费，过期后必须重新获取。
     */
    private Duration challengeTtl = Duration.ofMinutes(3);

    /**
     * 前端坐标/答案是否使用 AES-GCM 加密传输。关闭后加解密退化为明文直传，仅用于调试。
     */
    private boolean encryptCoordinates = true;

    /**
     * 底图资源目录；留空使用内置图片。
     */
    private Image image = new Image();

    /**
     * 右下角水印。
     */
    private Watermark watermark = new Watermark();

    /**
     * 文字点选验证。
     */
    private ClickWord clickWord = new ClickWord();

    /**
     * 滑块拼图验证。
     */
    private BlockPuzzle blockPuzzle = new BlockPuzzle();

    /**
     * 按客户端维度的访问频率限制。
     */
    private RateLimit rateLimit = new RateLimit();

    /**
     * 进程内缓存的容量约束，仅 MEMORY 模式生效。
     */
    private MemoryCache memoryCache = new MemoryCache();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public CaptchaEnum.CaptchaCacheType getCacheType() {
        return cacheType;
    }

    public void setCacheType(CaptchaEnum.CaptchaCacheType cacheType) {
        this.cacheType = cacheType;
    }

    public CaptchaEnum.CaptchaServiceType getServiceType() {
        return serviceType;
    }

    public void setServiceType(CaptchaEnum.CaptchaServiceType serviceType) {
        this.serviceType = serviceType;
    }

    public Duration getChallengeTtl() {
        return challengeTtl;
    }

    public void setChallengeTtl(Duration challengeTtl) {
        this.challengeTtl = challengeTtl;
    }

    public boolean isEncryptCoordinates() {
        return encryptCoordinates;
    }

    public void setEncryptCoordinates(boolean encryptCoordinates) {
        this.encryptCoordinates = encryptCoordinates;
    }

    public Image getImage() {
        return image;
    }

    public void setImage(Image image) {
        this.image = image;
    }

    public Watermark getWatermark() {
        return watermark;
    }

    public void setWatermark(Watermark watermark) {
        this.watermark = watermark;
    }

    public ClickWord getClickWord() {
        return clickWord;
    }

    public void setClickWord(ClickWord clickWord) {
        this.clickWord = clickWord;
    }

    public BlockPuzzle getBlockPuzzle() {
        return blockPuzzle;
    }

    public void setBlockPuzzle(BlockPuzzle blockPuzzle) {
        this.blockPuzzle = blockPuzzle;
    }

    public RateLimit getRateLimit() {
        return rateLimit;
    }

    public void setRateLimit(RateLimit rateLimit) {
        this.rateLimit = rateLimit;
    }

    public MemoryCache getMemoryCache() {
        return memoryCache;
    }

    public void setMemoryCache(MemoryCache memoryCache) {
        this.memoryCache = memoryCache;
    }

    /**
     * 底图资源目录，留空表示使用组件内置图片。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/30 17:20
     */
    public static class Image {

        /**
         * 滑块底图与滑块目录，需包含 original 和 slidingBlock 两个子目录。
         */
        private String jigsaw = "";

        /**
         * 文字点选底图目录。
         */
        private String picClick = "";

        /**
         * 旋转底图目录，需包含 original 子目录。
         */
        private String rotate = "";

        public String getJigsaw() {
            return jigsaw;
        }

        public void setJigsaw(String jigsaw) {
            this.jigsaw = jigsaw;
        }

        public String getPicClick() {
            return picClick;
        }

        public void setPicClick(String picClick) {
            this.picClick = picClick;
        }

        public String getRotate() {
            return rotate;
        }

        public void setRotate(String rotate) {
            this.rotate = rotate;
        }
    }

    /**
     * 水印文字与字体。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/30 17:20
     */
    public static class Watermark {

        /**
         * 水印文字。
         */
        private String text = "PEACHSOFT";

        /**
         * 字体名，或 /fonts 下的字体文件名；带 .ttf/.ttc/.otf 后缀时按类路径资源加载。
         */
        private String font = "WenQuanZhengHei.ttf";

        /**
         * 水印字号。
         */
        private int size = 25;

        public String getText() {
            return text;
        }

        public void setText(String text) {
            this.text = text;
        }

        public String getFont() {
            return font;
        }

        public void setFont(String font) {
            this.font = font;
        }

        public int getSize() {
            return size;
        }

        public void setSize(int size) {
            this.size = size;
        }
    }

    /**
     * 文字点选验证的字体与题量。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/30 17:20
     */
    public static class ClickWord {

        /**
         * 字体名，或 /fonts 下的字体文件名。
         */
        private String font = "WenQuanZhengHei.ttf";

        /**
         * 字体样式，取值同 java.awt.Font（1 粗体、2 斜体）。
         */
        private int style = java.awt.Font.BOLD;

        /**
         * 字号。
         */
        private int size = 25;

        /**
         * 需要依次点击的汉字个数。
         */
        private int count = 4;

        public String getFont() {
            return font;
        }

        public void setFont(String font) {
            this.font = font;
        }

        public int getStyle() {
            return style;
        }

        public void setStyle(int style) {
            this.style = style;
        }

        public int getSize() {
            return size;
        }

        public void setSize(int size) {
            this.size = size;
        }

        public int getCount() {
            return count;
        }

        public void setCount(int count) {
            this.count = count;
        }
    }

    /**
     * 滑块拼图的容差与干扰强度。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/30 17:20
     */
    public static class BlockPuzzle {

        /**
         * 横坐标允许的误差像素，纵坐标必须完全一致。
         */
        private int slipOffset = 5;

        /**
         * 干扰项强度：0 不加干扰，1 在滑块旁增加一处干扰抠图，2 再增加一处。
         */
        private int interference = 0;

        public int getSlipOffset() {
            return slipOffset;
        }

        public void setSlipOffset(int slipOffset) {
            this.slipOffset = slipOffset;
        }

        public int getInterference() {
            return interference;
        }

        public void setInterference(int interference) {
            this.interference = interference;
        }
    }

    /**
     * 按客户端维度的访问频率限制。
     *
     * 获取接口同时受每分钟请求数和每分钟校验失败次数约束；失败次数达到阈值后，
     * 该客户端在 lock-duration 内无法再次获取验证码。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/30 17:20
     */
    public static class RateLimit {

        /**
         * 是否启用频率限制。
         */
        private boolean enabled = true;

        /**
         * 获取接口每客户端每分钟最大请求数。
         */
        private int getPerMinute = 100;

        /**
         * 校验接口每客户端每分钟最大请求数。
         */
        private int checkPerMinute = 100;

        /**
         * 二次校验接口每客户端每分钟最大请求数。
         */
        private int verifyPerMinute = 100;

        /**
         * 每分钟校验失败次数阈值，达到该值后锁定获取接口。
         */
        private int failureThreshold = 5;

        /**
         * 触发阈值后的锁定时间。
         */
        private Duration lockDuration = Duration.ofMinutes(5);

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public int getGetPerMinute() {
            return getPerMinute;
        }

        public void setGetPerMinute(int getPerMinute) {
            this.getPerMinute = getPerMinute;
        }

        public int getCheckPerMinute() {
            return checkPerMinute;
        }

        public void setCheckPerMinute(int checkPerMinute) {
            this.checkPerMinute = checkPerMinute;
        }

        public int getVerifyPerMinute() {
            return verifyPerMinute;
        }

        public void setVerifyPerMinute(int verifyPerMinute) {
            this.verifyPerMinute = verifyPerMinute;
        }

        public int getFailureThreshold() {
            return failureThreshold;
        }

        public void setFailureThreshold(int failureThreshold) {
            this.failureThreshold = failureThreshold;
        }

        public Duration getLockDuration() {
            return lockDuration;
        }

        public void setLockDuration(Duration lockDuration) {
            this.lockDuration = lockDuration;
        }
    }

    /**
     * 进程内验证码缓存的容量约束。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/30 17:20
     */
    public static class MemoryCache {

        /**
         * 允许驻留的最大条目数；达到上限时拒绝写入新挑战，不清空已有凭证。
         */
        private int maxEntries = 1000;

        public int getMaxEntries() {
            return maxEntries;
        }

        public void setMaxEntries(int maxEntries) {
            this.maxEntries = maxEntries;
        }
    }
}
