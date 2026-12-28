package com.peach.gateway.core.ratelimit.config;

import com.peach.gateway.core.ratelimit.model.RateLimitAlgorithm;
import com.peach.gateway.core.ratelimit.model.RateLimitScope;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 网关多算法限流配置。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/5 00:00
 */
@Data
@ConfigurationProperties(prefix = "peach.gateway.rate-limit")
public class GatewayRateLimitProperties {

    /**
     * 是否启用限流引擎。
     */
    private boolean enabled;

    /**
     * Redis 或限流执行器不可用时的处理策略。
     */
    private FailureMode failureMode = FailureMode.FAIL_CLOSED;

    /**
     * 允许转发客户端地址的可信代理 CIDR。
     */
    private List<String> trustedProxies = new ArrayList<>();

    /**
     * 绕过全部限流规则的 IP 白名单。
     */
    private List<String> allowlistIps = new ArrayList<>();

    /**
     * 命中后直接拒绝请求的 IP 黑名单。
     */
    private List<String> denylistIps = new ArrayList<>();

    /**
     * 同时生效的最大规则数。
     */
    private int maxRules = 500;

    /**
     * 单个请求最多执行的配额规则数。
     * 超出后不再继续访问 Redis，并按 failure-mode 处理，避免宽泛规则把一次请求放大成数百次 Lua 调用。
     */
    private int maxMatchedRulesPerRequest = 32;

    /**
     * 限流规则。
     */
    private List<RuleProperties> rules = new ArrayList<>();

    /**
     * Lua 脚本来源与加载配置。
     */
    private ScriptProperties scripts = new ScriptProperties();

    /**
     * 决定限流依赖异常时放行还是拒绝请求。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/11/5 17:49
     */
    public enum FailureMode {
        FAIL_OPEN,
        FAIL_CLOSED
    }

    /**
     * 描述单条限流规则的匹配范围和流量约束。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/11/5 17:49
     */
    @Data
    public static class RuleProperties {

        private String id;

        private boolean enabled = true;

        private RateLimitScope scope;

        private RateLimitAlgorithm algorithm = RateLimitAlgorithm.TOKEN_BUCKET;

        /**
         * 数值越小，规则越先执行。
         */
        private int priority = 100;

        private List<String> methods = new ArrayList<>();

        private List<String> paths = new ArrayList<>();

        private List<String> routeIds = new ArrayList<>();

        /**
         * 固定窗口和滑动窗口的窗口请求数上限。
         */
        private int limit = 100;

        /**
         * 固定窗口和滑动窗口的时间窗口。
         */
        private Duration window = Duration.ofSeconds(1);

        /**
         * 令牌桶和 GCRA 的请求生成速率，单位：次/秒。
         */
        private double replenishRate = 100D;

        /**
         * 令牌桶、漏桶和 GCRA 的容量。
         */
        private int burstCapacity = 100;

        /**
         * 漏桶的泄漏速率，单位：次/秒。
         */
        private double leakRate = 100D;

        /**
         * 单次请求消耗的额度。
         */
        private int cost = 1;
    }

    /**
     * 指定限流脚本来源及其加载参数。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/11/5 17:49
     */
    @Data
    public static class ScriptProperties {

        /**
         * OSS 脚本目录地址；配置后优先从该地址读取各算法脚本。
         */
        private String remoteBaseUrl;

        /**
         * 单个算法的独立远程 URL，可用于 OSS 预签名 URL。
         */
        private Map<String, String> remoteUrls = new LinkedHashMap<>();

        /**
         * 未配置远程地址时使用的本地 classpath 目录。
         */
        private String localLocation = "classpath:/ratelimit/lua/";

        /**
         * 远程脚本必须提供 SHA-256 校验值。
         */
        private boolean requireRemoteChecksum = true;

        /**
         * 生产环境默认只允许 HTTPS 远程脚本地址。
         */
        private boolean requireHttps = true;

        /**
         * 允许访问的远程脚本主机名，必须精确匹配，不支持通配符。
         */
        private List<String> allowedRemoteHosts = new ArrayList<>();

        /**
         * 显式授权访问的内部/特殊地址 CIDR；仅对匹配的解析地址放宽私网限制。
         */
        private List<String> allowedRemoteCidrs = new ArrayList<>();

        /**
         * 允许连接的远程端口，默认仅 HTTPS 443。
         */
        private List<Integer> allowedRemotePorts = new ArrayList<>(List.of(443));

        private Duration connectTimeout = Duration.ofSeconds(2);

        private Duration readTimeout = Duration.ofSeconds(5);

        private int maxScriptBytes = 65536;

        /**
         * SHA-256 校验值，Key 支持算法枚举名或 kebab-case 名称。
         */
        private Map<String, String> expectedSha256 = new LinkedHashMap<>();


    }
}
