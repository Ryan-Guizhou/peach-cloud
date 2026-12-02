package com.peach.fileservice.openfeign.fallback;

import com.peach.common.constant.ServiceContextConstant;
import com.peach.common.response.Response;
import com.peach.fileservice.openfeign.FileFeignClient;
import com.peach.openfeign.support.PeachFeignFallbackSupport;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文件服务Feign降级工厂。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/2/1 15:00
 * @Description 文件服务Feign降级工厂
 */
public class FileFeignClientFallbackFactory implements FallbackFactory<FileFeignClient> {

    private final PeachFeignFallbackSupport fallbackSupport;

    public FileFeignClientFallbackFactory(PeachFeignFallbackSupport fallbackSupport) {
        this.fallbackSupport = fallbackSupport;
    }

    @Override
    public FileFeignClient create(Throwable cause) {
        return new FallbackFileFeignClient(fallbackSupport, cause);
    }

    /**
     * Fallback文件Feign客户端。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/20 16:58
     */

    private static final class FallbackFileFeignClient implements FileFeignClient {

        private final PeachFeignFallbackSupport fallbackSupport;
        private final Throwable cause;

        private FallbackFileFeignClient(PeachFeignFallbackSupport fallbackSupport, Throwable cause) {
            this.fallbackSupport = fallbackSupport;
            this.cause = cause;
        }

        @Override
        public Response uploadIdentityAvatar(MultipartFile file) {
            return fallbackSupport.fail(ServiceContextConstant.FILE_SERVICE_CONTEXT, "uploadIdentityAvatar", cause);
        }

        @Override
        public Response getIdentityAvatarUrl(String id) {
            return fallbackSupport.fail(ServiceContextConstant.FILE_SERVICE_CONTEXT, "getIdentityAvatarUrl", cause);
        }

        @Override
        public Response deleteIdentityAvatar(String id) {
            return fallbackSupport.fail(ServiceContextConstant.FILE_SERVICE_CONTEXT, "deleteIdentityAvatar", cause);
        }

        @Override
        public Response cleanupIdentityAvatar(String id, String userId, String action, String ownerId) {
            return fallbackSupport.fail(ServiceContextConstant.FILE_SERVICE_CONTEXT, "cleanupIdentityAvatar", cause);
        }

        @Override
        public Response upload(MultipartFile file, String bizType, String bizId, String bizTag, String displayName,
                               String contentType, String remark, String storageProvider) {
            return fallbackSupport.fail(ServiceContextConstant.FILE_SERVICE_CONTEXT, "upload", cause);
        }

        @Override
        public Response sha256(MultipartFile file) {
            return fallbackSupport.fail(ServiceContextConstant.FILE_SERVICE_CONTEXT, "sha256", cause);
        }

        @Override
        public Response detail(String fileId) {
            return fallbackSupport.fail(ServiceContextConstant.FILE_SERVICE_CONTEXT, "detail", cause);
        }

        @Override
        public Response getUrl(String fileId) {
            return fallbackSupport.fail(ServiceContextConstant.FILE_SERVICE_CONTEXT, "getUrl", cause);
        }

        @Override
        public Response delete(String fileId) {
            return fallbackSupport.fail(ServiceContextConstant.FILE_SERVICE_CONTEXT, "delete", cause);
        }
    }
}
