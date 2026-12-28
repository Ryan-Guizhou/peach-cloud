package com.peach.request;

import com.peach.content.UploadContent;
import com.peach.exception.StorageException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 存储请求ValidationTest。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */

class StorageRequestValidationTest {

    /**
     * 验证拒绝空白对象键。
     */
    @Test
    void shouldRejectBlankObjectKey() {
        assertThrows(StorageException.class, () -> buildDownloadWithBlankKey());
        assertThrows(StorageException.class, () -> buildHeadWithEmptyKey());
        assertThrows(StorageException.class, () -> buildUploadWithNullKey());
    }

    @Test
    void shouldRejectMissingUploadContent() {
        assertThrows(StorageException.class, () -> buildUploadWithoutContent());
    }

    @Test
    void shouldRejectNonPositiveExpireSeconds() {
        assertThrows(StorageException.class, () -> buildPresignedWithZeroExpire());
    }

    @Test
    void shouldRejectInvalidListRequest() {
        assertThrows(StorageException.class, () -> buildListWithZeroMaxKeys());
        assertThrows(StorageException.class, () -> buildListWithBlankDelimiter());
    }

    private static void buildDownloadWithBlankKey() {
        DownloadObjectRequest.builder().objectKey(" ").build();
    }

    private static void buildHeadWithEmptyKey() {
        HeadObjectRequest.builder().objectKey("").build();
    }

    /**
     * 构造缺少对象键的上传请求。
     */
    private static void buildUploadWithNullKey() {
        UploadObjectRequest.builder()
                .objectKey(null)
                .content(UploadContent.of("demo"))
                .build();
    }

    /**
     * 构造缺少内容的上传请求。
     */
    private static void buildUploadWithoutContent() {
        UploadObjectRequest.builder()
                .objectKey("docs/a.txt")
                .build();
    }

    /**
     * 构造有效期为零的签名请求。
     */
    private static void buildPresignedWithZeroExpire() {
        PresignedUrlRequest.builder()
                .objectKey("docs/a.txt")
                .expireSeconds(0)
                .build();
    }

    private static void buildListWithZeroMaxKeys() {
        ListObjectsRequest.builder().maxKeys(0).build();
    }

    private static void buildListWithBlankDelimiter() {
        ListObjectsRequest.builder().delimiter(" ").build();
    }
}
