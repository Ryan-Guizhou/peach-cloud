package com.peach.auth.service.support;

import com.peach.redis.tool.RedisDao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;

/**
 * 用跨节点共享的随机版本隔离导航缓存。版本键过期后重新生成，避免恢复旧版本。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27
 */
@Component
@RequiredArgsConstructor
public class NavigationVersion {
    private static final String REVISION = "peach:auth:navigation:revision";
    private static final Duration LIFETIME = Duration.ofHours(1);
    /** 进程内复用共享版本的窗口，单位纳秒。 */
    private static final long VERSION_REUSE_NANOS = 100_000_000L;
    private final RedisDao redis;
    private volatile String cachedStamp;
    private volatile long cachedAtNanos;

    /** 每次读取共享版本；排序并用长度分隔编码，避免功能组合之间串用。 */
    public String key(Set<String> functions) {
        String stamp = currentStamp();
        if (stamp == null || stamp.isBlank()) {
            throw new IllegalStateException("Navigation cache version unavailable");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            functions.stream().sorted().forEach(code -> digest.update(
                    (code.length() + ":" + code).getBytes(StandardCharsets.UTF_8)));
            return stamp + ":" + HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Navigation cache digest unavailable", ex);
        }
    }

    /** 事务回滚不切换版本，旧查询仅能回填原键。 */
    public void changed() {
        PermissionRefreshSupport.afterCommit(() -> {
            String next = UUID.randomUUID().toString();
            if (!redis.vSet(REVISION, next, LIFETIME)) {
                throw new IllegalStateException("Navigation cache version update failed");
            }
            cachedStamp = next;
            cachedAtNanos = System.nanoTime();
        });
    }

    /** 短窗口内复用刚读到的共享版本，提交后的版本切换立即覆盖本地值。 */
    private String currentStamp() {
        long now = System.nanoTime();
        String local = cachedStamp;
        if (local != null && now - cachedAtNanos < VERSION_REUSE_NANOS) {
            return local;
        }
        Object version = redis.vGet(REVISION);
        if (version == null) {
            String initial = UUID.randomUUID().toString();
            version = redis.vSetIfAbsent(REVISION, initial, LIFETIME) ? initial : redis.vGet(REVISION);
        }
        if (!(version instanceof String stamp) || stamp.isBlank()) {
            return null;
        }
        cachedStamp = stamp;
        cachedAtNanos = now;
        return stamp;
    }
}
