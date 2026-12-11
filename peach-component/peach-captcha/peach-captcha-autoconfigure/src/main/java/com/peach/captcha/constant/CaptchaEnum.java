package com.peach.captcha.constant;

import com.peach.common.util.StringUtil;
import com.peach.common.util.ThrowUtil;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 验证码枚举。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/30 15:46
 */
public interface CaptchaEnum {

    /**
     * 返回枚举编码。
     *
     * @return 枚举编码
     */
    String getCode();

    /**
     * 返回枚举中文描述。
     *
     * @return 中文描述
     */
    String getValue();

    /**
     * 按编码解析枚举。类型或编码为空，或编码不属于该枚举时抛出 IllegalArgumentException。
     *
     * @param type 枚举类型
     * @param code 枚举编码
     * @param <E>  同时实现本接口的枚举类型
     * @return 匹配的枚举常量
     * @throws IllegalArgumentException 类型或编码为空，或编码无法识别
     */
    @SuppressWarnings("unchecked")
    static <E extends Enum<E> & CaptchaEnum> E ofCode(Class<E> type, String code) {
        ThrowUtil.throwIfNull(type,
                () -> new IllegalArgumentException("Enum type must not be null"));
        ThrowUtil.throwIf(StringUtil.isBlank(code),
                () -> new IllegalArgumentException(
                        "Enum code must not be null or blank. Type: " + type.getSimpleName()));

        Map<String, E> map = (Map<String, E>) Cache.MAP.computeIfAbsent(type,
                t -> Arrays.stream(type.getEnumConstants())
                        .collect(Collectors.toUnmodifiableMap(CaptchaEnum::getCode, e -> e)));

        E resolved = map.get(code);
        ThrowUtil.throwIfNull(resolved,
                () -> new IllegalArgumentException(
                        "Unknown enum code: '" + code + "' for type: " + type.getSimpleName()));
        return resolved;
    }

    /**
     * 缓存各枚举类型的编码索引，避免重复遍历常量。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/11 14:30
     */
    final class Cache {

        /**
         * 枚举类型到编码映射。
         */
        private static final Map<Class<?>, Map<String, ? extends CaptchaEnum>> MAP = new ConcurrentHashMap<>();

        private Cache() {
        }
    }

    /**
     * 验证码缓存类型枚举。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/20 16:58
     */
    enum CaptchaCacheType implements CaptchaEnum {

        MEMORY("MEMORY", "本地缓存"),

        REDIS("REDIS", "Redis缓存");

        private final String code;

        private final String value;

        CaptchaCacheType(String code, String value) {
            this.code = code;
            this.value = value;
        }

        @Override
        public String getCode() {
            return code;
        }

        @Override
        public String getValue() {
            return value;
        }

        public static CaptchaCacheType ofCode(String code) {
            return CaptchaEnum.ofCode(CaptchaCacheType.class, code);
        }
    }

    /**
     * 验证码Service类型枚举。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/20 16:58
     */
    enum CaptchaServiceType implements CaptchaEnum {

        ROTATEPUZZLE("ROTATEPUZZLE","旋转拼图"),

        BLOCKPUZZLE("BLOCKPUZZLE","滑块拼图"),

        CLICKWORD("CLICKWORD","文字点选"),

        KNOWLEDGE("KNOWLEDGE","知识验证"),

        TEXT("TEXT","文本/运算");

        private final String code;

        private final String value;

        CaptchaServiceType(String code, String value) {
            this.code = code;
            this.value = value;
        }

        @Override
        public String getCode() {
            return code;
        }

        @Override
        public String getValue() {
            return value;
        }

        public static CaptchaServiceType ofCode(String code) {
            return CaptchaEnum.ofCode(CaptchaServiceType.class, code);
        }
    }

    /**
     * 验证码操作类型枚举。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/20 16:58
     */
    enum CaptchaOperationType implements CaptchaEnum {

        GET("GET","获取"),

        CHECK("CHECK","验证"),

        VERIFY("VERIFY","二次验证"),

        LOCK("LOCK","锁定"),

        FAIL("FAIL","失败");

        private final String code;

        private final String value;

        CaptchaOperationType(String code, String value) {
            this.code = code;
            this.value = value;
        }

        @Override
        public String getCode() {
            return code;
        }

        @Override
        public String getValue() {
            return value;
        }

        public static CaptchaOperationType ofCode(String code) {
            return CaptchaEnum.ofCode(CaptchaOperationType.class, code);
        }
    }

    /**
     * 验证码缓存图片键枚举。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/20 16:58
     */
    enum CaptchaCacheKeyEnum implements CaptchaEnum {

        ROTATE_ORIGINAL("ROTATE_ORIGINAL", "旋转拼图底图"),

        ROTATE_BLOCK("ROTATE_BLOCK", "旋转拼图旋转块底图"),

        SLIDING_ORIGINAL("SLIDING_ORIGINAL", "滑动拼图底图"),

        SLIDING_BLOCK("SLIDING_BLOCK", "滑动拼图滑块底图"),

        PIC_CLICK("PIC_CLICK", "文字点选底图");

        private final String code;

        private final String value;

        CaptchaCacheKeyEnum(String code, String value) {
            this.code = code;
            this.value = value;
        }

        @Override
        public String getCode() {
            return code;
        }

        @Override
        public String getValue() {
            return value;
        }

        public static CaptchaCacheKeyEnum ofCode(String code) {
            return CaptchaEnum.ofCode(CaptchaCacheKeyEnum.class, code);
        }
    }
}
