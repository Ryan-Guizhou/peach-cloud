package com.peach.captcha.service.impl;

import com.peach.captcha.CaptchaProperties;
import com.peach.captcha.constant.CaptchaConst;
import com.peach.captcha.constant.CaptchaEnum;
import com.peach.captcha.key.CaptchaRedisKey;
import com.peach.captcha.limit.DefaultFrequencyLimitHandler;
import com.peach.captcha.limit.FrequencyLimitHandler;
import com.peach.captcha.model.CaptchaVO;
import com.peach.captcha.service.CaptchaCacheService;
import com.peach.captcha.service.CaptchaService;
import com.peach.captcha.util.AesUtil;
import com.peach.captcha.util.CaptchaImageUtil;
import com.peach.common.key.KeyBuilder;
import com.peach.common.response.Response;
import com.peach.common.util.Md5Util;
import com.peach.common.util.StringUtil;
import lombok.extern.slf4j.Slf4j;

import java.awt.Font;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * 验证码服务的公共骨架：配置装载、字体与图片资源、缓存访问、限流与失败计数。
 *
 * 所有可配置项都由 {@link CaptchaProperties} 直接提供，子类通过 {@code properties} 字段读取，
 * 不再出现字符串键到值的往返解析。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/30 15:00
 */
@Slf4j
public abstract class AbstractCacheService implements CaptchaService {

    /**
     * 未指定字体时加载的字体资源。
     */
    private static final String DEFAULT_FONT_FILE = "WenQuanZhengHei.ttf";

    /**
     * 可识别的字体资源后缀；命中时从 classpath 的 {@code /fonts} 目录加载。
     */
    private static final String[] FONT_SUFFIXES = {".ttf", ".ttc", ".otf"};

    /**
     * 汉字默认字号。
     */
    protected static final int HAN_ZI_SIZE = 25;

    /**
     * 当前实例绑定的配置；由 {@link #init(CaptchaProperties)} 赋值。
     */
    protected CaptchaProperties properties;

    /**
     * 当前上下文绑定的缓存实现，由自动配置注入，避免静态工厂重复建实例。
     */
    private CaptchaCacheService cacheService;

    /**
     * 频率限制处理器；关闭限流时为 {@code null}。
     */
    private FrequencyLimitHandler frequencyLimitHandler;

    /**
     * 图片资源属于当前实例，不跨应用上下文共享。
     */
    protected CaptchaImageUtil.ImageSet images;

    /**
     * 水印字体。
     */
    protected Font waterMarkFont;

    /**
     * 绑定当前上下文使用的缓存实现，必须在 {@link #init(CaptchaProperties)} 之前调用。
     *
     * @param cacheService 缓存实现，为空时立即抛出异常
     */
    public void bindCacheService(CaptchaCacheService cacheService) {
        this.cacheService = Objects.requireNonNull(cacheService, "cacheService");
    }

    @Override
    public synchronized void init(CaptchaProperties config) {
        this.properties = Objects.requireNonNull(config, "config");
        if (cacheService == null) {
            throw new IllegalStateException("Captcha cache service must be bound before init");
        }
        this.images = CaptchaImageUtil.loadImages(
                config.getImage().getJigsaw(),
                config.getImage().getPicClick(),
                config.getImage().getRotate());
        this.waterMarkFont = loadFont(config.getWatermark().getFont(), config.getWatermark().getSize() / 2f);
        this.frequencyLimitHandler = config.getRateLimit().isEnabled()
                ? new DefaultFrequencyLimitHandler(config.getRateLimit(), cacheService)
                : null;
    }

    @Override
    public Response check(CaptchaVO captchaVO) {
        return invokeFrequencyLimit(captchaVO, true);
    }

    @Override
    public Response get(CaptchaVO captchaVO) {
        return invokeFrequencyLimit(captchaVO, false);
    }

    @Override
    public Response verification(CaptchaVO captchaVO) {
        if (captchaVO == null || StringUtil.isEmpty(captchaVO.getCaptchaVerification())) {
            log.warn("Captcha verification rejected, reason=empty receipt");
            return Response.paramError();
        }
        if (frequencyLimitHandler == null) {
            return null;
        }
        captchaVO.setClientUid(getValidateClientId(captchaVO));
        return frequencyLimitHandler.validateVerify(captchaVO);
    }

    /**
     * 按客户端维度执行验证码频率限制。
     *
     * @param captchaVO 验证码请求
     * @param check 是否校验场景
     * @return 命中限流时返回失败响应，放行时返回 {@code null}
     */
    private Response invokeFrequencyLimit(CaptchaVO captchaVO, boolean check) {
        if (frequencyLimitHandler == null) {
            return null;
        }
        captchaVO.setClientUid(getValidateClientId(captchaVO));
        return check ? frequencyLimitHandler.validateCheck(captchaVO) : frequencyLimitHandler.validateGet(captchaVO);
    }

    /**
     * 获取缓存服务。
     *
     * @return 当前上下文绑定的缓存实现
     * @throws IllegalStateException 缓存尚未绑定
     */
    protected CaptchaCacheService getCacheService() {
        if (cacheService == null) {
            throw new IllegalStateException("Captcha cache was not initialized for selected type");
        }
        return cacheService;
    }

    /**
     * 提取验证请求的客户端标识，优先使用浏览器信息摘要。
     *
     * @param captchaVO 验证码请求
     * @return 验证客户端标识，无法确定时为 {@code null}
     */
    protected String getValidateClientId(CaptchaVO captchaVO) {
        if (StringUtil.isBlank(captchaVO.getBrowserInfo())) {
            return StringUtil.isBlank(captchaVO.getClientUid()) ? null : captchaVO.getClientUid();
        }
        return Md5Util.sha256Hex(captchaVO.getBrowserInfo());
    }

    /**
     * 判断限流结果是否允许继续；限流未启用时响应为空，视为放行。
     *
     * @param resp 限流响应
     * @return 未命中限流时返回 {@code true}
     */
    protected boolean validatedReq(Response resp) {
        return resp == null || resp.isSuccess();
    }

    /**
     * 解密前端提交的加密内容。
     *
     * @param cipherText 密文
     * @param key 密钥
     * @return 明文
     * @throws IllegalStateException 解密失败
     */
    protected String decrypt(String cipherText, String key) {
        try {
            return AesUtil.aesDecrypt(cipherText, key);
        } catch (Exception ex) {
            throw new IllegalStateException("Captcha coordinate decryption failed", ex);
        }
    }

    /**
     * 统计一次校验失败，供后续锁定判定使用。
     *
     * @param data 校验失败的请求
     */
    protected void afterValidateFail(CaptchaVO data) {
        if (frequencyLimitHandler instanceof DefaultFrequencyLimitHandler handler) {
            handler.recordFailure(data.getClientUid());
        }
    }

    /**
     * 写入验证码缓存，有效期取自 challenge-ttl 配置。
     *
     * @param captchaKey 验证码缓存键
     * @param captchaValue 验证码缓存值
     */
    protected void setCaptchaCache(String captchaKey, String captchaValue) {
        getCacheService().set(captchaKey, captchaValue, challengeTtlSeconds());
    }

    /**
     * 原子消费验证码，保证凭证只被使用一次。
     *
     * @param captchaKey 验证码缓存键
     * @return 验证码内容，不存在或过期时为 {@code null}
     */
    protected String consumeCaptchaByKey(String captchaKey) {
        return getCacheService().getAndDelete(captchaKey);
    }

    protected String challengeKey(String token) {
        return KeyBuilder.from(CaptchaRedisKey.RUNNING_CAPTCHA, token).getRealKey();
    }

    protected String receiptKey(String receipt) {
        return KeyBuilder.from(CaptchaRedisKey.RUNNING_CAPTCHA_SECOND, receipt).getRealKey();
    }

    /**
     * 读取配置的挑战有效期。
     *
     * @return 有效期秒数
     */
    protected long challengeTtlSeconds() {
        return properties.getChallengeTtl() == null
                ? CaptchaConst.CHALLENGE_TTL_SECONDS
                : properties.getChallengeTtl().toSeconds();
    }

    /**
     * 计算中英文混排文本的绘制长度。
     *
     * @param s 输入文本
     * @return 文本绘制长度
     */
    protected int getEnOrChLength(String s) {
        int enCount = 0;
        int chCount = 0;
        for (int i = 0; i < s.length(); i++) {
            int length = String.valueOf(s.charAt(i)).getBytes(StandardCharsets.UTF_8).length;
            if (length > 1) {
                chCount++;
            } else {
                enCount++;
            }
        }
        int chOffset = (HAN_ZI_SIZE / 2) * chCount + 5;
        int enOffset = enCount * 8;
        return chOffset + enOffset;
    }

    /**
     * 加载字体：带字体后缀时从 classpath 的 {@code /fonts} 读取，否则按系统字体名创建。
     *
     * 部署在 Linux 时若未安装中文字体，水印和点选文字会显示为方框，
     * 因此默认走 classpath 字体资源，无需在宿主机安装字体。
     *
     * @param fontName 字体名或资源文件名
     * @param size 字号
     * @return 加载完成的字体，加载失败时为 {@code null}
     */
    protected Font loadFont(String fontName, float size) {
        String resolved = StringUtil.isBlank(fontName) ? DEFAULT_FONT_FILE : fontName;
        try {
            if (isFontResource(resolved)) {
                try (var stream = getClass().getResourceAsStream("/fonts/" + resolved)) {
                    if (stream == null) {
                        log.error("Captcha font resource not found, font={}", resolved);
                        return null;
                    }
                    return Font.createFont(Font.TRUETYPE_FONT, stream).deriveFont(Font.BOLD, size);
                }
            }
            return new Font(resolved, Font.BOLD, Math.round(size));
        } catch (Exception e) {
            log.error("Failed to load captcha font, font={}", resolved, e);
            return null;
        }
    }

    /**
     * 判断字体配置是否指向可加载的字体文件。
     *
     * @param fontName 字体配置值
     * @return 命中字体资源后缀时返回 {@code true}
     */
    private static boolean isFontResource(String fontName) {
        String lower = fontName.toLowerCase();
        for (String suffix : FONT_SUFFIXES) {
            if (lower.endsWith(suffix)) {
                return true;
            }
        }
        return false;
    }
}
