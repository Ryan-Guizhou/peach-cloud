package com.peach.common.util;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;

/**
 * 只解析 IP 字面量的双栈网段，不执行域名查询。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:28
 */
public final class IpNetwork {

    private final byte[] network;
    private final int prefix;

    /**
     * 复制地址并清除主机位，避免外部字节数组修改网络边界。
     *
     * @param address 规范化地址字节
     * @param prefix 网络前缀长度
     */
    private IpNetwork(byte[] address, int prefix) {
        this.network = address.clone();
        this.prefix = prefix;
        for (int bit = prefix; bit < network.length * Byte.SIZE; bit++) {
            network[bit / Byte.SIZE] &= (byte) ~(1 << (7 - bit % Byte.SIZE));
        }
    }

    /**
     * 解析单地址或CIDR；IPv4映射地址统一为IPv4，非法字面量抛出参数异常。
     *
     * @param literal 不含域名或作用域标识的地址配置
     * @return 规范化不可变网络
     */
    public static IpNetwork parse(String literal) {
        if (literal == null || literal.length() > 64) {
            throw new IllegalArgumentException("Invalid IP network");
        }
        String[] parts = literal.trim().split("/", -1);
        if (parts.length > 2 || !parts[0].matches("[0-9a-fA-F:.]+")) {
            throw new IllegalArgumentException("Expected an IP literal or CIDR");
        }
        byte[] address = address(parts[0]);
        int width = address.length * Byte.SIZE;
        int bits = width;
        if (parts.length == 2) {
            if (!parts[1].matches("[0-9]{1,3}")) {
                throw new IllegalArgumentException("Invalid CIDR prefix");
            }
            bits = Integer.parseInt(parts[1]);
            if (address.length == 4 && parts[0].contains(":")) {
                bits -= 96;
            }
        }
        if (bits < 0 || bits > width) {
            throw new IllegalArgumentException("CIDR prefix is outside address range");
        }
        return new IpNetwork(address, bits);
    }

    /**
     * 判断客户端地址是否属于当前网段；作用域标识不参与地址位比较。
     *
     * @param literal 客户端地址字面量
     * @return 是否匹配网络
     */
    public boolean contains(String literal) {
        String client = literal;
        if (client != null && client.indexOf('%') > 0) {
            client = client.substring(0, client.indexOf('%'));
        }
        IpNetwork candidate = parse(client);
        return candidate.prefix == candidate.network.length * Byte.SIZE
                && network.length == candidate.network.length
                && Arrays.equals(network, new IpNetwork(candidate.network, prefix).network);
    }

    /**
     * 返回规范化的网络地址和前缀，不执行反向解析。
     *
     * @return CIDR文本
     */
    public String toCidr() {
        try {
            return InetAddress.getByAddress(network).getHostAddress() + "/" + prefix;
        } catch (UnknownHostException exception) {
            throw new IllegalStateException("Invalid normalized address", exception);
        }
    }

    /**
     * 解析IP地址位，IPv4要求四段十进制，IPv6输入已由字面量字符集限定。
     *
     * @param literal 不含前缀的IP字面量
     * @return 地址字节
     */
    private static byte[] address(String literal) {
        if (!literal.contains(":")) {
            String[] octets = literal.split("\\.", -1);
            if (octets.length != 4) {
                throw new IllegalArgumentException("IPv4 requires four octets");
            }
            byte[] bytes = new byte[4];
            for (int index = 0; index < octets.length; index++) {
                if (!octets[index].matches("0|[1-9][0-9]{0,2}") || Integer.parseInt(octets[index]) > 255) {
                    throw new IllegalArgumentException("Invalid IPv4 octet");
                }
                bytes[index] = (byte) Integer.parseInt(octets[index]);
            }
            return bytes;
        }
        try {
            return InetAddress.getByName(literal).getAddress();
        } catch (UnknownHostException exception) {
            throw new IllegalArgumentException("Invalid IPv6 address", exception);
        }
    }
}
