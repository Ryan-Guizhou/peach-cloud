package com.peach.fileservice.service.impl;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Base64;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;

/**
 * 生成个人头像预览。限制输入体积和解码尺寸，不返回本机文件路径。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/26 00:00
 */
public final class AvatarPreview {

    /**
     * 头像预览图边长（像素）。
     */
    private static final int EDGE = 192;

    /**
     * 允许生成头像预览的源文件字节上限。
     */
    private static final int MAX_BYTES = 5 * 1024 * 1024;

    private AvatarPreview() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 编码头像预览内容。
     *
     * @param input 输入内容
     * @return 预览图编码
     * @throws IOException 读写失败
     */
    static String encode(InputStream input) throws IOException {
        byte[] bytes = input.readNBytes(MAX_BYTES + 1);
        if (bytes.length > MAX_BYTES) {
            throw new IOException("Avatar exceeds size limit");
        }
        try (MemoryCacheImageInputStream image = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(image);
            if (!readers.hasNext()) {
                throw new IOException("Invalid avatar");
            }
            ImageReader reader = readers.next();
            try {
                if (!"png".equalsIgnoreCase(reader.getFormatName()) && !"jpeg".equalsIgnoreCase(reader.getFormatName())) {
                    throw new IOException("Unsupported avatar type");
                }
                reader.setInput(image, true, true);
                int longest = Math.max(reader.getWidth(0), reader.getHeight(0));
                if (longest > 16384) {
                    throw new IOException("Avatar dimensions exceed limit");
                }
                int step = (longest + EDGE - 1) / EDGE;
                ImageReadParam params = reader.getDefaultReadParam();
                params.setSourceSubsampling(step, step, 0, 0);
                BufferedImage preview = reader.read(0, params);
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                ImageIO.write(preview, "png", output);
                return "data:image/png;base64," + Base64.getEncoder().encodeToString(output.toByteArray());
            } finally {
                reader.dispose();
            }
        }
    }
}
