package com.peach.storage;

import com.peach.enums.StorageType;
import com.peach.request.DeleteObjectRequest;
import com.peach.request.DownloadObjectRequest;
import com.peach.request.UploadObjectRequest;
import com.peach.response.DeleteResult;
import com.peach.response.UploadResult;
import com.peach.storage.spi.StorageProvider;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 存储ProviderRegistryTest。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */

class StorageProviderRegistryTest {

    @Test
    void shouldRejectDuplicateProviderNames() {
        assertThrows(RuntimeException.class, StorageProviderRegistryTest::createDuplicateProviders);
    }

    /**
     * 创建重名的存储提供者。
     */
    private static void createDuplicateProviders() {
        new StorageProviderRegistry(Arrays.asList(
                new TestProvider("primary"),
                new TestProvider("primary")
        ));
    }

    /**
     * 验证销毁注册表时关闭底层实例。
     */
    @Test
    void shouldCloseProvidersOnDestroy() throws Exception {
        TestProvider provider = new TestProvider("primary");
        StorageProviderRegistry registry = new StorageProviderRegistry(List.of(provider));

        assertFalse(provider.closed.get());
        registry.destroy();
        assertTrue(provider.closed.get());
    }

    /**
     * Test提供者。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/20 16:58
     */

    private static class TestProvider implements StorageProvider {

        private final String name;
        private final AtomicBoolean closed = new AtomicBoolean(false);

        private TestProvider(String name) {
            this.name = name;
        }

        @Override
        public String bucketName() {
            return "bucket";
        }

        @Override
        public StorageType storageType() {
            return StorageType.LOCAL;
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public boolean exists(String objectKey) {
            return false;
        }

        @Override
        public boolean exists(String bucketName, String objectKey) {
            return false;
        }

        @Override
        public UploadResult upload(UploadObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        @Override
        public InputStream download(DownloadObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        @Override
        public DeleteResult delete(DeleteObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        @Override
        public String generatePresignedUrl(String objectKey, long expireSeconds) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void close() {
            closed.set(true);
        }
    }
}
