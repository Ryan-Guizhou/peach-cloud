package com.peach.captcha.service.impl;

import com.peach.captcha.constant.CaptchaConst;
import com.peach.captcha.model.CaptchaVO;
import com.peach.captcha.model.PointVO;
import com.peach.captcha.util.AesUtil;
import com.peach.captcha.util.CaptchaImageUtil;
import com.peach.captcha.util.JsonUtil;
import com.peach.captcha.util.RandomUtils;
import com.peach.common.response.Response;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.response.StatusEnum;
import com.peach.common.util.PeachSecureRandom;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Transparency;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.Objects;

/**
 * 滑块拼图验证码：下发带缺口底图与滑块，校验前端提交的横坐标。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/21 17:10
 */
@Slf4j
public class BlockPuzzleCaptchaServiceImpl extends AbstractCacheService {

    @Override
    public Response get(CaptchaVO captchaVO) {
        Response response = super.get(captchaVO);
        if (!validatedReq(response)) {
            return response;
        }
        BufferedImage originalSlidingImage = images.getSlidingImage();
        if (originalSlidingImage == null) {
            log.error("Captcha sliding background image is unavailable");
            return Response.fail("init original sliding image error");
        }

        String waterMark = properties.getWatermark().getText();
        Graphics graphics = originalSlidingImage.getGraphics();
        int height = originalSlidingImage.getHeight();
        int width = originalSlidingImage.getWidth();
        graphics.setColor(Color.white);
        graphics.setFont(waterMarkFont);
        graphics.drawString(waterMark, width - getEnOrChLength(waterMark), height - (HAN_ZI_SIZE / 2) + 7);

        String slidingBlockString = images.getSlidingBlockString();
        BufferedImage slidingBlockImage = CaptchaImageUtil.getBase64StrToImage(slidingBlockString);
        if (slidingBlockImage == null) {
            log.error("Captcha sliding block image is unavailable");
            return Response.fail("init sliding block image error");
        }

        CaptchaVO captcha = pictureTemplatesCut(originalSlidingImage, slidingBlockImage, slidingBlockString);
        if (captcha == null
                || StringUtils.isBlank(captcha.getSlidingOriginalImageBase64())
                || StringUtils.isBlank(captcha.getNewSlidingBlockingImageBase64())) {
            return Response.fail("pictureTemplatesCut error");
        }

        return Response.success(captcha);
    }

    @Override
    public Response check(CaptchaVO captchaVO) {
        Response check = super.check(captchaVO);
        if (!validatedReq(check)) {
            return check;
        }
        String pointJson = consumeCaptchaByKey(challengeKey(captchaVO.getToken()));
        if (pointJson == null) {
            log.warn("Captcha challenge is missing or already consumed");
            return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
        }
        PointVO cachePoint;
        PointVO frontPoint;
        try {
            cachePoint = JsonUtil.parseObject(pointJson);
            if (cachePoint == null) {
                afterValidateFail(captchaVO);
                return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
            }
            pointJson = decrypt(captchaVO.getAnswer(), cachePoint.secretKey());
            frontPoint = JsonUtil.parseObject(pointJson);
        } catch (Exception e) {
            log.error("Captcha coordinate parsing failed", e);
            afterValidateFail(captchaVO);
            return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
        }

        int slipOffset = properties.getBlockPuzzle().getSlipOffset();
        if (frontPoint == null || cachePoint.x() - slipOffset > frontPoint.x()
                || frontPoint.x() > cachePoint.x() + slipOffset
                || cachePoint.y() != frontPoint.y()) {
            afterValidateFail(captchaVO);
            return Response.fail("coordinate error");
        }

        String secretKey = cachePoint.secretKey();
        String value;
        try {
            value = AesUtil.aesEncrypt(captchaVO.getToken().concat("@").concat(pointJson), secretKey);
        } catch (Exception e) {
            log.error("Captcha answer encryption failed", e);
            afterValidateFail(captchaVO);
            return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
        }
        setCaptchaCache(receiptKey(value), captchaVO.getToken());
        captchaVO.setResult(true);
        captchaVO.resetClientFlag();
        captchaVO.setCaptchaVerification(value);
        return Response.success(captchaVO);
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
            log.error("Captcha secondary verification failed", e);
            return Response.fail(StatusEnum.API_CAPTCHA_INVALID);
        }
    }

    /**
     * 按随机坐标切出滑块，并把坐标写入缓存。
     *
     * @param slidingOriginalImage 滑块原始底图
     * @param slidingBlockingImage 滑块模板
     * @param slidingBlockingBase64 滑块模板的 base64 原文，用于干扰项去重
     * @return 携带图片与 token 的挑战数据；生成失败时返回 {@code null}
     */
    public CaptchaVO pictureTemplatesCut(BufferedImage slidingOriginalImage, BufferedImage slidingBlockingImage,
                                        String slidingBlockingBase64) {
        try {
            CaptchaVO dataVO = new CaptchaVO();

            int slidingOriginalImageWidth = slidingOriginalImage.getWidth();
            int slidingOriginalImageHeight = slidingOriginalImage.getHeight();
            int slidingBlockingImageWidth = slidingBlockingImage.getWidth();
            int slidingBlockingImageHeight = slidingBlockingImage.getHeight();

            PointVO point = generateSlidingPoint(slidingOriginalImageWidth, slidingOriginalImageHeight,
                    slidingBlockingImageWidth, slidingBlockingImageHeight);
            int x = point.x();

            BufferedImage newSlidingImage = new BufferedImage(slidingBlockingImageWidth,
                    slidingBlockingImageHeight, slidingBlockingImage.getType());
            Graphics2D graphics = newSlidingImage.createGraphics();
            int bold = 5;
            newSlidingImage = graphics.getDeviceConfiguration().createCompatibleImage(
                    slidingBlockingImageWidth, slidingBlockingImageHeight, Transparency.TRANSLUCENT);
            cutByTemplate(slidingOriginalImage, slidingBlockingImage, newSlidingImage, x);

            extracted(slidingOriginalImage, slidingBlockingBase64, slidingOriginalImageWidth,
                    slidingBlockingImageWidth, x);

            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setStroke(new BasicStroke(bold, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL));
            graphics.drawImage(newSlidingImage, 0, 0, null);
            graphics.dispose();

            byte[] jigsawImages = toPngBytes(newSlidingImage);
            byte[] oriCopyImages = toPngBytes(slidingOriginalImage);
            Base64.Encoder encoder = Base64.getEncoder();
            dataVO.setSlidingOriginalImageBase64(encoder.encodeToString(oriCopyImages).replaceAll("[\\r\\n]", ""));
            dataVO.setNewSlidingBlockingImageBase64(encoder.encodeToString(jigsawImages).replaceAll("[\\r\\n]", ""));
            dataVO.setToken(UniqueIdFacade.generateUuid());
            dataVO.setSecretKey(point.secretKey());
            // 坐标只在后端缓存，前端只拿到图片和 token。
            setCaptchaCache(challengeKey(dataVO.getToken()), point.toJsonString());
            return dataVO;
        } catch (Exception e) {
            log.error("Failed to cut captcha puzzle", e);
            return null;
        }
    }

    /**
     * 将图片编码为 PNG 字节。
     *
     * @param image 图片
     * @return PNG 字节
     * @throws java.io.IOException 编码失败
     */
    private static byte[] toPngBytes(BufferedImage image) throws java.io.IOException {
        ByteArrayOutputStream os = new ByteArrayOutputStream();
        ImageIO.write(image, CaptchaConst.IMAGE_TYPE_PNG, os);
        return os.toByteArray();
    }

    /**
     * 按配置的干扰强度在底图上叠加干扰抠图。
     *
     * @param slidingOriginalImage 滑块原始底图
     * @param slidingBlockingBase64 滑块编码数据
     * @param slidingOriginalWidth 底图宽度
     * @param slidingBlockingWidth 滑块宽度
     * @param x 横坐标
     */
    private void extracted(final BufferedImage slidingOriginalImage, final String slidingBlockingBase64,
                           final int slidingOriginalWidth, final int slidingBlockingWidth, final int x) {
        int interference = properties.getBlockPuzzle().getInterference();
        if (interference > 0) {
            int position;
            if (slidingOriginalWidth - x - 5 > slidingBlockingWidth * 2) {
                // 在原扣图右边插入干扰图
                position = RandomUtils.getRandomInt(x + slidingBlockingWidth + 5, slidingOriginalWidth - slidingBlockingWidth);
            } else {
                // 在原扣图左边插入干扰图
                position = RandomUtils.getRandomInt(100, x - slidingBlockingWidth - 5);
            }
            interferenceByTemplate(slidingOriginalImage,
                    Objects.requireNonNull(CaptchaImageUtil.getBase64StrToImage(slidingBlockingBase64)), position);
        }
        if (interference > 1) {
            String other = images.getSlidingBlockString();
            if (other != null && !slidingBlockingBase64.equals(other)) {
                int randomInt = RandomUtils.getRandomInt(slidingBlockingWidth, 100 - slidingBlockingWidth);
                interferenceByTemplate(slidingOriginalImage,
                        Objects.requireNonNull(CaptchaImageUtil.getBase64StrToImage(other)), randomInt);
            }
        }
    }

    /**
     * 干扰抠图处理。
     *
     * @param slidingOriginalImage 原图
     * @param templateImage 模板图
     * @param x 随机扣取坐标 X
     */
    private static void interferenceByTemplate(BufferedImage slidingOriginalImage, BufferedImage templateImage, int x) {
        int[][] martrix = new int[3][3];
        int[] values = new int[9];

        int xLength = templateImage.getWidth();
        int yLength = templateImage.getHeight();
        for (int i = 0; i < xLength; i++) {
            for (int j = 0; j < yLength; j++) {
                int rgb = templateImage.getRGB(i, j);
                if (rgb < 0) {
                    readPixel(slidingOriginalImage, x + i, j, values);
                    fillMatrix(martrix, values);
                    slidingOriginalImage.setRGB(x + i, j, avgMatrix(martrix));
                }
                if (i == (xLength - 1) || j == (yLength - 1)) {
                    continue;
                }
                int rightRgb = templateImage.getRGB(i + 1, j);
                int downRgb = templateImage.getRGB(i, j + 1);
                // 描边处理：取带像素与无像素的界点，判断是否为临界轮廓点。
                if (case1(rgb, rightRgb) || case2(rgb, rightRgb) || case3(rgb, downRgb) || case4(rgb, downRgb)) {
                    slidingOriginalImage.setRGB(x + i, j, Color.white.getRGB());
                }
            }
        }
    }

    /**
     * 按模板轮廓裁剪拼图块。
     *
     * @param oriImage 原始图像
     * @param templateImage 拼图模板
     * @param newImage 目标图像
     * @param x 横坐标
     */
    private void cutByTemplate(BufferedImage oriImage, BufferedImage templateImage, BufferedImage newImage, int x) {
        int[][] martrix = new int[3][3];
        int[] values = new int[9];

        int xLength = templateImage.getWidth();
        int yLength = templateImage.getHeight();
        for (int i = 0; i < xLength; i++) {
            for (int j = 0; j < yLength; j++) {
                int rgb = templateImage.getRGB(i, j);
                if (rgb < 0) {
                    newImage.setRGB(i, j, oriImage.getRGB(x + i, j));
                    readPixel(oriImage, x + i, j, values);
                    fillMatrix(martrix, values);
                    oriImage.setRGB(x + i, j, avgMatrix(martrix));
                }
                if (i == (xLength - 1) || j == (yLength - 1)) {
                    continue;
                }
                int rightRgb = templateImage.getRGB(i + 1, j);
                int downRgb = templateImage.getRGB(i, j + 1);
                if (case1(rgb, rightRgb) || case2(rgb, rightRgb) || case3(rgb, downRgb) || case4(rgb, downRgb)) {
                    newImage.setRGB(i, j, Color.white.getRGB());
                    oriImage.setRGB(x + i, j, Color.white.getRGB());
                }
            }
        }
    }

    /**
     * 读取指定坐标的图像像素。
     *
     * @param img 输入图片
     * @param x 横坐标
     * @param y 纵坐标
     * @param pixels 像素数组
     */
    private static void readPixel(BufferedImage img, int x, int y, int[] pixels) {
        int xStart = x - 1;
        int yStart = y - 1;
        int current = 0;
        for (int i = xStart; i < 3 + xStart; i++) {
            for (int j = yStart; j < 3 + yStart; j++) {
                int tx = i;
                if (tx < 0) {
                    tx = -tx;
                } else if (tx >= img.getWidth()) {
                    tx = x;
                }
                int ty = j;
                if (ty < 0) {
                    ty = -ty;
                } else if (ty >= img.getHeight()) {
                    ty = y;
                }
                pixels[current++] = img.getRGB(tx, ty);
            }
        }
    }

    /**
     * 填充像素邻域矩阵。
     *
     * @param matrix 像素矩阵
     * @param values 候选值集合
     */
    private static void fillMatrix(int[][] matrix, int[] values) {
        int filled = 0;
        for (int[] x : matrix) {
            for (int j = 0; j < x.length; j++) {
                x[j] = values[filled++];
            }
        }
    }

    /**
     * 计算邻域矩阵的像素平均值。
     *
     * @param matrix 像素矩阵
     * @return 平均像素值
     */
    private static int avgMatrix(int[][] matrix) {
        int r = 0;
        int g = 0;
        int b = 0;
        for (int[] x : matrix) {
            for (int j = 0; j < x.length; j++) {
                if (j == 1) {
                    continue;
                }
                Color c = new Color(x[j]);
                r += c.getRed();
                g += c.getGreen();
                b += c.getBlue();
            }
        }
        return new Color(r / 8, g / 8, b / 8).getRGB();
    }

    public static boolean case1(int rgb, int rightRgb) {
        return rgb >= 0 && rightRgb < 0;
    }

    public static boolean case2(int rgb, int rightRgb) {
        return rgb < 0 && rightRgb >= 0;
    }

    public static boolean case3(int rgb, int downRgb) {
        return rgb >= 0 && downRgb < 0;
    }

    public static boolean case4(int rgb, int downRgb) {
        return rgb < 0 && downRgb >= 0;
    }

    /**
     * 按底图与滑块尺寸生成可移动坐标。
     *
     * @param slidingOriginalWidth 底图宽度
     * @param slidingOriginalHeight 底图高度
     * @param slidingBlockingWidth 滑块宽度
     * @param slidingBlockingHeight 滑块高度
     * @return 滑块目标位置
     */
    private PointVO generateSlidingPoint(int slidingOriginalWidth, int slidingOriginalHeight,
                                         int slidingBlockingWidth, int slidingBlockingHeight) {
        var random = PeachSecureRandom.get();
        int widthDifference = slidingOriginalWidth - slidingBlockingWidth;
        int heightDifference = slidingOriginalHeight - slidingBlockingHeight;
        int x = widthDifference <= 0 ? 5 : random.nextInt(slidingOriginalWidth - slidingBlockingWidth - 100) + 100;
        int y = heightDifference <= 0 ? 5 : random.nextInt(slidingOriginalHeight - slidingBlockingHeight - 100) + 5;
        String key = properties.isEncryptCoordinates() ? AesUtil.getKey() : null;
        return new PointVO(key, x, y);
    }
}
