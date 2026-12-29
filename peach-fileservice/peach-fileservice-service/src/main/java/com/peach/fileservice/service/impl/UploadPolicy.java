package com.peach.fileservice.service.impl;

import org.springframework.web.multipart.MultipartFile;
import com.peach.common.constant.ValidationMessageKey;

/**
 * 整文件上传的资源限制，分片上传按会话单独校验。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/26 18:30
 */
public final class UploadPolicy {

    /**
     * 上传策略允许的最大文件字节数。
     */
    private static final long MAX_BYTES = 20L * 1024 * 1024;

    private UploadPolicy() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 检查上传内容是否符合文件策略。
     *
     * @param file 源文件
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    static void check(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException(ValidationMessageKey.FILE_SIZE);
        }
        checkName(file.getOriginalFilename());
    }

    /**
     * 检查上传文件名是否可接受。
     *
     * @param name 配置名称
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    static void checkName(String name) {
        if (name != null && (name.length() > 255 || name.contains("/") || name.indexOf(92) >= 0
                || name.equals(".") || name.equals("..") || name.chars().anyMatch(Character::isISOControl))) {
            throw new IllegalArgumentException(ValidationMessageKey.FILE_NAME);
        }
    }
}
