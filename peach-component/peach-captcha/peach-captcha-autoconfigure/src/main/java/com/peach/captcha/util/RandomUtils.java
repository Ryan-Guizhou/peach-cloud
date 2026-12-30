package com.peach.captcha.util;

import com.peach.common.constant.PubCommonConst;
import com.peach.common.util.PeachSecureRandom;
import lombok.extern.slf4j.Slf4j;

import java.io.UnsupportedEncodingException;
import java.security.SecureRandom;

/**
 * 验证码取值工具：随机整数、随机字符串与随机汉字。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/21 13:50
 */
@Slf4j
public final class RandomUtils {

    /**
     * 随机字符串使用的字符集。
     */
    private static final String ALPHANUMERIC = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    /**
     * 汉字区编码起始值，一级汉字占 16~55 区。
     */
    private static final int HAN_HIGH_BASE = 176;

    /**
     * 一级汉字区数量。
     */
    private static final int HAN_HIGH_RANGE = 39;

    /**
     * 汉字位编码起始值，每区 94 个汉字。
     */
    private static final int HAN_LOW_BASE = 161;

    /**
     * 汉字位数量。
     */
    private static final int HAN_LOW_RANGE = 93;

    /**
     * 挑战密钥与 token 需要密码学安全随机源，避免可预测的验证码内容。
     */
    private static final SecureRandom RANDOM = PeachSecureRandom.get();

    private RandomUtils() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 生成区间内随机整数，包含起始值、不含结束值。
     *
     * @param startNum 起始值，含
     * @param endNum 结束值，不含
     * @return 区间内随机整数
     */
    public static int getRandomInt(int startNum, int endNum) {
        if (startNum >= endNum) {
            throw new IllegalArgumentException("startNum must be less than endNum");
        }
        return RANDOM.nextInt(startNum, endNum);
    }

    /**
     * 生成指定长度的小写字母与数字随机串。
     *
     * @param length 目标长度
     * @return 随机串
     */
    public static String getRandomString(int length) {
        if (length <= 0) {
            throw new IllegalArgumentException("length must be greater than 0");
        }
        StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            builder.append(ALPHANUMERIC.charAt(RANDOM.nextInt(ALPHANUMERIC.length())));
        }
        return builder.toString();
    }

    /**
     * 生成一个一级汉字。
     *
     * @return 随机汉字，编码不可用时返回 null
     */
    public static String getRandomHan() {
        int highCode = HAN_HIGH_BASE + RANDOM.nextInt(HAN_HIGH_RANGE);
        int lowCode = HAN_LOW_BASE + RANDOM.nextInt(HAN_LOW_RANGE);
        byte[] bytes = {(byte) highCode, (byte) lowCode};
        try {
            return new String(bytes, PubCommonConst.GBK);
        } catch (UnsupportedEncodingException e) {
            log.error("Cannot encode captcha character, errorType={}", e.getClass().getSimpleName());
            return null;
        }
    }
}
