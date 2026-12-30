package com.peach.captcha.service.impl;

import com.peach.captcha.model.CaptchaVO;
import com.peach.captcha.util.AesUtil;
import com.peach.captcha.util.CaptchaImageUtil;
import com.peach.captcha.util.RandomUtils;
import com.peach.common.response.Response;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.response.StatusEnum;
import com.peach.common.util.PeachSecureRandom;
import com.peach.common.util.StringUtil;
import lombok.extern.slf4j.Slf4j;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.security.SecureRandom;

/**
 * 文字/算术验证码：下发算式或字符图片，校验用户输入的答案。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/22 14:00
 */
@Slf4j
public class TextCaptchaServiceImpl extends AbstractCacheService {

    /**
     * 验证底图宽度（像素）。
     */
    private static final int IMAGE_WIDTH = 160;

    /**
     * 验证底图高度（像素）。
     */
    private static final int IMAGE_HEIGHT = 60;

    /**
     * 答案与密钥在缓存中的分隔符。
     */
    private static final String ANSWER_SEPARATOR = "#";

    /**
     * 复用安全随机数实例，用于选择验证码类型和生成图片噪点。
     */
    private static final SecureRandom RANDOM = PeachSecureRandom.get();

    @Override
    public Response get(CaptchaVO captchaVO) {
        Response response = super.get(captchaVO);
        if (!validatedReq(response)) {
            return response;
        }

        Object[] imageAndAnswer = generateImageAndAnswer();
        BufferedImage image = (BufferedImage) imageAndAnswer[0];
        String answer = (String) imageAndAnswer[1];

        captchaVO.setSlidingOriginalImageBase64(CaptchaImageUtil.getImageToBase64Str(image));
        captchaVO.setToken(UniqueIdFacade.generateUuid());

        String secretKey = AesUtil.getKey();
        if (properties.isEncryptCoordinates()) {
            captchaVO.setSecretKey(secretKey);
        }

        setCaptchaCache(challengeKey(captchaVO.getToken()), answer + ANSWER_SEPARATOR + secretKey);
        return Response.success(captchaVO);
    }

    @Override
    public Response check(CaptchaVO captchaVO) {
        Response response = super.check(captchaVO);
        if (!validatedReq(response)) {
            return response;
        }

        String val = consumeCaptchaByKey(challengeKey(captchaVO.getToken()));
        if (StringUtil.isBlank(val)) {
            log.warn("Captcha challenge is missing or empty");
            return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
        }

        String[] parts = val.split(ANSWER_SEPARATOR);
        if (parts.length != 2) {
            log.warn("Captcha cached challenge has an unexpected format");
            return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
        }
        String rightAnswer = parts[0];
        String secretKey = parts[1];

        try {
            String userAnswer = AesUtil.aesDecrypt(captchaVO.getAnswer(), secretKey);
            if (!rightAnswer.equalsIgnoreCase(userAnswer)) {
                afterValidateFail(captchaVO);
                return Response.fail("validate fail");
            }

            String value = AesUtil.aesEncrypt(captchaVO.getToken().concat("@").concat(userAnswer), secretKey);
            setCaptchaCache(receiptKey(value), captchaVO.getToken());

            captchaVO.setResult(true);
            captchaVO.setCaptchaVerification(value);
            return Response.success(captchaVO);
        } catch (Exception e) {
            log.warn("Text captcha check failed, reason={}", e.getClass().getSimpleName());
            afterValidateFail(captchaVO);
            return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
        }
    }

    @Override
    public Response verification(CaptchaVO captchaVO) {
        Response r = super.verification(captchaVO);
        if (!validatedReq(r)) {
            return r;
        }
        try {
            if (consumeCaptchaByKey(receiptKey(captchaVO.getCaptchaVerification())) == null) {
                log.warn("Captcha receipt is missing or already consumed");
                return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
            }
            return Response.success();
        } catch (Exception e) {
            log.warn("Captcha secondary verification failed, reason={}", e.getClass().getSimpleName());
            return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
        }
    }

    /**
     * 生成图片与答案。
     *
     * @return 二元数组，下标 0 为图片、下标 1 为答案
     */
    private Object[] generateImageAndAnswer() {
        BufferedImage image = new BufferedImage(IMAGE_WIDTH, IMAGE_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = image.createGraphics();

        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, IMAGE_WIDTH, IMAGE_HEIGHT);
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        String displayText = "";
        String answer = "";

        int maxRetries = 3;
        int fontSize = 30;
        Font font = null;
        FontMetrics fm = null;

        for (int i = 0; i <= maxRetries; i++) {
            Object[] content = generateContent();
            displayText = (String) content[0];
            answer = (String) content[1];

            if (i == maxRetries) {
                displayText = "1 + 1 = ?";
                answer = "2";
            }

            font = this.waterMarkFont != null
                    ? this.waterMarkFont.deriveFont(Font.BOLD, fontSize)
                    : new Font("Arial", Font.BOLD, fontSize);
            g2d.setFont(font);
            fm = g2d.getFontMetrics();

            // 按最小字号估算，能放下就不再重试。
            Font minFont = font.deriveFont(Font.BOLD, 12f);
            g2d.setFont(minFont);
            FontMetrics minFm = g2d.getFontMetrics();
            if (minFm.stringWidth(displayText) < IMAGE_WIDTH - 20) {
                g2d.setFont(font);
                fm = g2d.getFontMetrics();
                break;
            }
        }

        drawInterference(g2d);
        g2d.setColor(Color.BLACK);

        int textWidth = fm.stringWidth(displayText);
        while (textWidth > IMAGE_WIDTH - 20 && fontSize > 12) {
            fontSize -= 2;
            font = font.deriveFont(Font.BOLD, fontSize);
            g2d.setFont(font);
            fm = g2d.getFontMetrics();
            textWidth = fm.stringWidth(displayText);
        }

        int x = (IMAGE_WIDTH - textWidth) / 2;
        int y = (IMAGE_HEIGHT - fm.getHeight()) / 2 + fm.getAscent();
        g2d.drawString(displayText, x, y);

        drawNoise(image);
        g2d.dispose();
        return new Object[]{image, answer};
    }

    /**
     * 生成算式或字符内容。
     *
     * @return 二元数组，下标 0 为展示文本、下标 1 为答案
     */
    private Object[] generateContent() {
        boolean isMath = RANDOM.nextBoolean();
        String displayText;
        String answer;

        if (isMath) {
            int num1 = RandomUtils.getRandomInt(1, 20);
            int num2 = RandomUtils.getRandomInt(1, 20);
            int operator = RandomUtils.getRandomInt(0, 3);
            switch (operator) {
                case 0 -> {
                    displayText = num1 + " + " + num2 + " = ?";
                    answer = String.valueOf(num1 + num2);
                }
                case 1 -> {
                    if (num1 < num2) {
                        int temp = num1;
                        num1 = num2;
                        num2 = temp;
                    }
                    displayText = num1 + " - " + num2 + " = ?";
                    answer = String.valueOf(num1 - num2);
                }
                default -> {
                    num1 = RandomUtils.getRandomInt(1, 10);
                    num2 = RandomUtils.getRandomInt(1, 10);
                    displayText = num1 + " * " + num2 + " = ?";
                    answer = String.valueOf(num1 * num2);
                }
            }
        } else {
            answer = RandomUtils.getRandomString(5);
            displayText = answer;
        }
        return new Object[]{displayText, answer};
    }

    /**
     * 绘制干扰线。
     *
     * @param g 绘图上下文
     */
    private void drawInterference(Graphics2D g) {
        g.setColor(Color.LIGHT_GRAY);
        for (int i = 0; i < 5; i++) {
            int x1 = RandomUtils.getRandomInt(0, IMAGE_WIDTH);
            int y1 = RandomUtils.getRandomInt(0, IMAGE_HEIGHT);
            int x2 = RandomUtils.getRandomInt(0, IMAGE_WIDTH);
            int y2 = RandomUtils.getRandomInt(0, IMAGE_HEIGHT);
            g.drawLine(x1, y1, x2, y2);
        }
    }

    /**
     * 绘制噪点。
     *
     * @param image 目标图片
     */
    private void drawNoise(BufferedImage image) {
        for (int i = 0; i < 50; i++) {
            int x = RANDOM.nextInt(IMAGE_WIDTH);
            int y = RANDOM.nextInt(IMAGE_HEIGHT);
            image.setRGB(x, y, new Color(RANDOM.nextInt(255), RANDOM.nextInt(255), RANDOM.nextInt(255)).getRGB());
        }
    }
}
