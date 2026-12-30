package com.peach.email.autoconfigure;

import com.peach.email.core.EmailContext;
import com.peach.email.enums.MailProviderEnum;
import com.peach.email.router.ProviderRouter;
import com.peach.email.smtp.SmtpTransport;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.Properties;

/**
 * 将 {@link EmailProperties} 中的提供商配置解析为可发送的注册项。
 *
 * <p>解析顺序固定：先按 {@code provider} 字段绑定内置元数据，未绑定时按别名同名匹配，
 * 仍未匹配则要求显式提供 {@code host}。缺省主机、端口与加密方式始终来自
 * {@link MailProviderEnum}，因此新增内置服务商只需增加枚举项。</p>
 *
 * <p>只有同时提供用户名与授权码的提供商才会被注册为发送候选；缺少凭据的条目记录告警后跳过，
 * 避免用空凭据参与故障转移并白等一轮连接超时。全部条目都不可用时不会阻塞应用启动，
 * 而是在发送时返回明确的永久失败。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 17:00
 */
@Slf4j
public final class EmailProviderRegistrar {

    private EmailProviderRegistrar() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 按配置注册全部可用提供商。
     *
     * @param router 目标路由器
     * @param properties 邮件配置
     * @return 实际注册的提供商数量
     */
    static int register(ProviderRouter router, EmailProperties properties) {
        Map<String, EmailProperties.Provider> providers = properties.getProviders();
        if (providers == null || providers.isEmpty()) {
            log.warn("No peach.email.providers configured; email sending is unavailable until credentials are provided");
            return 0;
        }
        int registered = 0;
        for (Map.Entry<String, EmailProperties.Provider> entry : providers.entrySet()) {
            String name = entry.getKey();
            EmailProperties.Provider provider = entry.getValue();
            if (provider == null) {
                log.warn("Email provider has no configuration, provider={}, skipped", name);
                continue;
            }
            if (isBlank(provider.getUsername()) || isBlank(provider.getPassword())) {
                log.warn("Email provider is missing username or password, provider={}, skipped", name);
                continue;
            }
            EmailContext context = buildContext(name, provider);
            router.register(name, new SmtpTransport(name), context, provider.getPriority());
            registered++;
        }
        if (registered == 0) {
            log.warn("No email provider has complete credentials; email sending will fail until configured");
        }
        return registered;
    }

    /**
     * 解析单个提供商的连接上下文。
     *
     * @param name 提供商别名
     * @param provider 提供商配置
     * @return 连接上下文
     */
    static EmailContext buildContext(String name, EmailProperties.Provider provider) {
        MailProviderEnum builtIn = resolveBuiltIn(name, provider);
        String host = firstNonBlank(provider.getHost(), builtIn.getHost());
        if (isBlank(host)) {
            throw new IllegalArgumentException("Email provider [" + name
                    + "] requires an explicit host when no built-in provider matches");
        }
        int port = provider.getPort() != null ? provider.getPort() : builtIn.getPort();
        boolean ssl = provider.getSsl() != null ? provider.getSsl() : builtIn.isSsl();
        return new EmailContext(host, port, ssl,
                provider.getUsername(), provider.getPassword(), new Properties());
    }

    /**
     * 解析发件人地址，未配置时回退到认证用户名。
     *
     * @param provider 提供商配置
     * @return 发件人地址
     */
    static String resolveFrom(EmailProperties.Provider provider) {
        return firstNonBlank(provider.getFrom(), provider.getUsername());
    }

    /**
     * 确定提供商绑定的内置元数据。
     *
     * @param name 提供商别名
     * @param provider 提供商配置
     * @return 内置服务商；无法匹配时返回 {@link MailProviderEnum#CUSTOM}
     */
    private static MailProviderEnum resolveBuiltIn(String name, EmailProperties.Provider provider) {
        return MailProviderEnum.resolve(provider.getProvider())
                .or(() -> MailProviderEnum.resolve(name))
                .orElse(MailProviderEnum.CUSTOM);
    }

    /**
     * 返回首个非空白值。
     *
     * @param values 候选值
     * @return 首个非空白值；全部空白时返回 {@code null}
     */
    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (!isBlank(value)) {
                return value;
            }
        }
        return null;
    }

    /**
     * 判断字符串是否为空白。
     *
     * @param value 待判断值
     * @return 为 {@code null} 或空白时返回 {@code true}
     */
    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
