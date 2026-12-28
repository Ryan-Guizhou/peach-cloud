package com.peach.common.security;

import lombok.Data;
import java.util.List;

/**
 * 网关与配置服务共享的 IP 策略发布协议。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:34
 */
@Data
public class IpWhitelistPolicy {
    /**
     * 完整白名单策略快照的Redis键。
     */
    public static final String REDIS_KEY = "peach:gateway:ip-whitelist:snapshot";
    private long revision;
    private boolean enabled;
    private List<String> networks;
}
