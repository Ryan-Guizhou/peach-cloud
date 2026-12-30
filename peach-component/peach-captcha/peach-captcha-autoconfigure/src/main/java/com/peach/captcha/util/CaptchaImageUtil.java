package com.peach.captcha.util;

import com.peach.common.util.Base64Util;
import com.peach.common.util.StringUtil;
import lombok.extern.slf4j.Slf4j;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 验证码图片资源的加载、抽样与编解码。
 *
 * 图片集合按应用上下文隔离：{@link #loadImages} 每次都返回独立快照，
 * 不存在可被其他上下文覆盖的全局资源表。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/30 17:39
 */
@Slf4j
public final class CaptchaImageUtil {

    /**
     * 内置图片按序号命名，最多加载的图片数量。
     */
    private static final int DEFAULT_IMAGE_COUNT = 6;

    /**
     * 图片资源文件的后缀约定。
     */
    private static final String IMAGES_SUFFIX = ".png";

    /**
     * 图片资源路径分隔符。
     */
    private static final String PATH_SEPARATOR = "/";

    /**
     * 自定义目录最多读取的图片数量。
     */
    private static final int CUSTOM_IMAGE_LIMIT = 32;

    /**
     * 单张自定义图片的大小上限（2 MiB）。
     */
    private static final long CUSTOM_IMAGE_MAX_BYTES = 2L * 1024 * 1024;

    /**
     * 内置滑块底图目录。
     */
    private static final String DEFAULT_SLIDING_ORIGINAL = "defaultImages/sliding/original";

    /**
     * 内置滑块模板目录。
     */
    private static final String DEFAULT_SLIDING_BLOCK = "defaultImages/sliding/slidingBlock";

    /**
     * 内置旋转底图目录。
     */
    private static final String DEFAULT_ROTATE_ORIGINAL = "defaultImages/rotate/original";

    /**
     * 内置文字点选底图目录。
     */
    private static final String DEFAULT_PIC_CLICK = "defaultImages/pic-click";

    private CaptchaImageUtil() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 加载一个应用上下文独立的图片集合，既不覆盖也不读取全局旧资源表。
     *
     * @param jigsaw 滑块自定义资源目录
     * @param click 点选自定义资源目录
     * @param rotate 旋转自定义资源目录
     * @return 配置独立且只读的图片快照
     */
    public static ImageSet loadImages(String jigsaw, String click, String rotate) {
        Map<String, String> slidingOriginal = StringUtil.isNotBlank(jigsaw)
                ? getCustomImagesFile(jigsaw + "/original")
                : getResourcesImagesFile(DEFAULT_SLIDING_ORIGINAL);
        Map<String, String> slidingBlock = StringUtil.isNotBlank(jigsaw)
                ? getCustomImagesFile(jigsaw + "/slidingBlock")
                : getResourcesImagesFile(DEFAULT_SLIDING_BLOCK);
        Map<String, String> rotateOriginal = StringUtil.isNotBlank(rotate)
                ? getCustomImagesFile(rotate + "/original")
                : getResourcesImagesFile(DEFAULT_ROTATE_ORIGINAL);
        Map<String, String> picClick = StringUtil.isNotBlank(click)
                ? getCustomImagesFile(click)
                : getResourcesImagesFile(DEFAULT_PIC_CLICK);
        return new ImageSet(slidingOriginal, slidingBlock, rotateOriginal, picClick);
    }

    /**
     * 每个 CaptchaService 独享的不可变图片资源快照，不会受到其他上下文重新初始化影响。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/1/21 19:13
     */
    public static final class ImageSet {

        private final Map<String, String> slidingOriginal;

        private final Map<String, String> slidingBlock;

        private final Map<String, String> rotateOriginal;

        private final Map<String, String> picClick;

        /**
         * 将不同验证方式的图片组织为独立快照。
         *
         * @param slidingOriginal 拼图底图资源
         * @param slidingBlock 滑块资源
         * @param rotateOriginal 旋转底图资源
         * @param picClick 点选图片资源
         */
        private ImageSet(Map<String, String> slidingOriginal, Map<String, String> slidingBlock,
                         Map<String, String> rotateOriginal, Map<String, String> picClick) {
            this.slidingOriginal = Map.copyOf(slidingOriginal);
            this.slidingBlock = Map.copyOf(slidingBlock);
            this.rotateOriginal = Map.copyOf(rotateOriginal);
            this.picClick = Map.copyOf(picClick);
        }

        public BufferedImage getSlidingImage() {
            return image(slidingOriginal);
        }

        public BufferedImage getRotateImage() {
            return image(rotateOriginal);
        }

        public BufferedImage getPicClickImage() {
            return image(picClick);
        }

        public String getSlidingBlockString() {
            return sample(slidingBlock);
        }

        /**
         * 解码随机抽中的图片；资源未配置或内容非法时返回 {@code null}，由调用方拒绝本次挑战。
         *
         * @param values 候选资源
         * @return 图片对象
         */
        private static BufferedImage image(Map<String, String> values) {
            String value = sample(values);
            return value == null ? null : CaptchaImageUtil.getBase64StrToImage(value);
        }

        /**
         * 从可用图片中随机抽取一个。
         *
         * @param values 候选值集合
         * @return 抽取到的图片内容；集合为空时返回 {@code null}
         */
        private static String sample(Map<String, String> values) {
            if (values.isEmpty()) {
                return null;
            }
            List<String> candidates = new ArrayList<>(values.values());
            return candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        }
    }

    /**
     * 读取 classpath 中按序号命名的内置图片。
     *
     * @param path 图片资源路径
     * @return 文件名到 base64 内容的映射
     */
    private static Map<String, String> getResourcesImagesFile(String path) {
        Map<String, String> imagesMap = HashMap.newHashMap(64);
        if (StringUtil.isBlank(path)) {
            return imagesMap;
        }
        ClassLoader classLoader = CaptchaImageUtil.class.getClassLoader();
        for (int imageIndex = DEFAULT_IMAGE_COUNT; imageIndex > 0; imageIndex--) {
            String fileName = imageIndex + IMAGES_SUFFIX;
            String completePath = path + PATH_SEPARATOR + fileName;
            try (InputStream resourceAsStream = openClasspathResource(classLoader, completePath)) {
                if (resourceAsStream == null) {
                    log.warn("Captcha default image not found on classpath: {}", completePath);
                    continue;
                }
                byte[] bytes = resourceAsStream.readAllBytes();
                if (bytes.length == 0) {
                    log.warn("Captcha default image is empty: {}", completePath);
                    continue;
                }
                imagesMap.put(fileName, Base64Util.encodeToString(bytes));
            } catch (IOException e) {
                log.error("Error reading captcha resource: {}", completePath, e);
            }
        }
        if (imagesMap.isEmpty()) {
            log.error("No captcha default images loaded from classpath path: {}", path);
        }
        return imagesMap;
    }

    /**
     * 从类路径打开验证码图片资源。
     *
     * @param classLoader 资源类加载器
     * @param completePath 完整资源路径
     * @return 资源输入流；不存在时返回 {@code null}
     */
    private static InputStream openClasspathResource(ClassLoader classLoader, String completePath) {
        InputStream stream = classLoader.getResourceAsStream(completePath);
        if (stream != null) {
            return stream;
        }
        return CaptchaImageUtil.class.getResourceAsStream("/" + completePath);
    }

    /**
     * 读取外部目录中的验证码图片。
     *
     * 单目录最多读取 {@value #CUSTOM_IMAGE_LIMIT} 张、每张不超过 2 MiB，且不跟随符号链接。
     *
     * @param customPath 自定义图片资源目录
     * @return 文件名到 base64 内容的映射
     */
    private static Map<String, String> getCustomImagesFile(String customPath) {
        Map<String, String> imagesMap = HashMap.newHashMap(64);
        if (StringUtil.isBlank(customPath)) {
            return imagesMap;
        }
        Path dir = Path.of(customPath);
        if (!Files.isDirectory(dir)) {
            log.warn("Captcha custom image directory not found: {}", customPath);
            return imagesMap;
        }
        try (var paths = Files.list(dir)) {
            paths.filter(item -> Files.isRegularFile(item, LinkOption.NOFOLLOW_LINKS))
                    .sorted().limit(CUSTOM_IMAGE_LIMIT).forEach(item -> {
                        try {
                            if (Files.size(item) > CUSTOM_IMAGE_MAX_BYTES) {
                                log.warn("Skip oversized captcha image: {}", item.getFileName());
                                return;
                            }
                            byte[] bytes = Files.readAllBytes(item);
                            imagesMap.put(item.getFileName().toString(), Base64Util.encodeToString(bytes));
                        } catch (IOException e) {
                            log.error("Error reading captcha image: {}", item.getFileName(), e);
                        }
                    });
        } catch (IOException e) {
            log.error("Error listing captcha image directory: {}", customPath, e);
        }
        if (imagesMap.isEmpty()) {
            log.error("No captcha images loaded from custom path: {}", customPath);
        }
        return imagesMap;
    }

    /**
     * 将图片对象转换为 base64 字符串。
     *
     * @param templateImage 图片对象
     * @return base64 字符串
     * @throws IllegalStateException 编码失败
     */
    public static String getImageToBase64Str(BufferedImage templateImage) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ImageIO.write(templateImage, "png", baos);
            return Base64Util.encodeToString(baos.toByteArray());
        } catch (IOException e) {
            log.error("Failed to encode captcha image", e);
            throw new IllegalStateException("Failed to encode captcha image", e);
        }
    }

    /**
     * 将 base64 字符串转换为图片。
     *
     * @param base64String base64 字符串
     * @return 图片对象；内容非法时返回 {@code null}
     */
    public static BufferedImage getBase64StrToImage(String base64String) {
        if (StringUtil.isBlank(base64String)) {
            return null;
        }
        try (ByteArrayInputStream inputStream =
                     new ByteArrayInputStream(Base64Util.decodeFromString(base64String))) {
            return ImageIO.read(inputStream);
        } catch (IOException e) {
            log.error("Failed to decode captcha image", e);
            return null;
        }
    }
}
