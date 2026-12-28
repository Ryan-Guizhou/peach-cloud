package com.peach.gateway.core.ratelimit.script;

import com.peach.gateway.core.ratelimit.model.RateLimitAlgorithm;
import com.peach.gateway.core.ratelimit.model.RateLimitConfigurationSnapshot;
import com.peach.gateway.core.ratelimit.model.RateLimitScriptConfiguration;
import com.peach.gateway.core.ratelimit.service.RateLimitRuleRegistry;
import io.netty.channel.ChannelOption;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import reactor.netty.http.client.HttpClient;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 限流 Lua 脚本仓库。
 *
 * 每次 reload 固定读取同一份已校验的运行时配置快照。配置远程 OSS URL 时必须使用远程脚本；
 * 只有未配置远程 URL 时才读取本地 classpath。远程下载或校验失败时保留上一份完整脚本快照，
 * 不静默回退到本地版本。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/5 00:00
 */
@Component
public class RateLimitScriptRepository {

    private final RateLimitRuleRegistry ruleRegistry;
    private final ResourceLoader resourceLoader;
    private final AtomicReference<ScriptSnapshot> snapshot =
            new AtomicReference<>(ScriptSnapshot.empty());

    private final AtomicLong reloadGeneration = new AtomicLong();

    /**
     * 初始化限流脚本仓库的加载依赖。
     *
     * @param ruleRegistry 规则注册表
     * @param resourceLoader 资源加载器
     */
    public RateLimitScriptRepository(RateLimitRuleRegistry ruleRegistry, ResourceLoader resourceLoader) {
        this.ruleRegistry = ruleRegistry;
        this.resourceLoader = resourceLoader;
        validateScriptConfiguration(ruleRegistry.getSnapshot().scripts());
    }

    /**
     * 加载并发布最新一轮有效脚本。
     *
     * @return 是否发布本轮快照
     */
    public Mono<Boolean> reload() {
        return Mono.defer(() -> {
            RateLimitConfigurationSnapshot runtimeSnapshot = ruleRegistry.getSnapshot();
            RateLimitScriptConfiguration config = runtimeSnapshot.scripts();
            validateScriptConfiguration(config);
            long generation = reloadGeneration.incrementAndGet();
            EnumMap<RateLimitAlgorithm, String> loaded = new EnumMap<>(RateLimitAlgorithm.class);
            return Flux.fromArray(RateLimitAlgorithm.values())
                    .concatMap(algorithm -> load(algorithm, config)
                            .doOnNext(value -> loaded.put(algorithm, value)))
                    .then(Mono.fromSupplier(() -> {
                        if (generation != reloadGeneration.get()
                                || !ruleRegistry.getSnapshot().scripts().equals(config)) {
                            return false;
                        }
                        snapshot.set(new ScriptSnapshot(Map.copyOf(loaded), config));
                        return true;
                    }));
        });
    }

    public boolean isReady() {
        return isReady(ruleRegistry.getSnapshot().scripts());
    }

    /**
     * 判断已发布脚本快照是否与请求捕获的配置版本一致。
     *
     * @param expectedConfiguration 请求捕获的脚本配置
     * @return 全部算法脚本均已加载且配置版本一致时返回 true
     */
    public boolean isReady(RateLimitScriptConfiguration expectedConfiguration) {
        return getScripts(expectedConfiguration).size() == RateLimitAlgorithm.values().length;
    }

    /**
     * 获取与请求捕获配置完全匹配的不可变脚本集合。
     *
     * @param expectedConfiguration 请求捕获的脚本配置
     * @return 匹配时返回完整不可变脚本集合；未就绪时返回空 Map
     */
    public Map<RateLimitAlgorithm, String> getScripts(RateLimitScriptConfiguration expectedConfiguration) {
        ScriptSnapshot active = snapshot.get();
        if (active.scripts().size() != RateLimitAlgorithm.values().length
                || active.configuration() == null
                || !active.configuration().equals(expectedConfiguration)) {
            return Map.of();
        }
        return active.scripts();
    }

    /**
     * 按算法查找当前脚本。
     *
     * @param algorithm 算法名称
     * @return 当前脚本文本
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    public String get(RateLimitAlgorithm algorithm) {
        String script = snapshot.get().scripts().get(algorithm);
        if (script == null) {
            throw new IllegalStateException("Rate limit script is not loaded: " + algorithm);
        }
        return script;
    }

    /**
     * 根据来源配置装载算法脚本。
     *
     * @param algorithm 算法名称
     * @param config 运行配置
     * @return 脚本内容发布流
     */
    private Mono<String> load(RateLimitAlgorithm algorithm, RateLimitScriptConfiguration config) {
        String remoteUrl = resolveRemoteUrl(algorithm, config);
        if (remoteUrl == null) {
            return loadLocal(algorithm, config);
        }

        RateLimitRemoteScriptAddressValidator.ValidatedTarget target =
                validateRemoteUrl(remoteUrl, algorithm, config);
        String expectedChecksum = expectedChecksum(algorithm, config);
        if (config.requireRemoteChecksum() && (expectedChecksum == null || expectedChecksum.isBlank())) {
            return Mono.error(new IllegalStateException(
                    "Remote rate limit script requires SHA-256 checksum: " + algorithm));
        }

        return remoteWebClient(target, config).get()
                .uri(target.uri())
                .header(HttpHeaders.HOST, target.uri().getRawAuthority())
                .exchangeToMono(response -> {
                    if (!response.statusCode().is2xxSuccessful()) {
                        return response.releaseBody().then(Mono.error(new IllegalStateException(
                                "Remote rate limit script returned HTTP " + response.statusCode().value())));
                    }
                    return response.bodyToMono(byte[].class)
                            .switchIfEmpty(Mono.error(new IllegalStateException(
                                    "Remote rate limit script response body is empty")));
                })
                .timeout(config.readTimeout())
                .map(bytes -> new String(bytes, StandardCharsets.UTF_8))
                .flatMap(value -> validate(algorithm, value, expectedChecksum, config).thenReturn(value))
                .onErrorMap(error -> new IllegalStateException(
                        "Failed to load remote rate limit script: " + algorithm, error));
    }

    /**
     * 为已校验的目标地址创建独立 HTTP 客户端，并将 TCP 连接固定到已校验的 DNS 解析结果，
     * 避免连接阶段再次解析域名而产生 DNS rebinding 窗口。
     */
    private WebClient remoteWebClient(RateLimitRemoteScriptAddressValidator.ValidatedTarget target,
                                      RateLimitScriptConfiguration config) {
        HttpClient httpClient = HttpClient.create()
                .remoteAddress(() -> new InetSocketAddress(target.address(), target.port()))
                .followRedirect(false)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS,
                        Math.toIntExact(config.connectTimeout().toMillis()))
                .responseTimeout(config.readTimeout());
        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .codecs(codecs -> codecs.defaultCodecs().maxInMemorySize(config.maxScriptBytes()))
                .build();
    }

    /**
     * 读取随应用发布的脚本资源。
     *
     * @param algorithm 算法名称
     * @param config 运行配置
     * @return 本地脚本内容
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    private Mono<String> loadLocal(RateLimitAlgorithm algorithm, RateLimitScriptConfiguration config) {
        String location = config.localLocation();
        String path = location.endsWith("/") ? location : location + "/";
        Resource resource = resourceLoader.getResource(path + algorithm.getScriptFileName());
        return Mono.fromCallable(() -> {
                    try (var input = resource.getInputStream()) {
                        byte[] bytes = input.readNBytes(config.maxScriptBytes() + 1);
                        if (bytes.length > config.maxScriptBytes()) {
                            throw new IllegalStateException("Rate limit Lua script exceeds configured size limit");
                        }
                        return new String(bytes, StandardCharsets.UTF_8);
                    }
                })
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(value -> validate(algorithm, value, expectedChecksum(algorithm, config), config)
                        .thenReturn(value));
    }

    /**
     * 检查脚本内容是否符合当前算法要求。
     *
     * @param algorithm 算法名称
     * @param value 待处理的值
     * @param expectedChecksum 预期校验摘要
     * @param config 运行配置
     * @return 校验完成信号
     * @throws IllegalArgumentException 输入不满足操作要求
     * @throws IllegalStateException 当前状态不允许继续处理
     */
    private Mono<Void> validate(RateLimitAlgorithm algorithm,
                                String value,
                                String expectedChecksum,
                                RateLimitScriptConfiguration config) {
        return Mono.fromRunnable(() -> {
            if (value == null || value.isBlank()
                    || value.getBytes(StandardCharsets.UTF_8).length > config.maxScriptBytes()) {
                throw new IllegalArgumentException("Invalid rate limit Lua script: " + algorithm);
            }
            RateLimitLuaScriptValidator.validate(value);
            if (expectedChecksum == null || expectedChecksum.isBlank()) {
                return;
            }
            try {
                byte[] digest = MessageDigest.getInstance("SHA-256")
                        .digest(value.getBytes(StandardCharsets.UTF_8));
                String actual = HexFormat.of().formatHex(digest);
                if (!actual.equalsIgnoreCase(expectedChecksum.trim())) {
                    throw new IllegalArgumentException("Rate limit Lua SHA-256 mismatch: " + algorithm);
                }
            } catch (NoSuchAlgorithmException exception) {
                throw new IllegalStateException("SHA-256 is unavailable", exception);
            }
        });
    }

    private String expectedChecksum(RateLimitAlgorithm algorithm, RateLimitScriptConfiguration config) {
        Map<String, String> checksums = config.expectedSha256();
        return checksums.getOrDefault(algorithm.name(), checksums.get(algorithm.getConfigKey()));
    }

    /**
     * 确定算法对应的远程脚本地址。
     *
     * @param algorithm 算法名称
     * @param config 运行配置
     * @return 远程脚本地址
     */
    private String resolveRemoteUrl(RateLimitAlgorithm algorithm, RateLimitScriptConfiguration config) {
        Map<String, String> urls = config.remoteUrls();
        String configured = urls.getOrDefault(algorithm.name(), urls.get(algorithm.getConfigKey()));
        if (configured != null && !configured.isBlank()) {
            return configured.trim();
        }
        String base = config.remoteBaseUrl();
        if (base == null || base.isBlank()) {
            return null;
        }
        return (base.endsWith("/") ? base : base + "/") + algorithm.getScriptFileName();
    }

    /**
     * 在发起脚本请求前核验目标地址。
     *
     * @param value 待处理的值
     * @param algorithm 算法名称
     * @param config 运行配置
     * @return 可连接的目标
     * @throws IllegalArgumentException 输入不满足操作要求
     */
    private RateLimitRemoteScriptAddressValidator.ValidatedTarget validateRemoteUrl(
            String value, RateLimitAlgorithm algorithm, RateLimitScriptConfiguration config) {
        try {
            return RateLimitRemoteScriptAddressValidator.validate(value, config);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Invalid remote rate limit script URL: " + algorithm, exception);
        }
    }

    /**
     * 固化一次加载得到的限流脚本供请求复用。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/11/5 17:49
     */
    private record ScriptSnapshot(
            Map<RateLimitAlgorithm, String> scripts,
            RateLimitScriptConfiguration configuration) {

        private ScriptSnapshot {
            scripts = Map.copyOf(scripts);
        }

        private static ScriptSnapshot empty() {
            return new ScriptSnapshot(Map.of(), null);
        }
    }

    private void validateScriptConfiguration(RateLimitScriptConfiguration config) {
        RateLimitRemoteScriptAddressValidator.validateConfiguration(config);
    }
}
