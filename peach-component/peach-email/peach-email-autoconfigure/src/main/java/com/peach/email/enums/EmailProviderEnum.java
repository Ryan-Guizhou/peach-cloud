package com.peach.email.enums;

/**
 * 邮件Provider枚举。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */

public enum EmailProviderEnum {
    ALI("ali", "smtpdm.aliyun.com","465"),
    NETEASE_163("163", "smtp.163.com","465"),
    QQ("qq", "smtp.qq.com","465"),
    GMAIL("gmail", "smtp.gmail.com","465");

    private final String name;

    private final String smtpServer;

    private final String port;

    /**
     * 关联邮件提供者的枚举属性。
     *
     * @param name 配置名称
     * @param smtpServer 邮件服务器
     * @param port 连接端口
     */
    EmailProviderEnum(String name, String smtpServer,String port) {
        this.name = name;
        this.smtpServer = smtpServer;
        this.port = port;
    }

    public String getSmtpServer() {
        return smtpServer;
    }

    public String getPort() {
        return port;
    }

    public String getName() {
        return name;
    }


}
