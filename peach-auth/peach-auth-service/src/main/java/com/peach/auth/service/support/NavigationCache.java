package com.peach.auth.service.support;

import com.peach.common.constant.PubCommonConst;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Set;

/**
 * 导航展示按功能集合隔离，菜单和路由变更清除整个定义目录。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 12:00
 */
@Component
@RequiredArgsConstructor
public class NavigationCache {
    private final CacheManager caches;

    public void changed() {
        caches.getCache("navigation").clear();
    }

    public String key(Set<String> functions) {
        try {
            MessageDigest digest = MessageDigest.getInstance(PubCommonConst.DIGEST_SHA256);
            functions.stream().sorted().forEach(code -> digest.update(
                    (code.length() + ":" + code).getBytes(StandardCharsets.UTF_8)));
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Navigation cache digest unavailable", ex);
        }
    }

}
