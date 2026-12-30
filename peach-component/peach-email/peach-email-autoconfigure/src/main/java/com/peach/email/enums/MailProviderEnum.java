package com.peach.email.enums;

import java.util.Arrays;
import java.util.Optional;

/**
 * 内置邮件服务商的 SMTP 连接元数据。
 *
 * <p>该枚举是内置服务商主机、端口和加密方式的唯一来源。配置项的 key 可以是任意别名，
 * 通过 {@code peach.email.providers.<name>.provider} 显式绑定到这里的内置编码；
 * 未绑定时按 key 同名匹配，仍未匹配则要求显式提供 {@code host}。</p>
 *
 * <p>此处只描述连接参数，不承载账号与授权码。QQ、163、Gmail 等均要求使用独立授权码，
 * 而不是登录密码。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
public enum MailProviderEnum {

    /**
     * 腾讯 QQ 邮箱。
     */
    QQ("qq", "smtp.qq.com", 465, true),

    /**
     * 阿里云邮件推送。
     */
    ALI("ali", "smtpdm.aliyun.com", 465, true),

    /**
     * 网易 163 邮箱。
     */
    NETEASE_163("163", "smtp.163.com", 465, true),

    /**
     * 网易 126 邮箱，主机与 163 不同。
     */
    NETEASE_126("126", "smtp.126.com", 465, true),

    /**
     * Gmail 及 Google Workspace。
     */
    GMAIL("gmail", "smtp.gmail.com", 465, true),

    /**
     * 未内置的自建或第三方 SMTP 服务，必须显式配置主机。
     */
    CUSTOM("custom", null, 465, true);

    private final String code;

    private final String host;

    private final int port;

    private final boolean ssl;

    /**
     * 绑定内置服务商的连接元数据。
     *
     * @param code 配置中使用的内置编码
     * @param host 默认 SMTP 主机；自建服务为 {@code null}
     * @param port 默认端口
     * @param ssl 是否使用隐式 SSL；{@code false} 表示 STARTTLS
     */
    MailProviderEnum(String code, String host, int port, boolean ssl) {
        this.code = code;
        this.host = host;
        this.port = port;
        this.ssl = ssl;
    }

    /**
     * 获取内置编码，用于匹配 {@code peach.email.providers.<name>.provider}。
     *
     * @return 内置编码
     */
    public String getCode() {
        return code;
    }

    /**
     * 获取默认 SMTP 主机。
     *
     * @return 默认主机；自建服务返回 {@code null}，由配置项提供
     */
    public String getHost() {
        return host;
    }

    /**
     * 获取默认 SMTP 端口。
     *
     * @return 默认端口
     */
    public int getPort() {
        return port;
    }

    /**
     * 判断默认是否启用隐式 SSL。
     *
     * @return {@code true} 使用 SSL；{@code false} 使用 STARTTLS
     */
    public boolean isSsl() {
        return ssl;
    }

    /**
     * 按内置编码查找服务商，忽略大小写与首尾空白。
     *
     * @param code 待查找的内置编码，允许为 {@code null}
     * @return 匹配的服务商；无匹配时返回空
     */
    public static Optional<MailProviderEnum> resolve(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        String normalized = code.trim();
        return Arrays.stream(values())
                .filter(provider -> provider.code.equalsIgnoreCase(normalized))
                .findFirst();
    }

    /**
     * 未显式配置 {@code peach.email.default-provider} 时采用的默认服务商。
     *
     * @return 默认服务商
     */
    public static MailProviderEnum defaultProvider() {
        return QQ;
    }
}
