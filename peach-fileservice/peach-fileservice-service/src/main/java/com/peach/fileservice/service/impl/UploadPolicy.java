package com.peach.fileservice.service.impl;

import org.springframework.web.multipart.MultipartFile;

/**
 * 整文件上传的资源限制，分片上传按会话单独校验。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/26 18:30
 */
final class UploadPolicy {

    private static final long MAX_BYTES = 20L * 1024 * 1024;

    private UploadPolicy() {
    }

    static void check(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("validation.file.size");
        }
        checkName(file.getOriginalFilename());
    }

    static void checkName(String name) {
        if (name != null && (name.length() > 255 || name.contains("/") || name.indexOf(92) >= 0
                || name.equals(".") || name.equals("..") || name.chars().anyMatch(Character::isISOControl))) {
            throw new IllegalArgumentException("validation.file.name");
        }
    }
}
