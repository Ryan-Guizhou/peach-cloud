package com.peach.captcha.service.impl;

import com.peach.captcha.CaptchaProperties;
import com.peach.captcha.model.CaptchaVO;
import com.peach.captcha.util.AesUtil;
import com.peach.captcha.util.CaptchaImageUtil;
import com.peach.captcha.util.RandomUtils;
import com.peach.common.response.Response;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.response.StatusEnum;
import com.peach.common.util.PeachSecureRandom;
import com.peach.common.util.StringUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.security.SecureRandom;
import java.util.Map;

/**
 * 知识问答验证码：下发一道内置题库题目，校验用户输入的答案。
 *
 * 答案匹配允许极小的表述差异（例如「是」与「是的」），超出该范围的回答一律失败。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/22 14:10
 */
@Slf4j
public class KnowledgeCaptchaServiceImpl extends AbstractCacheService {

    /**
     * 验证底图宽度（像素）。
     */
    private static final int IMAGE_WIDTH = 200;

    /**
     * 验证底图高度（像素）。
     */
    private static final int IMAGE_HEIGHT = 60;

    /**
     * 答案与密钥在缓存中的分隔符。
     */
    private static final String ANSWER_SEPARATOR = "#";

    /**
     * 生成题目与随机位置的密码学安全随机源。
     */
    private static final SecureRandom RANDOM = PeachSecureRandom.get();

    /**
     * 内置题库：题目 -> 标准答案。类加载时一次性读取，之后只读。
     */
    private static final Map<String, String> QUESTION_BANK = loadQuestionBank();

    /**
     * 从 classpath 读取内置题库。
     *
     * @return 只读题库；资源缺失时返回空表
     */
    @SuppressWarnings("unchecked")
    private static Map<String, String> loadQuestionBank() {
        try (InputStream stream = KnowledgeCaptchaServiceImpl.class.getClassLoader()
                .getResourceAsStream("defaultImages/knowledge/knowledge.json")) {
            if (stream == null) {
                log.error("Knowledge captcha question bank is not found on classpath");
                return Map.of();
            }
            Map<String, String> parsed = new ObjectMapper().readValue(stream, Map.class);
            return Map.copyOf(parsed);
        } catch (Exception e) {
            log.error("Knowledge captcha question bank cannot be parsed", e);
            return Map.of();
        }
    }

    @Override
    public Response get(CaptchaVO captchaVO) {
        Response response = super.get(captchaVO);
        if (!validatedReq(response)) {
            return response;
        }
        if (QUESTION_BANK.isEmpty()) {
            log.error("Knowledge captcha question bank is empty");
            return Response.fail("knowledge captcha unavailable");
        }

        Object[] keys = QUESTION_BANK.keySet().toArray();
        String question = (String) keys[RandomUtils.getRandomInt(0, keys.length)];
        String answer = QUESTION_BANK.get(question);

        captchaVO.setSlidingOriginalImageBase64(CaptchaImageUtil.getImageToBase64Str(generateImage(question)));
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
            return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
        }

        String[] parts = val.split(ANSWER_SEPARATOR);
        if (parts.length != 2) {
            return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
        }
        String rightAnswer = parts[0];
        String secretKey = parts[1];

        try {
            String userAnswer = AesUtil.aesDecrypt(captchaVO.getAnswer(), secretKey);
            if (userAnswer != null) {
                userAnswer = userAnswer.trim();
            }
            if (!checkAnswer(rightAnswer, userAnswer)) {
                afterValidateFail(captchaVO);
                return Response.fail("validate fail");
            }

            String value = AesUtil.aesEncrypt(captchaVO.getToken().concat("@").concat(userAnswer), secretKey);
            setCaptchaCache(receiptKey(value), captchaVO.getToken());

            captchaVO.setResult(true);
            captchaVO.setCaptchaVerification(value);
            return Response.success(captchaVO);
        } catch (Exception e) {
            log.warn("Knowledge captcha check failed, reason={}", e.getClass().getSimpleName());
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
     * 判断知识问答的答案是否匹配。
     *
     * @param right 正确答案
     * @param user 用户答案
     * @return 答案是否可接受
     */
    private boolean checkAnswer(String right, String user) {
        if (user == null) {
            return false;
        }
        return right.equals(user)
                || (user.contains(right) && user.length() < right.length() + 2)
                || (right.contains(user) && right.length() < user.length() + 2);
    }

    /**
     * 绘制知识问答验证码图片。
     *
     * @param text 绘制文本
     * @return 生成的问答图片
     */
    private BufferedImage generateImage(String text) {
        BufferedImage image = new BufferedImage(IMAGE_WIDTH, IMAGE_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = image.createGraphics();

        g2d.setColor(new Color(240, 240, 240));
        g2d.fillRect(0, 0, IMAGE_WIDTH, IMAGE_HEIGHT);
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawInterference(g2d);

        g2d.setColor(Color.DARK_GRAY);
        CaptchaProperties.Watermark watermark = properties.getWatermark();
        Font font = this.waterMarkFont != null
                ? this.waterMarkFont.deriveFont(Font.BOLD, 22f)
                : new Font(watermark.getFont(), Font.BOLD, 22);
        g2d.setFont(font);

        FontMetrics fm = g2d.getFontMetrics();
        int textWidth = fm.stringWidth(text);
        int x = (IMAGE_WIDTH - textWidth) / 2;
        int y = (IMAGE_HEIGHT - fm.getHeight()) / 2 + fm.getAscent();
        g2d.drawString(text, x, y);

        g2d.dispose();
        return image;
    }

    /**
     * 为验证图片添加干扰线。
     *
     * @param g 绘图上下文
     */
    private void drawInterference(Graphics2D g) {
        g.setColor(new Color(200, 200, 200));
        for (int i = 0; i < 10; i++) {
            int x1 = RANDOM.nextInt(IMAGE_WIDTH);
            int y1 = RANDOM.nextInt(IMAGE_HEIGHT);
            int x2 = RANDOM.nextInt(IMAGE_WIDTH);
            int y2 = RANDOM.nextInt(IMAGE_HEIGHT);
            g.drawLine(x1, y1, x2, y2);
        }
    }
}
