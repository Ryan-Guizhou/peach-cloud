package com.peach.captcha.util;


import com.alibaba.fastjson.JSON;
import com.peach.captcha.constant.CaptchaEnum;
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
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


/**
 * 验证码Image工具类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/30 17:39
 */
@Slf4j
public final class CaptchaImageUtil {

    /**
     * 默认加载的验证图片数量。
     */
    private static final Integer DEFAULT_IMAGE_COUNT = 6;

    /**
     * 图片资源文件的后缀约定。
     */
    private static final String IMAGES_SUFFIX = ".png";

    /**
     * 图片资源路径分隔符。
     */
    private static final String PATH_SEPARATOR = "/";

    private CaptchaImageUtil() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 旋转底图
     */
    private static final Map<String, String> ROTATE_ORIGINAL_CACHE_MAP = new ConcurrentHashMap<>();

    /**
     * 旋转块
     */
    private static final Map<String, String> ROTATE_BLOCK_CACHE_MAP = new ConcurrentHashMap<>();

    /**
     * 滑块底图
     */
    private static final Map<String, String> SLIDING_ORIGINAL_CACHE_MAP = new ConcurrentHashMap<>();

    /**
     * 滑块
     */
    private static final Map<String, String> SLIDING_BLOCK_CACHE_MAP = new ConcurrentHashMap<>();

    /**
     * 点选文字
     */
    private static final Map<String, String> PIC_CLICK_CACHE_MAP = new ConcurrentHashMap<>();


    /**
     * 图片文件名缓存
     */
    private static final Map<String, String[]> FILE_NAME_MAP = new ConcurrentHashMap<>();


    /**
     * 初始化图片缓存 / Initialize image cache
     *
     * @param captchaOriginalPathJigsaw 滑块底图和滑块路径 / Sliding block original and sliding block path
     * @param captchaOriginalPathClick 点选文字路径 / Click-to-select text path
     * @param captchaOriginalPathRotate 旋转底图和旋转块路径 / Rotate original and rotate block path
     * @throws IOException
     */
    public static void initCaptchaImage(String captchaOriginalPathJigsaw, String captchaOriginalPathClick, String captchaOriginalPathRotate) {

        // 滑块底图和滑块
        if (StringUtil.isNotBlank(captchaOriginalPathJigsaw)){
            SLIDING_ORIGINAL_CACHE_MAP.putAll(getCustomImagesFile(captchaOriginalPathJigsaw + "/original"));
            SLIDING_BLOCK_CACHE_MAP.putAll(getCustomImagesFile(captchaOriginalPathJigsaw + "/slidingBlock"));
        }else {
            SLIDING_ORIGINAL_CACHE_MAP.putAll(getResourcesImagesFile("defaultImages/sliding/original"));
            SLIDING_BLOCK_CACHE_MAP.putAll(getResourcesImagesFile("defaultImages/sliding/slidingBlock"));
        }

        // 旋转底图和旋转块
        if (StringUtil.isNotBlank(captchaOriginalPathRotate)){
            ROTATE_ORIGINAL_CACHE_MAP.putAll(getCustomImagesFile(captchaOriginalPathRotate + "/original"));
            ROTATE_BLOCK_CACHE_MAP.putAll(getCustomImagesFile(captchaOriginalPathRotate + "/slidingBlock"));
        }else {
            ROTATE_ORIGINAL_CACHE_MAP.putAll(getResourcesImagesFile("defaultImages/rotate/original"));
            // 默认旋转校验直接旋转完整底图，不依赖独立旋转块；自定义目录仍兼容旋转块。
        }

        if (StringUtil.isNotBlank(captchaOriginalPathClick)){
            PIC_CLICK_CACHE_MAP.putAll(getCustomImagesFile(captchaOriginalPathClick));
        }else {
            PIC_CLICK_CACHE_MAP.putAll(getResourcesImagesFile("defaultImages/pic-click"));
        }

        FILE_NAME_MAP.put(CaptchaEnum.CaptchaCacheKeyEnum.SLIDING_ORIGINAL.getCode(), SLIDING_ORIGINAL_CACHE_MAP.keySet().toArray(new String[0]));
        FILE_NAME_MAP.put(CaptchaEnum.CaptchaCacheKeyEnum.SLIDING_BLOCK.getCode(), SLIDING_BLOCK_CACHE_MAP.keySet().toArray(new String[0]));
        FILE_NAME_MAP.put(CaptchaEnum.CaptchaCacheKeyEnum.ROTATE_ORIGINAL.getCode(), ROTATE_ORIGINAL_CACHE_MAP.keySet().toArray(new String[0]));
        FILE_NAME_MAP.put(CaptchaEnum.CaptchaCacheKeyEnum.ROTATE_BLOCK.getCode(), ROTATE_BLOCK_CACHE_MAP.keySet().toArray(new String[0]));
        FILE_NAME_MAP.put(CaptchaEnum.CaptchaCacheKeyEnum.PIC_CLICK.getCode(), PIC_CLICK_CACHE_MAP.keySet().toArray(new String[0]));

        log.info("CaptchaImageUtil initCaptcha success, FILE_NAME_MAP: {}", JSON.toJSONString(FILE_NAME_MAP));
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
                : getResourcesImagesFile("defaultImages/sliding/original");
        Map<String, String> slidingBlock = StringUtil.isNotBlank(jigsaw)
                ? getCustomImagesFile(jigsaw + "/slidingBlock")
                : getResourcesImagesFile("defaultImages/sliding/slidingBlock");
        Map<String, String> rotateOriginal = StringUtil.isNotBlank(rotate)
                ? getCustomImagesFile(rotate + "/original")
                : getResourcesImagesFile("defaultImages/rotate/original");
        Map<String, String> rotateBlock = StringUtil.isNotBlank(rotate)
                ? getCustomImagesFile(rotate + "/slidingBlock")
                : Map.of();
        Map<String, String> picClick = StringUtil.isNotBlank(click)
                ? getCustomImagesFile(click)
                : getResourcesImagesFile("defaultImages/pic-click");
        return new ImageSet(slidingOriginal, slidingBlock, rotateOriginal, rotateBlock, picClick);
    }

    /**
     * 每个 CaptchaService 独享的不可变图片资源快照；不会受到其他上下文重新初始化影响。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/1/21 19:13
     */
    public static final class ImageSet {
        private final Map<String, String> slidingOriginal;
        private final Map<String, String> slidingBlock;
        private final Map<String, String> rotateOriginal;
        private final Map<String, String> rotateBlock;
        private final Map<String, String> picClick;

        /**
         * 将不同验证方式的图片组织为独立快照。
         *
         * @param slidingOriginal 拼图底图资源
         * @param slidingBlock 滑块资源
         * @param rotateOriginal 旋转底图资源
         * @param rotateBlock 旋转块资源
         * @param picClick 点选图片资源
         */
        private ImageSet(Map<String, String> slidingOriginal, Map<String, String> slidingBlock,
                         Map<String, String> rotateOriginal, Map<String, String> rotateBlock,
                         Map<String, String> picClick) {
            this.slidingOriginal = Map.copyOf(slidingOriginal);
            this.slidingBlock = Map.copyOf(slidingBlock);
            this.rotateOriginal = Map.copyOf(rotateOriginal);
            this.rotateBlock = Map.copyOf(rotateBlock);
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

        public String getRotateBlockString() {
            return sample(rotateBlock);
        }

        public BufferedImage getSlidingBlockImage() {
            return image(slidingBlock);
        }

        public BufferedImage getRotateBlockImage() {
            return image(rotateBlock);
        }

        private static BufferedImage image(Map<String, String> values) {
            String value = sample(values);
            return value == null ? null : CaptchaImageUtil.getBase64StrToImage(value);
        }

        /**
         * 从可用图片中抽取样本。
         *
         * @param values 候选值集合
         * @return 抽取的图片内容
         */
        private static String sample(Map<String, String> values) {
            if (values.isEmpty()) {
                return null;
            }
            return new ArrayList<>(values.values()).get(RandomUtils.getRandomInt(0, values.size()));
        }
    }

    /**
     * 获取resource图片资源文件 / Retrieve image resource files
     *
     * @param path 图片资源路径 / Image resource path
     * @return Map<String,String> 图片资源文件映射 / Image resource file map
     */
    private static Map<String,String> getResourcesImagesFile(String path){
        Map<String,String> imagesMap = HashMap.newHashMap(64);
        if (StringUtil.isBlank(path)){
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
                byte[] bytes = FileCopyUtil.copyToByteArray(resourceAsStream);
                if (bytes.length == 0) {
                    log.warn("Captcha default image is empty: {}", completePath);
                    continue;
                }
                imagesMap.put(fileName, Base64Util.encodeToString(bytes));
            } catch (IOException e) {
                log.error("Error copying resource to byte array: {}", completePath, e);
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
     * @return 资源输入流
     */
    private static InputStream openClasspathResource(ClassLoader classLoader, String completePath) {
        InputStream stream = classLoader.getResourceAsStream(completePath);
        if (stream != null) {
            return stream;
        }
        return CaptchaImageUtil.class.getResourceAsStream("/" + completePath);
    }

    /**
     * 获取自定义图片资源文件 / Retrieve custom image resource files
     *
     * @param customPath 自定义图片资源路径 / Custom image resource path
     * @return Map<String,String> 自定义图片资源文件映射 / Custom image resource file map
     */
    private static Map<String,String> getCustomImagesFile(String customPath){
        Map<String,String> imagesMap = HashMap.newHashMap(64);
        if (StringUtil.isBlank(customPath)){
            return imagesMap;
        }
        Path dir = Path.of(customPath);
        if (!Files.isDirectory(dir)) {
            return imagesMap;
        }
        try (var paths = Files.list(dir)) {
            // 单上下文最多读取 32 张外部图片，每张不超过 2 MiB；禁止通过符号链接读取。
            paths.filter(item -> Files.isRegularFile(item, LinkOption.NOFOLLOW_LINKS))
                    .sorted().limit(32).forEach(item -> {
                try {
                    if (Files.size(item) > 2L * 1024 * 1024) {
                        log.warn("Skip oversized captcha image: {}", item.getFileName());
                        return;
                    }
                    byte[] bytes = Files.readAllBytes(item);
                    String encodeValue = Base64Util.encodeToString(bytes);
                    imagesMap.put(item.getFileName().toString(), encodeValue);
                } catch (IOException e) {
                    log.error("Error copying resource to byte array: {}", item.getFileName(), e);
                }
            });
        } catch (IOException e) {
            log.error("Error listing custom image directory: {}", customPath, e);
        }
        return imagesMap;
    }


    /**
     * 将图片对象转换为base64字符串 / Convert image object to base64 string
     *
     * @param templateImage 图片对象 / Image object
     * @return String base64字符串 / Base64 string
     */
    public static String getImageToBase64Str(BufferedImage templateImage) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()){
            ImageIO.write(templateImage, "png", baos);
            byte[] bytes = baos.toByteArray();
            return Base64Util.encodeToString(bytes);
        } catch (IOException e) {
            log.error("Failed to encode captcha image", e);
            throw new RuntimeException(e);
        }
    }

    /**
     * 将base64字符串转换为图片 / Convert base64 string to image
     *
     * @param base64String base64字符串 / Base64 string
     * @return BufferedImage 图片对象 / Image object
     */
    public static BufferedImage getBase64StrToImage(String base64String) {
        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(Base64Util.decodeFromString(base64String))){
            return ImageIO.read(inputStream);
        } catch (IOException e) {
            log.error("Failed to decode captcha image", e);
            throw new RuntimeException(e);
        }
    }

    /**
     * 获取图片点击验证码图片 / Get image click verification code image
     *
     * @return BufferedImage 图片对象 / Image object
     */
    public static BufferedImage getPicClickImage() {
        return getBufferedImage(CaptchaEnum.CaptchaCacheKeyEnum.PIC_CLICK,PIC_CLICK_CACHE_MAP);
    }

    /**
     * 获取滑动验证码图片 / Get sliding verification code image
     *
     * @return BufferedImage 图片对象 / Image object
     */
    public static BufferedImage getSlidingImage() {
        return getBufferedImage(CaptchaEnum.CaptchaCacheKeyEnum.SLIDING_ORIGINAL,SLIDING_ORIGINAL_CACHE_MAP);
    }

    /**
     * 获取滑动验证码图片 / Get sliding verification code image
     *
     * @return BufferedImage 图片对象 / Image object
     */
    public static BufferedImage getSlidingBlockImage() {
        return getBufferedImage(CaptchaEnum.CaptchaCacheKeyEnum.SLIDING_BLOCK,SLIDING_BLOCK_CACHE_MAP);
    }

    /**
     * 获取旋转验证码图片 / Get rotation verification code image
     *
     * @return BufferedImage 图片对象 / Image object
     */
    public static BufferedImage getRotateImage() {
        return getBufferedImage(CaptchaEnum.CaptchaCacheKeyEnum.ROTATE_ORIGINAL,ROTATE_ORIGINAL_CACHE_MAP);
    }

    /**
     * 获取旋转验证码图片 / Get rotation verification code image
     *
     * @return BufferedImage 图片对象 / Image object
     */
    public static BufferedImage getRotateBlockImage() {
        return getBufferedImage(CaptchaEnum.CaptchaCacheKeyEnum.ROTATE_BLOCK,ROTATE_BLOCK_CACHE_MAP);
    }

    /**
     * 获取图片对象 / Get image object
     *
     * @param cacheKey 验证码缓存枚举 / Captcha cache enum
     * @param cacheMap 验证码缓存映射 / Captcha cache map
     * @return BufferedImage 图片对象 / Image object
     */
    private static BufferedImage getBufferedImage(CaptchaEnum.CaptchaCacheKeyEnum cacheKey, Map<String, String> cacheMap) {
        String[] strings = FILE_NAME_MAP.get(cacheKey.getCode());
        if (null == strings || strings.length == 0) {
            return null;
        }
        Integer randomInt = RandomUtils.getRandomInt(0, strings.length);
        String base64Encode = cacheMap.get(strings[randomInt]);
        return getBase64StrToImage(base64Encode);
    }

    /**
     * 获取滑动验证码图片名称 / Get sliding verification code image name
     *
     * @return String 图片名称 / Image name
     */
    public static String getSlidingBlockString() {
        String[] strings = FILE_NAME_MAP.get(CaptchaEnum.CaptchaCacheKeyEnum.SLIDING_BLOCK.getCode());
        if (null == strings || strings.length == 0) {
            return null;
        }
        Integer randomInt = RandomUtils.getRandomInt(0, strings.length);
        return SLIDING_BLOCK_CACHE_MAP.get(strings[randomInt]);
    }

    /**
     * 获取旋转验证码图片名称 / Get rotation verification code image name
     *
     * @return String 图片名称 / Image name
     */
    public static String getRotateBlockString() {
        String[] strings = FILE_NAME_MAP.get(CaptchaEnum.CaptchaCacheKeyEnum.ROTATE_BLOCK.getCode());
        if (null == strings || strings.length == 0) {
            return null;
        }
        Integer randomInt = RandomUtils.getRandomInt(0, strings.length);
        return ROTATE_BLOCK_CACHE_MAP.get(strings[randomInt]);
    }

}
