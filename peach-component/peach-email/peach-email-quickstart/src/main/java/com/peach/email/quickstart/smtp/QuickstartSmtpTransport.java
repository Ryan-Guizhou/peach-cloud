package com.peach.email.quickstart.smtp;

import com.peach.email.smtp.AbstractTransport;

/**
 * 自定义 SMTP 名称的 SPI 示例；连接和凭据由 Nacos 的同名 provider 提供。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
public class QuickstartSmtpTransport extends AbstractTransport {

    public QuickstartSmtpTransport() {
        super("quickstart-smtp");
    }
}
