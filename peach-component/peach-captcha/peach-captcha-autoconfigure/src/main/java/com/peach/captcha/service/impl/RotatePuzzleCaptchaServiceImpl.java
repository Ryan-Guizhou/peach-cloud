package com.peach.captcha.service.impl;

import com.alibaba.fastjson.JSON;
import com.peach.captcha.model.CaptchaVO;
import com.peach.captcha.util.AesUtil;
import com.peach.captcha.util.CaptchaImageUtil;
import com.peach.captcha.util.RandomUtils;
import com.peach.common.response.Response;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.response.StatusEnum;
import com.peach.common.util.StringUtil;
import lombok.extern.slf4j.Slf4j;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * 旋转拼图验证码：下发随机旋转的底图，校验用户旋转回正的角度。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/22 11:39
 */
@Slf4j
public class RotatePuzzleCaptchaServiceImpl extends AbstractCacheService {

    /**
     * 旋转验证保存目标角度的属性名。
     */
    private static final String ANGLE_ATTRIBUTE = "angle";

    /**
     * 密钥在缓存中的属性名。
     */
    private static final String SECRET_KEY_ATTRIBUTE = "secretKey";

    /**
     * 允许的角度误差（度）。
     */
    private static final int ANGLE_TOLERANCE = 5;

    @Override
    public Response get(CaptchaVO captchaVO) {
        Response response = super.get(captchaVO);
        if (!validatedReq(response)) {
            return response;
        }

        BufferedImage originalImage = images.getRotateImage();
        if (originalImage == null) {
            log.error("Captcha rotate background image is unavailable");
            return Response.fail("init original rotate image error");
        }

        int randomAngle = RandomUtils.getRandomInt(0, 360);
        BufferedImage rotatedImage = rotateImage(originalImage, randomAngle);

        captchaVO.setRotateImageBase64(CaptchaImageUtil.getImageToBase64Str(rotatedImage));
        // 原图复用滑块原图字段下发，供前端展示参照。
        captchaVO.setSlidingOriginalImageBase64(CaptchaImageUtil.getImageToBase64Str(originalImage));
        captchaVO.setToken(UniqueIdFacade.generateUuid());

        String secretKey = AesUtil.getKey();
        if (properties.isEncryptCoordinates()) {
            captchaVO.setSecretKey(secretKey);
        }

        Map<String, Object> cacheMap = new HashMap<>();
        cacheMap.put(ANGLE_ATTRIBUTE, (360 - randomAngle) % 360);
        cacheMap.put(SECRET_KEY_ATTRIBUTE, secretKey);
        setCaptchaCache(challengeKey(captchaVO.getToken()), JSON.toJSONString(cacheMap));

        return Response.success(captchaVO);
    }

    @Override
    public Response check(CaptchaVO captchaVO) {
        Response response = super.check(captchaVO);
        if (!validatedReq(response)) {
            return response;
        }

        String s = consumeCaptchaByKey(challengeKey(captchaVO.getToken()));
        if (StringUtil.isBlank(s)) {
            log.warn("Captcha challenge is missing or empty");
            return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
        }

        try {
            Map<String, Object> cacheMap = JSON.parseObject(s, Map.class);
            if (cacheMap == null) {
                log.error("Captcha cached challenge cannot be parsed");
                return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
            }

            Integer targetAngle = (Integer) cacheMap.get(ANGLE_ATTRIBUTE);
            String secretKey = (String) cacheMap.get(SECRET_KEY_ATTRIBUTE);
            Double userAngleDouble = parseUserAngle(captchaVO.getAnswer(), secretKey);
            if (userAngleDouble == null) {
                afterValidateFail(captchaVO);
                return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
            }
            int userAngle = userAngleDouble.intValue();

            int diff = Math.abs(userAngle - targetAngle);
            // 处理 0/360 边界。
            if (diff > 180) {
                diff = 360 - diff;
            }
            if (diff > ANGLE_TOLERANCE) {
                afterValidateFail(captchaVO);
                return Response.fail("validate fail");
            }

            String value = AesUtil.aesEncrypt(
                    captchaVO.getToken().concat("@").concat(String.valueOf(userAngle)), secretKey);
            setCaptchaCache(receiptKey(value), captchaVO.getToken());

            captchaVO.setResult(true);
            captchaVO.setCaptchaVerification(value);
            return Response.success(captchaVO);
        } catch (Exception e) {
            log.warn("Rotate captcha check failed, reason={}", e.getClass().getSimpleName());
            afterValidateFail(captchaVO);
            return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
        }
    }

    @Override
    public Response verification(CaptchaVO captchaVO) {
        Response response = super.verification(captchaVO);
        if (!validatedReq(response)) {
            return response;
        }
        if (consumeCaptchaByKey(receiptKey(captchaVO.getCaptchaVerification())) == null) {
            log.warn("Captcha receipt is missing or already consumed");
            return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
        }
        return Response.success();
    }

    /**
     * 按指定角度旋转图片。
     *
     * @param bufferedImage 原始图片
     * @param angle 旋转角度
     * @return 旋转后的图片
     */
    private BufferedImage rotateImage(BufferedImage bufferedImage, int angle) {
        int width = bufferedImage.getWidth();
        int height = bufferedImage.getHeight();

        BufferedImage rotatedImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = rotatedImage.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        AffineTransform transform = new AffineTransform();
        transform.rotate(Math.toRadians(angle), width / 2.0, height / 2.0);
        g2d.setTransform(transform);
        g2d.drawImage(bufferedImage, 0, 0, null);
        g2d.dispose();
        return rotatedImage;
    }

    /**
     * 解析用户提交的旋转角度。
     *
     * @param pointJson 坐标数据
     * @param secretKey 加密密钥
     * @return 用户旋转角度；解析失败时为 {@code null}
     */
    private Double parseUserAngle(String pointJson, String secretKey) {
        try {
            String decrypted = AesUtil.aesDecrypt(pointJson, secretKey);
            Map<?, ?> userMap = JSON.parseObject(decrypted, Map.class);
            if (userMap != null && userMap.containsKey(ANGLE_ATTRIBUTE)) {
                return Double.parseDouble(userMap.get(ANGLE_ATTRIBUTE).toString());
            }
            return Double.parseDouble(decrypted);
        } catch (Exception e) {
            log.warn("Rotate captcha angle parse failed, reason={}", e.getClass().getSimpleName());
            return null;
        }
    }
}
