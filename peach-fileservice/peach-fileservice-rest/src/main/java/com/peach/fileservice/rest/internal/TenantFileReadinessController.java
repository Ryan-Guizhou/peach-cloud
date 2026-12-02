package com.peach.fileservice.rest.internal;

import com.peach.common.response.Response;
import com.peach.common.exception.BusinessException;
import com.peach.config.StorageProperties;
import com.peach.fileservice.config.FileDomainProperties;
import com.peach.manager.CloudStorageManagerService;
import com.peach.satoken.internal.TrustedServiceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 租户开通前核验文件模块实际配置及存储连通性，不返回存储凭证。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@RestController
@RequiredArgsConstructor
public class TenantFileReadinessController {

    private final FileDomainProperties properties;

    private final StorageProperties storageProperties;

    private final CloudStorageManagerService storage;

    /**
     * 校验租户检查授权并检测默认存储供应商是否可用。
     * @param tenantId 待检查租户标识
     * @return 就绪检查结果
     */
    @PostMapping("/file/internal/tenant/check")
    public Response check(@RequestParam String tenantId) {
        TrustedServiceContext.requireAction("tenant.check", tenantId);
        String name = properties.getDefaultProvider();
        var provider = storageProperties.getProviders().get(name);
        if (provider == null || !storage.testConnection(provider)) {
            throw new BusinessException("Required tenant storage is not configured or available");
        }
        return Response.success();
    }
}
