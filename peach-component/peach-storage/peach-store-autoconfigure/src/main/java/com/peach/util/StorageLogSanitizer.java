package com.peach.util;

import com.peach.common.util.desensitize.DesensitizeUtil;
import com.peach.config.StorageProperties;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * StorageLogSanitizer相关类。
 * 用于输出 provider 配置摘要时隐藏 endpoint、domain、rootPath 等敏感信息。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
public final class StorageLogSanitizer {

    private StorageLogSanitizer() {
    }

    /**
     * 生成不包含连接凭证的实例摘要。
     *
     * @param provider 服务提供者
     * @return 实例诊断摘要
     */
    public static String providerSummary(StorageProperties.StorageProvider provider) {
        if (provider == null) {
            return "StorageProviderConfig{null}";
        }
        return "StorageProviderConfig{"
                + "name='" + safe(provider.getName()) + '\''
                + ", type=" + provider.getType()
                + ", bucketName='" + safe(provider.getBucketName()) + '\''
                + ", prefix='" + safe(provider.getPrefix()) + '\''
                + ", endpoint='" + DesensitizeUtil.maskEndpoint(provider.getEndpoint()) + '\''
                + ", region='" + safe(provider.getRegion()) + '\''
                + ", rootPath='" + DesensitizeUtil.maskStoragePath(provider.getRootPath()) + '\''
                + ", domain='" + DesensitizeUtil.maskEndpoint(provider.getDomain()) + '\''
                + ", pathStyleAccess=" + provider.isPathStyleAccess()
                + ", publicRead=" + provider.isPublicRead()
                + ", extraPropertiesKeys=" + mapKeys(provider.getExtraProperties())
                + '}';
    }

    /**
     * 提取可记录的存储提供者名称。
     *
     * @param providers 可用提供者
     * @return 提供者名称文本
     */
    public static String providerNames(Map<String, ?> providers) {
        if (providers == null || providers.isEmpty()) {
            return "[]";
        }
        return new ArrayList<String>(providers.keySet()).toString();
    }

    /**
     * 整理提供者名称供诊断使用。
     *
     * @param providerNames 实例名称集合
     * @return 名称列表文本
     */
    public static String providerNames(Iterable<String> providerNames) {
        if (providerNames == null) {
            return "[]";
        }
        List<String> names = new ArrayList<String>();
        for (String providerName : providerNames) {
            names.add(providerName);
        }
        return names.toString();
    }

    private static String safe(String value) {
        return value == null ? null : value.trim();
    }

    /**
     * 提取映射键名以避免输出配置值。
     *
     * @param map 属性映射
     * @return 可展示的键名
     */
    private static String mapKeys(Map<String, String> map) {
        if (map == null || map.isEmpty()) {
            return "[]";
        }
        return new ArrayList<String>(map.keySet()).toString();
    }
}
