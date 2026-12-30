package com.peach.email.core;

import java.util.Optional;
import java.util.Properties;

/**
 * 邮件传输上下文：承载 SMTP 连接所需的主机、端口、SSL 与认证信息，
 * 可通过 extra 注入额外 JavaMail 属性（如超时等）。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/9 15:44
 */
public class EmailContext {

    /**
     * SMTP 主机名（必填或使用默认）
     */
    private final String host;

    /**
     * SMTP 端口（必填或使用默认）
     */
    private final int port;

    /**
     * 是否启用 SSL（true）或 STARTTLS（false）
     */
    private final boolean ssl;

    /**
     * 认证用户名（邮箱地址）
     */
    private final String username;

    /**
     * 授权码或密码
     */
    private final String password;

    /**
     * 额外 JavaMail 属性（建议只读使用）；内部保存为防御性拷贝
     */
    private final Properties extra;

    /**
     * 保存邮件发送所需的上下文属性。
     *
     * @param host 服务主机
     * @param port 连接端口
     * @param ssl 是否启用加密连接
     * @param username 登录账号
     * @param password 登录凭证
     * @param extra 扩展参数
     */
    public EmailContext(String host, int port, boolean ssl, String username, String password, Properties extra) {
        this.host = host;
        this.port = port;
        this.ssl = ssl;
        this.username = username;
        this.password = password;
        Properties copy = new Properties();
        Optional.ofNullable(extra).ifPresent(copy::putAll);
        this.extra = copy;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public boolean isSsl() {
        return ssl;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    /**
     * 读取邮件上下文扩展值。
     *
     * @return 扩展属性的防御性拷贝，避免调用方修改内部状态
     */
    public Properties getExtra() {
        Properties copy = new Properties();
        Optional.ofNullable(extra).ifPresent(copy::putAll);
        return copy;
    }
}
