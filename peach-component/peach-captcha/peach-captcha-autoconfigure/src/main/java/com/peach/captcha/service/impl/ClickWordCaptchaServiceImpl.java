package com.peach.captcha.service.impl;

import com.alibaba.fastjson.JSON;
import com.peach.captcha.CaptchaProperties;
import com.peach.captcha.key.CaptchaRedisKey;
import com.peach.captcha.model.CaptchaVO;
import com.peach.captcha.model.PointVO;
import com.peach.captcha.util.AesUtil;
import com.peach.captcha.util.CaptchaImageUtil;
import com.peach.captcha.util.JsonUtil;
import com.peach.captcha.util.RandomUtils;
import com.peach.common.key.KeyBuilder;
import com.peach.common.response.Response;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.response.StatusEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * 文字点选验证码：在底图上随机绘制汉字，要求用户按提示顺序依次点击。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/22 11:36
 */
@Slf4j
public class ClickWordCaptchaServiceImpl extends AbstractCacheService {

    /**
     * 底图上绘制的汉字总数。
     */
    private static final int WORD_TOTAL_COUNT = 5;

    /**
     * 需要用户点击的汉字个数。
     */
    private static final int CHECK_WORD_COUNT = 3;

    /**
     * 点击坐标允许的误差像素。
     */
    private static final int POINT_TOLERANCE = 25;

    /**
     * 点选文字字体。
     */
    protected Font clickWordFont;

    // 字体在基类初始化图片资源之后按点选配置单独装载。
    @Override
    public synchronized void init(CaptchaProperties config) {
        super.init(config);
        this.clickWordFont = loadFont(config.getClickWord().getFont(), config.getClickWord().getSize());
    }

    @Override
    public Response get(CaptchaVO captchaVO) {
        Response response = super.get(captchaVO);
        if (!validatedReq(response)) {
            return response;
        }

        BufferedImage backgroundImage = images.getPicClickImage();
        if (backgroundImage == null) {
            log.error("Captcha click word background image is unavailable");
            return Response.fail("init original click word image error");
        }

        CaptchaVO imageData = getImageData(backgroundImage);
        if (imageData == null || StringUtils.isBlank(imageData.getPicClickBase64())) {
            return Response.fail("captcha image generate failed");
        }
        return Response.success(imageData);
    }

    @Override
    public Response check(CaptchaVO captchaVO) {
        Response response = super.check(captchaVO);
        if (!validatedReq(response)) {
            return response;
        }

        // 原子消费一次性挑战，防止并发重复创建二次校验凭证。
        String s = consumeCaptchaByKey(KeyBuilder
                .from(CaptchaRedisKey.CLICK_CHALLENGE, captchaVO.getToken())
                .getRealKey());
        if (s == null) {
            log.warn("Captcha challenge is missing or already consumed");
            return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
        }

        List<PointVO> cachePoints;
        List<PointVO> userPoints = new ArrayList<>();
        try {
            cachePoints = JsonUtil.parseArray(s);
            if (cachePoints.isEmpty()) {
                return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
            }
            List<String> encryptedPointList = JSON.parseArray(captchaVO.getAnswer(), String.class);
            if (encryptedPointList == null || cachePoints.size() != encryptedPointList.size()) {
                return Response.fail("validate fail: point count mismatch");
            }

            String secretKey = cachePoints.get(0).secretKey();
            for (String encryptedPoint : encryptedPointList) {
                String decryptedPointJson = AesUtil.aesDecrypt(encryptedPoint, secretKey);
                PointVO point = JsonUtil.parseObject(decryptedPointJson);
                if (point == null) {
                    return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
                }
                userPoints.add(point);
            }
        } catch (Exception e) {
            log.warn("Click captcha answer is invalid, reason={}", e.getClass().getSimpleName());
            afterValidateFail(captchaVO);
            return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
        }

        for (int i = 0; i < cachePoints.size(); i++) {
            PointVO target = cachePoints.get(i);
            PointVO source = userPoints.get(i);
            if (Math.abs(target.x() - source.x()) > POINT_TOLERANCE
                    || Math.abs(target.y() - source.y()) > POINT_TOLERANCE) {
                afterValidateFail(captchaVO);
                return Response.fail("validate fail");
            }
        }

        String secretKey = cachePoints.get(0).secretKey();
        String value;
        try {
            value = AesUtil.aesEncrypt(captchaVO.getToken().concat("@").concat(JsonUtil.toJsonString(userPoints)),
                    secretKey);
        } catch (Exception e) {
            log.error("Captcha answer encryption failed", e);
            return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
        }

        // 点选回执使用独立键，与滑块回执互不通用。
        setCaptchaCache(KeyBuilder.from(CaptchaRedisKey.CLICK_RECEIPT, value).getRealKey(), captchaVO.getToken());

        CaptchaVO receipt = new CaptchaVO();
        receipt.setResult(true);
        receipt.setCaptchaVerification(value);
        return Response.success(receipt);
    }

    @Override
    public Response verification(CaptchaVO captchaVO) {
        Response response = super.verification(captchaVO);
        if (!validatedReq(response)) {
            return response;
        }

        String codeKey = KeyBuilder
                .from(CaptchaRedisKey.CLICK_RECEIPT, captchaVO.getCaptchaVerification())
                .getRealKey();
        if (consumeCaptchaByKey(codeKey) == null) {
            log.warn("Captcha receipt is missing or already consumed");
            return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
        }
        return Response.success();
    }

    /**
     * 生成不重叠的随机坐标。
     *
     * @param width 画布宽度
     * @param height 画布高度
     * @param existPoints 已占用的坐标
     * @return 新坐标
     */
    private PointVO generateRandomPoint(int width, int height, List<PointVO> existPoints) {
        for (int i = 0; i < 100; i++) {
            int x = RandomUtils.getRandomInt(20, width - 20 - HAN_ZI_SIZE);
            int y = RandomUtils.getRandomInt(20 + HAN_ZI_SIZE, height - 20);

            boolean overlap = false;
            for (PointVO p : existPoints) {
                if (Math.sqrt(Math.pow((double) x - p.x(), 2) + Math.pow((double) y - p.y(), 2))
                        < HAN_ZI_SIZE * 1.5) {
                    overlap = true;
                    break;
                }
            }
            if (!overlap) {
                return new PointVO(null, x, y);
            }
        }
        // 极端情况下找不到空位，退回一个随机坐标，避免无限重试。
        return new PointVO(null, RandomUtils.getRandomInt(20, width - 20), RandomUtils.getRandomInt(20, height - 20));
    }

    /**
     * 生成验证码图片与答案坐标。
     *
     * @param backgroundImage 底图
     * @return 携带图片与 token 的挑战数据
     */
    private CaptchaVO getImageData(BufferedImage backgroundImage) {
        int width = backgroundImage.getWidth();
        int height = backgroundImage.getHeight();

        BufferedImage originalImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = originalImage.createGraphics();
        graphics.setComposite(AlphaComposite.SrcOver);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.drawImage(backgroundImage, 0, 0, null);

        String waterMark = properties.getWatermark().getText();
        if (this.waterMarkFont != null) {
            graphics.setFont(waterMarkFont);
            graphics.setColor(Color.white);
            graphics.drawString(waterMark, width - getEnOrChLength(waterMark), height - (HAN_ZI_SIZE / 2) + 7);
        }

        List<String> words = new ArrayList<>();
        while (words.size() < WORD_TOTAL_COUNT) {
            String s = RandomUtils.getRandomHan();
            if (s != null && !words.contains(s)) {
                words.add(s);
            }
        }

        List<Integer> checkIndices = new ArrayList<>();
        List<String> checkWords = new ArrayList<>();
        while (checkIndices.size() < CHECK_WORD_COUNT) {
            int index = RandomUtils.getRandomInt(0, WORD_TOTAL_COUNT);
            if (!checkIndices.contains(index)) {
                checkIndices.add(index);
                checkWords.add(words.get(index));
            }
        }

        List<PointVO> pointList = new ArrayList<>();
        Font font = this.clickWordFont;
        graphics.setFont(font);

        for (int i = 0; i < WORD_TOTAL_COUNT; i++) {
            String word = words.get(i);
            PointVO point = generateRandomPoint(width, height, pointList);
            pointList.add(point);

            graphics.setColor(new Color(
                    RandomUtils.getRandomInt(0, 255),
                    RandomUtils.getRandomInt(0, 255),
                    RandomUtils.getRandomInt(0, 255)));

            AffineTransform at = new AffineTransform();
            at.rotate(Math.toRadians(RandomUtils.getRandomInt(-45, 45)));
            graphics.setFont(font.deriveFont(at));
            graphics.drawString(word, point.x(), point.y());
        }

        graphics.setFont(font);
        FontMetrics fm = graphics.getFontMetrics();
        int textHeight = fm.getAscent();

        // 计算待点击汉字的中心坐标，所有点共用同一把密钥。
        String secretKey = AesUtil.getKey();
        List<PointVO> checkPointList = new ArrayList<>();
        for (Integer index : checkIndices) {
            PointVO p = pointList.get(index);
            String word = words.get(index);
            int textWidth = fm.stringWidth(word);
            checkPointList.add(new PointVO(secretKey, p.x() + textWidth / 2, p.y() - textHeight / 2));
        }
        graphics.dispose();

        BufferedImage tipImage = new BufferedImage(240, 40, BufferedImage.TYPE_INT_ARGB);
        Graphics2D tipG = tipImage.createGraphics();
        tipG.setComposite(AlphaComposite.SrcOver);
        tipG.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        tipG.setColor(Color.WHITE);
        tipG.fillRect(0, 0, 240, 40);
        tipG.setColor(Color.BLACK);
        tipG.setFont(font.deriveFont(Font.BOLD, 20f));
        tipG.drawString("请依次点击：", 10, 25);

        int xOffset = 130;
        for (String word : checkWords) {
            tipG.setColor(new Color(
                    RandomUtils.getRandomInt(0, 150),
                    RandomUtils.getRandomInt(0, 150),
                    RandomUtils.getRandomInt(0, 150)));
            tipG.drawString(word, xOffset, 25);
            xOffset += 25;
        }
        tipG.dispose();

        String originalImageBase64 = CaptchaImageUtil.getImageToBase64Str(originalImage);
        String tipImageBase64 = CaptchaImageUtil.getImageToBase64Str(tipImage);
        if (StringUtils.isBlank(originalImageBase64) || StringUtils.isBlank(tipImageBase64)) {
            log.error("Captcha click word images are empty");
            return null;
        }

        CaptchaVO vo = new CaptchaVO();
        vo.setPicClickBase64(originalImageBase64);
        vo.setPicClickpromptBase64(tipImageBase64);
        vo.setToken(UniqueIdFacade.generateUuid());
        vo.setSecretKey(secretKey);

        setCaptchaCache(KeyBuilder
                .from(CaptchaRedisKey.CLICK_CHALLENGE, vo.getToken())
                .getRealKey(), JsonUtil.toJsonString(checkPointList));
        return vo;
    }
}
