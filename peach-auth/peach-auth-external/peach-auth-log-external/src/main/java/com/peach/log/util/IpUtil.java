package com.peach.log.util;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import jakarta.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * 兼容既有调用的IP地址辅助工具；操作审计采集仅使用直连对端地址。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 21:00
 */
@Slf4j
public final class IpUtil {

    /**
     * 多级代理地址之间的分隔符。
     */
    private static final String IP_UTILS_FLAG = ",";

    /**
     * 取不到客户端地址时的占位值。
     */
    private static final String UNKNOWN = "unknown";

    /**
     * 本机 IPv6 回环地址。
     */
    private static final String LOCALHOST_IPV6 = "0:0:0:0:0:0:0:1";

    /**
     * 本机 IPv4 回环地址。
     */
    private static final String LOCALHOST_IPV4 = "127.0.0.1";

    /**
     * 判断文本是否为 IPv4 地址。
     */
    private static final String IPV4_REGEX = "^(\\d{1,3}\\.){3}\\d{1,3}$";

    private IpUtil() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 检查地址各段是否符合 IPv4 取值范围。
     *
     * @param ip 网络地址
     * @return 地址是否符合规则
     */
    public static boolean isValidIpv4(String ip) {
        if (ip == null || ip.isEmpty()) {
            return false;
        }
        if (!ip.matches(IPV4_REGEX)) {
            return false;
        }
        String[] parts = ip.split("\\.");
        for (String part : parts) {
            try {
                int value = Integer.parseInt(part);
                if (value < 0 || value > 255) {
                    return false;
                }
            } catch (NumberFormatException e) {
                return false;
            }
        }
        return true;
    }

    /**
     * 从请求及代理信息解析客户端地址。
     *
     * @param request 请求参数
     * @return 客户端地址
     */
    public static String getIpAddr(HttpServletRequest request) {
        String ip = null;
        try {
            ip = resolveForwardedIp(request);
            if (StringUtils.isEmpty(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
                ip = resolveLocalHostIp(request);
            }
        } catch (RuntimeException e) {
            log.warn("Failed to resolve client IP, reason={}", e.getClass().getSimpleName());
        }
        ip = firstForwardedIp(ip);
        if (isValidIpv4(ip)) {
            return ip;
        }
        return null;
    }

    /**
     * 从转发信息提取可用地址。
     *
     * @param request 请求参数
     * @return 解析出的代理地址
     */
    private static String resolveForwardedIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Original-Forwarded-For");
        if (StringUtils.isEmpty(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Forwarded-For");
        }
        if (StringUtils.isEmpty(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
            ip = request.getHeader("x-forwarded-for");
        }
        if (StringUtils.isEmpty(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (StringUtils.isEmpty(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (StringUtils.isEmpty(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (StringUtils.isEmpty(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        return ip;
    }

    /**
     * 解析本机地址作为回退值。
     *
     * @param request 请求参数
     * @return 本机地址
     */
    private static String resolveLocalHostIp(HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        if (!LOCALHOST_IPV6.equalsIgnoreCase(ip) && !LOCALHOST_IPV4.equalsIgnoreCase(ip)) {
            return ip;
        }
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (UnknownHostException e) {
            log.warn("Failed to resolve local host address, reason={}", e.getClass().getSimpleName());
            return ip;
        }
    }

    /**
     * 取转发链中的首个地址。
     *
     * @param ip 网络地址
     * @return 首个转发地址
     */
    private static String firstForwardedIp(String ip) {
        if (!StringUtils.isEmpty(ip) && ip.indexOf(IP_UTILS_FLAG) >= 0) {
            return ip.substring(0, ip.indexOf(IP_UTILS_FLAG));
        }
        return ip;
    }
}
