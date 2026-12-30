package com.peach.gateway.core.ratelimit.service;

import com.peach.gateway.core.constant.GatewayConstant;
import com.peach.common.constant.PubCommonConst;
import com.peach.gateway.core.ratelimit.model.RateLimitConfigurationSnapshot;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 按不可变运行时快照中的可信代理 CIDR 解析真实客户端 IP。
 *
 * 只有 TCP 对端属于可信代理时才解析 X-Forwarded-For，并从右向左剥离可信代理跳点。
 * 非可信对端提供的转发头一律忽略，防止客户端伪造限流身份。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/5 00:00
 */
@Slf4j
@Component
public class TrustedProxyClientIpResolver {

    /**
     * 解析代理链允许的最大跳数。
     */
    private static final int MAX_FORWARDED_HOPS = 32;

    /**
     * 读取代理转发地址链的请求头。
     */
    private static final String X_FORWARDED_FOR_HEADER = PubCommonConst.HEADER_FORWARDED_FOR;

    /**
     * 限制输入为 IP 字面量的模式。
     */
    private static final Pattern IP_LITERAL_PATTERN = Pattern.compile("[0-9a-fA-F:.]+");

    private final RateLimitRuleRegistry registry;

    private volatile RateLimitConfigurationSnapshot cachedSnapshot;

    private volatile List<IpNetwork> cachedNetworks = List.of();

    public TrustedProxyClientIpResolver(RateLimitRuleRegistry registry) {
        this.registry = registry;
    }

    /**
     * 解析客户端地址。无法解析时返回 {@code unknown}。
     *
     * @param exchange 当前请求上下文
     * @return 客户端 IP 字面量
     */
    public String resolve(ServerWebExchange exchange) {
        return resolve(exchange, registry.getSnapshot());
    }

    /**
     * 使用当前请求所持有的配置快照解析客户端地址，避免配置刷新期间混用不同版本。
     *
     * @param exchange 当前请求上下文
     * @param configuration 当前请求使用的限流配置快照
     * @return 客户端 IP 字面量
     */
    public String resolve(ServerWebExchange exchange, RateLimitConfigurationSnapshot configuration) {
        List<IpNetwork> trustedNetworks = networks(configuration);
        InetAddress remoteAddress = remoteAddress(exchange);
        if (remoteAddress == null) {
            return GatewayConstant.UNKNOWN_CLIENT;
        }
        if (!isTrusted(remoteAddress, trustedNetworks)) {
            return remoteAddress.getHostAddress();
        }

        List<String> forwardedHeaders = exchange.getRequest().getHeaders().get(X_FORWARDED_FOR_HEADER);
        if (forwardedHeaders == null || forwardedHeaders.isEmpty()) {
            return remoteAddress.getHostAddress();
        }
        String forwardedFor = String.join(",", forwardedHeaders);
        if (forwardedFor.isBlank()) {
            return remoteAddress.getHostAddress();
        }

        String[] values = forwardedFor.split(",", -1);
        if (values.length == 0 || values.length > MAX_FORWARDED_HOPS) {
            return remoteAddress.getHostAddress();
        }

        List<InetAddress> chain = new ArrayList<>(values.length);
        for (String value : values) {
            InetAddress hop = parseAddress(value);
            if (hop == null) {
                return remoteAddress.getHostAddress();
            }
            chain.add(hop);
        }

        for (int index = chain.size() - 1; index >= 0; index--) {
            InetAddress hop = chain.get(index);
            if (!isTrusted(hop, trustedNetworks)) {
                return hop.getHostAddress();
            }
        }
        return remoteAddress.getHostAddress();
    }

    /**
     * 规范化并验证可信代理 CIDR，供运行时快照构建阶段调用。
     *
     * @param configured 配置的 CIDR 列表
     * @return 规范化 CIDR 列表
     */
    static List<String> normalizeNetworks(List<String> configured) {
        return parseNetworks(configured).stream()
                .map(IpNetwork::toCidr)
                .toList();
    }

    /**
     * 获取当前信任的代理网段。
     *
     * @param configuration 运行配置
     * @return 当前可信网段
     */
    private List<IpNetwork> networks(RateLimitConfigurationSnapshot configuration) {
        if (cachedSnapshot == configuration) {
            return cachedNetworks;
        }
        synchronized (this) {
            if (cachedSnapshot != configuration) {
                cachedNetworks = parseNetworks(configuration.trustedProxies());
                cachedSnapshot = configuration;
            }
            return cachedNetworks;
        }
    }

    /**
     * 解析实际建立连接的对端地址。
     *
     * @param exchange 网关请求上下文
     * @return 实际连接地址
     */
    private InetAddress remoteAddress(ServerWebExchange exchange) {
        InetSocketAddress remote = exchange.getRequest().getRemoteAddress();
        if (remote == null) {
            return null;
        }
        if (remote.getAddress() != null) {
            return remote.getAddress();
        }
        return parseAddress(remote.getHostString());
    }

    private boolean isTrusted(InetAddress address, List<IpNetwork> networks) {
        return networks.stream().anyMatch(network -> network.contains(address));
    }

    /**
     * 从配置生成信任网段集合。
     *
     * @param configured 配置值
     * @return 解析后的代理网段
     */
    private static List<IpNetwork> parseNetworks(List<String> configured) {
        if (configured == null || configured.isEmpty()) {
            return List.of();
        }
        return configured.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(IpNetwork::parse)
                .toList();
    }

    /**
     * 将 IP 字面量规范化为与 InetAddress.getHostAddress 一致的表示。
     *
     * @param value IP 字面量
     * @return 规范化地址；非法地址返回 null
     */
    static String canonicalizeAddress(String value) {
        InetAddress address = parseAddress(value);
        return address == null ? null : address.getHostAddress();
    }

    /**
     * 从代理链字段读取地址字面量。
     *
     * @param value 待处理的值
     * @return 客户端地址
     */
    private static InetAddress parseAddress(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.isEmpty() || !IP_LITERAL_PATTERN.matcher(normalized).matches()) {
            return null;
        }
        try {
            return InetAddress.getByName(normalized);
        } catch (UnknownHostException exception) {
            return null;
        }
    }

    /**
     * 按前缀位匹配允许转发客户端地址的代理。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/11/5 19:12
     */
    private record IpNetwork(byte[] address, int prefixLength) {

        /**
         * 解析代理地址或网络前缀。
         *
         * @param value 待处理的值
         * @return 代理网络定义
         * @throws IllegalArgumentException 输入不满足操作要求
         */
        private static IpNetwork parse(String value) {
            String[] parts = value.trim().split("/", -1);
            if (parts.length > 2) {
                throw new IllegalArgumentException("Invalid trusted proxy CIDR");
            }
            InetAddress address = parseAddress(parts[0]);
            if (address == null) {
                throw new IllegalArgumentException("Invalid trusted proxy IP address");
            }
            int maxPrefix = address.getAddress().length * Byte.SIZE;
            int prefix = maxPrefix;
            if (parts.length == 2) {
                try {
                    prefix = Integer.parseInt(parts[1]);
                } catch (NumberFormatException exception) {
                    throw new IllegalArgumentException("Invalid trusted proxy CIDR prefix", exception);
                }
            }
            if (prefix < 0 || prefix > maxPrefix) {
                throw new IllegalArgumentException("Trusted proxy CIDR prefix is outside supported range");
            }
            return new IpNetwork(address.getAddress(), prefix);
        }

        /**
         * 将网络范围表示为标准前缀文本。
         *
         * @return 网段的前缀表示
         * @throws IllegalStateException 当前状态不允许继续处理
         */
        private String toCidr() {
            try {
                return InetAddress.getByAddress(address).getHostAddress() + "/" + prefixLength;
            } catch (UnknownHostException exception) {
                throw new IllegalStateException("Unable to normalize trusted proxy network", exception);
            }
        }

        /**
         * 判断候选地址是否位于可信网段。
         *
         * @param candidate 候选值
         * @return 地址是否可信
         */
        private boolean contains(InetAddress candidate) {
            byte[] candidateBytes = candidate.getAddress();
            if (candidateBytes.length != address.length) {
                return false;
            }
            int fullBytes = prefixLength / Byte.SIZE;
            int remainingBits = prefixLength % Byte.SIZE;
            for (int index = 0; index < fullBytes; index++) {
                if (candidateBytes[index] != address[index]) {
                    return false;
                }
            }
            if (remainingBits == 0) {
                return true;
            }
            int mask = 0xFF << (Byte.SIZE - remainingBits);
            return (candidateBytes[fullBytes] & mask) == (address[fullBytes] & mask);
        }
    }
}
