package com.peach.email.constant;

/**
 * 邮件模块常量。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/9 15:41
 */
public final class EmailConstant {

    private EmailConstant() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 邮件投递默认最大尝试次数。
     */
    public static final Integer DEFAULT_MAX_ATTEMPTS = 3;

    /**
     * 邮件重试初始延迟（毫秒）。
     */
    public static final Long DEFAULT_BASE_DELAY_MILLIS = 200L;

    /**
     * 邮件操作的默认时长（毫秒）。
     */
    public static final Long DEFAULT_DURATION_MILLIS = 0L;

    /**
     * SMTP 认证开关属性名。
     */
    public static final String MAIL_SMTP_AUTH = "mail.smtp.auth";

    /**
     * SMTP 认证默认开关。
     */
    public static final String DEFAULT_MAIL_SMTP_AUTH = "true";

    /**
     * SMTP 服务主机属性名。
     */
    public static final String MAIL_SMTP_HOST = "mail.smtp.host";

    /**
     * SMTP 服务端口属性名。
     */
    public static final String MAIL_SMTP_PORT = "mail.smtp.port";

    /**
     * SMTP 隐式 SSL 开关属性名。
     */
    public static final String MAIL_SMTP_SSL_ENABLE = "mail.smtp.ssl.enable";

    /**
     * SMTP 隐式 SSL 默认开关。
     */
    public static final String DEFAULT_MAIL_SMTP_SSL_ENABLE = "true";

    /**
     * SMTP 服务端证书身份校验属性名，必须开启以抵御中间人攻击。
     */
    public static final String MAIL_SMTP_SSL_CHECK_SERVER_IDENTITY = "mail.smtp.ssl.checkserveridentity";

    /**
     * SMTP 服务端证书身份校验默认开关。
     */
    public static final String DEFAULT_MAIL_SMTP_SSL_CHECK_SERVER_IDENTITY = "true";

    /**
     * SMTP STARTTLS 开关属性名。
     */
    public static final String MAIL_SMTP_STARTTLS_ENABLE = "mail.smtp.starttls.enable";

    /**
     * SMTP STARTTLS 默认开关。
     */
    public static final String DEFAULT_MAIL_SMTP_STARTTLS_ENABLE = "true";

    /**
     * SMTP STARTTLS 强制要求属性名，未协商成功时直接失败而不是明文回退。
     */
    public static final String MAIL_SMTP_STARTTLS_REQUIRED = "mail.smtp.starttls.required";

    /**
     * SMTP STARTTLS 强制要求默认开关。
     */
    public static final String DEFAULT_MAIL_SMTP_STARTTLS_REQUIRED = "true";

    /**
     * SMTP 建连超时属性名。
     */
    public static final String MAIL_SMTP_CONNECTIONTIMEOUT = "mail.smtp.connectiontimeout";

    /**
     * 默认建连时限（毫秒）。
     */
    public static final String DEFAULT_MAIL_SMTP_CONNECTIONTIMEOUT = "10000";

    /**
     * SMTP 读取超时属性名。
     */
    public static final String MAIL_SMTP_TIMEOUT = "mail.smtp.timeout";

    /**
     * 默认读取时限（毫秒）。
     */
    public static final String DEFAULT_MAIL_SMTP_TIMEOUT = "30000";

    /**
     * SMTP 写入超时属性名。
     */
    public static final String MAIL_SMTP_WRITETIMEOUT = "mail.smtp.writetimeout";

    /**
     * 默认写入时限（毫秒）。
     */
    public static final String DEFAULT_MAIL_SMTP_WRITETIMEOUT = "30000";

    /**
     * 邮件模板资源目录。
     */
    public static final String TEMPLATES_PATH = "templates";

    /**
     * 读取邮件模板使用的编码。
     */
    public static final String TEMPLATES_ENCODING = "UTF-8";
}
