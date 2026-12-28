package com.peach.gateway.core.ratelimit.script;

import com.peach.gateway.core.ratelimit.config.GatewayRateLimitProperties;
import com.peach.gateway.core.ratelimit.model.RateLimitAlgorithm;
import com.peach.gateway.core.ratelimit.service.RateLimitRuleRegistry;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * 限流脚本远程来源优先级和校验测试。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/5 00:00
 */
class RateLimitScriptRepositoryTest {

    private HttpServer server;
    private String serverHost;
    private final AtomicBoolean redirectTargetRequested = new AtomicBoolean();
    private final CountDownLatch slowScriptRequestStarted = new CountDownLatch(1);

    /**
     * 启动隔离的脚本响应服务。
     */
    @BeforeEach
    void startServer() throws Exception {
        serverHost = NetworkInterface.networkInterfaces()
                .flatMap(NetworkInterface::inetAddresses)
                .filter(address -> address instanceof Inet4Address
                        && !address.isLoopbackAddress()
                        && !address.isLinkLocalAddress()
                        && !address.isMulticastAddress())
                .map(InetAddress::getHostAddress)
                .findFirst()
                .orElse(null);
        assumeTrue(serverHost != null, "A non-loopback IPv4 interface is required for remote script tests");
        server = HttpServer.create(new InetSocketAddress("0.0.0.0", 0), 0);
        server.createContext("/token-bucket.lua", exchange -> {
            byte[] body = "return {1, 2, 3, 0, 10}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain");
            exchange.sendResponseHeaders(200, body.length);
            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        server.createContext("/broken.lua", exchange -> {
            byte[] body = "not found".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(404, body.length);
            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        server.createContext("/invalid.lua", exchange -> {
            byte[] body = "return redis.call('GET', KEYS[2])".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        server.createContext("/oversized.lua", exchange -> {
            byte[] body = "x".repeat(5000).getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        server.createContext("/slow.lua", exchange -> {
            slowScriptRequestStarted.countDown();
            try {
                Thread.sleep(1000L);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                exchange.close();
                return;
            }
            byte[] body = "return {1, 2, 3, 0, 10}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        server.createContext("/redirect.lua", exchange -> {
            exchange.getResponseHeaders().set("Location", "http://169.254.169.254/latest/meta-data");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.createContext("/redirect-target.lua", exchange -> {
            redirectTargetRequested.set(true);
            byte[] body = "return {1, 2, 3, 0, 10}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        server.start();
    }

    /**
     * 释放脚本测试服务。
     */
    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    /**
     * 验证优先加载已配置的远程脚本且其他算法仍用本地资源。
     */
    @Test
    void shouldPreferConfiguredRemoteScriptAndKeepLocalScriptsForUnconfiguredAlgorithms() throws Exception {
        String remoteScript = "return {1, 2, 3, 0, 10}";
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        allowLocalTestServer(scripts);
        scripts.setRemoteUrls(Map.of("token-bucket",
                localUrl("/token-bucket.lua")));
        scripts.setExpectedSha256(Map.of("token-bucket", sha256(remoteScript)));

        RateLimitScriptRepository repository = repository(properties);
        assertThat(repository.isReady()).isFalse();
        repository.reload().block(Duration.ofSeconds(10));

        assertThat(repository.isReady()).isTrue();
        assertThat(repository.get(RateLimitAlgorithm.TOKEN_BUCKET)).isEqualTo(remoteScript);
        assertThat(repository.get(RateLimitAlgorithm.FIXED_WINDOW))
                .contains("redis.call")
                .doesNotContain("return {1, 2, 3, 0, 10}");
    }

    /**
     * 验证远程地址失败不会静默回退本地。
     */
    @Test
    void shouldNotFallbackToLocalWhenConfiguredRemoteUrlFails() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        allowLocalTestServer(scripts);
        scripts.setRemoteUrls(Map.of("token-bucket", localUrl("/broken.lua")));
        scripts.setExpectedSha256(Map.of("token-bucket", "0".repeat(64)));

        RateLimitScriptRepository repository = repository(properties);

        assertThatThrownBy(() -> repository.reload().block(Duration.ofSeconds(10)))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to load remote rate limit script");
    }

    /**
     * 验证重载失败保留旧脚本快照。
     */
    @Test
    void shouldRetainPreviousScriptSnapshotWhenRemoteReloadFails() throws Exception {
        String remoteScript = "return {1, 2, 3, 0, 10}";
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        allowLocalTestServer(scripts);
        scripts.setRemoteUrls(Map.of("token-bucket", localUrl("/token-bucket.lua")));
        scripts.setExpectedSha256(Map.of("token-bucket", sha256(remoteScript)));
        RateLimitRuleRegistry registry = new RateLimitRuleRegistry(properties);
        RateLimitScriptRepository repository = new RateLimitScriptRepository(registry, new DefaultResourceLoader());
        repository.reload().block(Duration.ofSeconds(10));

        scripts.setRemoteUrls(Map.of("token-bucket", localUrl("/broken.lua")));
        registry.refresh();

        assertThatThrownBy(() -> repository.reload().block(Duration.ofSeconds(10)))
                .isInstanceOf(RuntimeException.class);
        assertThat(repository.get(RateLimitAlgorithm.TOKEN_BUCKET)).isEqualTo(remoteScript);
        assertThat(repository.isReady()).isFalse();

        scripts.setRemoteUrls(Map.of("token-bucket", localUrl("/token-bucket.lua")));
        registry.refresh();
        assertThat(repository.reload().block(Duration.ofSeconds(10))).isTrue();
        assertThat(repository.isReady()).isTrue();
        assertThat(repository.get(RateLimitAlgorithm.TOKEN_BUCKET)).isEqualTo(remoteScript);
    }

    /**
     * 验证只有最新的一轮加载可发布。
     */
    @Test
    void shouldPublishOnlyTheNewestScriptReload() throws Exception {
        String script = "return {1, 2, 3, 0, 10}";
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        allowLocalTestServer(scripts);
        scripts.setRemoteUrls(Map.of("token-bucket", localUrl("/slow.lua")));
        scripts.setExpectedSha256(Map.of("token-bucket", sha256(script)));
        RateLimitRuleRegistry registry = new RateLimitRuleRegistry(properties);
        RateLimitScriptRepository repository = new RateLimitScriptRepository(registry, new DefaultResourceLoader());

        CompletableFuture<Boolean> oldReload = CompletableFuture.supplyAsync(
                () -> repository.reload().block(Duration.ofSeconds(20)));
        assertThat(slowScriptRequestStarted.await(10, TimeUnit.SECONDS)).isTrue();

        scripts.setRemoteUrls(Map.of());
        scripts.setExpectedSha256(Map.of());
        registry.refresh();

        Boolean newReloadPublished = repository.reload().block(Duration.ofSeconds(10));
        assertThat(newReloadPublished).isTrue();
        assertThat(oldReload.get(15, TimeUnit.SECONDS)).isFalse();
        assertThat(repository.isReady()).isTrue();
        assertThat(repository.get(RateLimitAlgorithm.TOKEN_BUCKET))
                .contains("redis.call")
                .doesNotContain(script);
    }

    /**
     * 验证已捕获配置的就绪状态不受后续变化影响。
     */
    @Test
    void shouldKeepReadinessForAnAlreadyCapturedConfigurationSnapshot() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        RateLimitRuleRegistry registry = new RateLimitRuleRegistry(properties);
        RateLimitScriptRepository repository = new RateLimitScriptRepository(registry, new DefaultResourceLoader());
        repository.reload().block(Duration.ofSeconds(10));
        var previousConfiguration = registry.getSnapshot().scripts();

        assertThat(repository.isReady(previousConfiguration)).isTrue();

        properties.getScripts().setLocalLocation("classpath:/ratelimit/lua-next/");
        registry.refresh();

        assertThat(repository.isReady(previousConfiguration)).isTrue();
        assertThat(repository.isReady()).isFalse();
    }

    /**
     * 验证拒绝摘要不一致的脚本。
     */
    @Test
    void shouldRejectRemoteScriptWhenChecksumDoesNotMatch() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        allowLocalTestServer(scripts);
        scripts.setRemoteUrls(Map.of("token-bucket", localUrl("/token-bucket.lua")));
        scripts.setExpectedSha256(Map.of("token-bucket", "0".repeat(64)));
        RateLimitScriptRepository repository = repository(properties);

        assertThatThrownBy(() -> repository.reload().block(Duration.ofSeconds(10)))
                .isInstanceOf(RuntimeException.class);
    }

    /**
     * 验证拒绝不符合 Lua 调用契约的脚本。
     */
    @Test
    void shouldRejectRemoteScriptWithInvalidLuaContract() throws Exception {
        String invalidScript = "return redis.call('GET', KEYS[2])";
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        allowLocalTestServer(scripts);
        scripts.setRemoteUrls(Map.of("token-bucket", localUrl("/invalid.lua")));
        scripts.setExpectedSha256(Map.of("token-bucket", sha256(invalidScript)));
        RateLimitScriptRepository repository = repository(properties);

        assertThatThrownBy(() -> repository.reload().block(Duration.ofSeconds(10)))
                .isInstanceOf(RuntimeException.class);
    }

    /**
     * 验证远程响应受大小上限约束。
     */
    @Test
    void shouldRejectRemoteScriptWhenResponseExceedsConfiguredSizeLimit() throws Exception {
        String oversizedScript = "x".repeat(5000);
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        allowLocalTestServer(scripts);
        scripts.setMaxScriptBytes(4096);
        scripts.setRemoteUrls(Map.of("token-bucket", localUrl("/oversized.lua")));
        scripts.setExpectedSha256(Map.of("token-bucket", sha256(oversizedScript)));
        RateLimitScriptRepository repository = repository(properties);

        assertThatThrownBy(() -> repository.reload().block(Duration.ofSeconds(10)))
                .isInstanceOf(RuntimeException.class);
    }

    /**
     * 验证读取超时时终止加载。
     */
    @Test
    void shouldFailRemoteScriptLoadWhenReadTimeoutIsExceeded() throws Exception {
        String slowScript = "return {1, 2, 3, 0, 10}";
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        allowLocalTestServer(scripts);
        scripts.setReadTimeout(Duration.ofMillis(100));
        scripts.setRemoteUrls(Map.of("token-bucket", localUrl("/slow.lua")));
        scripts.setExpectedSha256(Map.of("token-bucket", sha256(slowScript)));
        RateLimitScriptRepository repository = repository(properties);

        assertThatThrownBy(() -> repository.reload().block(Duration.ofSeconds(5)))
                .isInstanceOf(RuntimeException.class);
    }

    /**
     * 验证主机许可不能放开元数据地址。
     */
    @Test
    void shouldRejectMetadataAddressEvenWhenHostIsExplicitlyAllowlisted() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        scripts.setAllowedRemoteHosts(List.of("169.254.169.254"));
        scripts.setAllowedRemotePorts(List.of(443));
        scripts.setRemoteUrls(Map.of("token-bucket", "https://169.254.169.254/latest/meta-data"));

        assertThatThrownBy(() -> repository(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("metadata");
    }

    /**
     * 验证授权本地唯一地址网段仍不能访问 IPv6 元数据地址。
     */
    @Test
    void shouldRejectIpv6CloudMetadataAddressEvenWhenUlaNetworkIsAuthorized() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        scripts.setAllowedRemoteHosts(List.of("fd00:ec2::254"));
        scripts.setAllowedRemoteCidrs(List.of("fd00:ec2::254/128"));
        scripts.setAllowedRemotePorts(List.of(443));
        scripts.setRemoteUrls(Map.of("token-bucket", "https://[fd00:ec2::254]/latest/meta-data"));

        assertThatThrownBy(() -> repository(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("metadata");
    }

    /**
     * 验证显式允许主机也不能访问回环地址。
     */
    @Test
    void shouldRejectLoopbackEvenWhenHostIsAllowlisted() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        scripts.setRequireHttps(false);
        scripts.setAllowedRemoteHosts(List.of("127.0.0.1"));
        scripts.setAllowedRemotePorts(List.of(server.getAddress().getPort()));
        scripts.setRemoteUrls(Map.of("token-bucket",
                "http://127.0.0.1:" + server.getAddress().getPort() + "/token-bucket.lua"));

        assertThatThrownBy(() -> repository(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("loopback");
    }

    /**
     * 验证私网目标需有明确网段授权。
     */
    @Test
    void shouldRejectPrivateAddressWithoutExplicitCidrAuthorization() throws Exception {
        assumeTrue(InetAddress.getByName(serverHost).isSiteLocalAddress(),
                "A private test interface is required for this CIDR policy test");
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        scripts.setRequireHttps(false);
        scripts.setAllowedRemoteHosts(List.of(serverHost));
        scripts.setAllowedRemotePorts(List.of(server.getAddress().getPort()));
        scripts.setRemoteUrls(Map.of("token-bucket", localUrl("/token-bucket.lua")));

        assertThatThrownBy(() -> repository(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("private address");
    }

    /**
     * 验证拒绝过宽或公网的授权范围。
     */
    @Test
    void shouldRejectBroadOrPublicRemoteAuthorizationCidrs() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        scripts.setRequireHttps(false);
        scripts.setAllowedRemoteHosts(List.of(serverHost));
        scripts.setAllowedRemoteCidrs(List.of("0.0.0.0/0"));
        scripts.setAllowedRemotePorts(List.of(server.getAddress().getPort()));
        scripts.setRemoteUrls(Map.of("token-bucket", localUrl("/token-bucket.lua")));

        assertThatThrownBy(() -> repository(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("authorized");
    }

    /**
     * 验证解析到回环地址的域名被拒绝。
     */
    @Test
    void shouldRejectDnsHostResolvingToLoopbackWithoutExplicitCidrAuthorization() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        scripts.setRequireHttps(false);
        scripts.setAllowedRemoteHosts(List.of("localhost"));
        scripts.setAllowedRemotePorts(List.of(server.getAddress().getPort()));
        scripts.setRemoteUrls(Map.of("token-bucket",
                "http://localhost:" + server.getAddress().getPort() + "/token-bucket.lua"));

        assertThatThrownBy(() -> repository(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("loopback");
    }

    /**
     * 验证拒绝带方括号的 IPv6 回环目标。
     */
    @Test
    void shouldRejectBracketedIpv6LoopbackWithoutExplicitCidrAuthorization() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        scripts.setAllowedRemoteHosts(List.of("::1"));
        scripts.setAllowedRemotePorts(List.of(443));
        scripts.setRemoteUrls(Map.of("token-bucket", "https://[::1]/token-bucket.lua"));

        assertThatThrownBy(() -> repository(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("loopback");
    }

    /**
     * 验证建立连接前拒绝未授权主机。
     */
    @Test
    void shouldRejectHostOutsideExplicitAllowlistBeforeConnecting() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        scripts.setAllowedRemoteHosts(List.of("cdn.example.com"));
        scripts.setAllowedRemotePorts(List.of(443));
        scripts.setRemoteUrls(Map.of("token-bucket", "https://attacker.example/token-bucket.lua"));

        assertThatThrownBy(() -> repository(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not present in allowed-remote-hosts");
    }

    /**
     * 验证强制 HTTPS 时拒绝明文协议。
     */
    @Test
    void shouldRejectHttpWhenHttpsIsRequired() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        scripts.setAllowedRemoteHosts(List.of(serverHost));
        scripts.setAllowedRemoteCidrs(List.of(serverHost + "/32"));
        scripts.setAllowedRemotePorts(List.of(server.getAddress().getPort()));
        scripts.setRemoteUrls(Map.of("token-bucket", localUrl("/token-bucket.lua")));

        assertThatThrownBy(() -> repository(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("approved absolute HTTP(S) URL");
    }

    /**
     * 验证脚本地址不能携带用户信息。
     */
    @Test
    void shouldRejectRemoteUrlContainingUserInfo() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        allowLocalTestServer(scripts);
        String url = localUrl("/token-bucket.lua").replace(
                "http://", "http://untrusted-user:untrusted-password@");
        scripts.setRemoteUrls(Map.of("token-bucket", url));

        assertThatThrownBy(() -> repository(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("user-info");
    }

    /**
     * 验证脚本服务端口必须明确允许。
     */
    @Test
    void shouldRejectRemoteUrlUsingNonAllowlistedPort() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        allowLocalTestServer(scripts);
        scripts.setAllowedRemotePorts(List.of(443));
        scripts.setRemoteUrls(Map.of("token-bucket", localUrl("/token-bucket.lua")));

        assertThatThrownBy(() -> repository(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("remote port");
    }

    /**
     * 验证映射形式的 IPv4 回环地址同样受限。
     */
    @Test
    void shouldRejectIpv4MappedIpv6LoopbackAddress() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        scripts.setAllowedRemoteHosts(List.of("::ffff:127.0.0.1"));
        scripts.setAllowedRemotePorts(List.of(443));
        scripts.setRemoteUrls(Map.of("token-bucket",
                "https://[::ffff:127.0.0.1]/token-bucket.lua"));

        assertThatThrownBy(() -> repository(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("loopback");
    }

    /**
     * 验证排除未指定、组播和链路本地地址。
     */
    @Test
    void shouldRejectUnspecifiedMulticastAndLinkLocalAddresses() {
        for (String host : List.of("0.0.0.0", "224.0.0.1", "169.254.1.1", "fe80::1")) {
            GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
            GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
            scripts.setAllowedRemoteHosts(List.of(host));
            scripts.setAllowedRemotePorts(List.of(443));
            String uriHost = host.contains(":") ? "[" + host + "]" : host;
            scripts.setRemoteUrls(Map.of("token-bucket",
                    "https://" + uriHost + "/token-bucket.lua"));

            assertThatThrownBy(() -> repository(properties))
                    .as("Remote host %s must be rejected", host)
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Invalid remote rate limit script destination");
        }
    }

    /**
     * 验证收到重定向后不会访问新地址。
     */
    @Test
    void shouldRejectRedirectResponseWithoutFollowingItsLocation() {
        GatewayRateLimitProperties properties = new GatewayRateLimitProperties();
        GatewayRateLimitProperties.ScriptProperties scripts = properties.getScripts();
        allowLocalTestServer(scripts);
        scripts.setRemoteUrls(Map.of("token-bucket", localUrl("/redirect.lua")));
        scripts.setExpectedSha256(Map.of("token-bucket", "0".repeat(64)));

        RateLimitScriptRepository repository = repository(properties);

        assertThatThrownBy(() -> repository.reload().block(Duration.ofSeconds(5)))
                .isInstanceOf(RuntimeException.class);
        assertThat(redirectTargetRequested).isFalse();
    }

    private RateLimitScriptRepository repository(GatewayRateLimitProperties properties) {
        return new RateLimitScriptRepository(new RateLimitRuleRegistry(properties), new DefaultResourceLoader());
    }

    /**
     * 配置本地测试服务的访问范围。
     *
     * @param scripts 算法脚本集合
     */
    private void allowLocalTestServer(GatewayRateLimitProperties.ScriptProperties scripts) {
        scripts.setRequireHttps(false);
        scripts.setAllowedRemoteHosts(List.of(serverHost));
        try {
            InetAddress address = InetAddress.getByName(serverHost);
            scripts.setAllowedRemoteCidrs(address.isSiteLocalAddress()
                    ? List.of(serverHost + "/32") : List.of());
        } catch (UnknownHostException exception) {
            throw new IllegalStateException("Unable to resolve the test HTTP server address", exception);
        }
        scripts.setAllowedRemotePorts(List.of(server.getAddress().getPort()));
    }

    private String localUrl(String path) {
        String uriHost = serverHost.contains(":") ? "[" + serverHost + "]" : serverHost;
        return "http://" + uriHost + ":" + server.getAddress().getPort() + path;
    }

    private String sha256(String value) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
    }
}
