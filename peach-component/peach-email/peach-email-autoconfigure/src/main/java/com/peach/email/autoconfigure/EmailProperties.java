package com.peach.email.autoconfigure;

import com.peach.email.constant.EmailConstant;
import com.peach.email.enums.MailProviderEnum;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * 邮件配置属性。
 *
 * <p>未配置 {@code peach.email.default-provider} 时默认使用 QQ 邮箱。提供商主机、端口和
 * 加密方式在未显式配置时由 {@link MailProviderEnum} 补齐，账号与授权码必须由部署环境提供。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/9 15:13
 */
@ConfigurationProperties(prefix = "peach.email")
public class EmailProperties {

    /**
     * 默认提供商名称，用于自动发送时的首选路由；未配置时使用 QQ。
     */
    private String defaultProvider = MailProviderEnum.defaultProvider().getCode();

    /**
     * 提供商配置。key 为自定义别名，value 为账号与连接参数。
     */
    private Map<String, Provider> providers = new HashMap<String, Provider>();

    /**
     * 重试策略，不配置则采用默认：最多 3 次、200ms 指数退避。
     */
    private Retry retry = new Retry();

    /**
     * 原子幂等存储容量与结果保留时间。
     */
    private Idempotency idempotency = new Idempotency();

    /**
     * 定时发送配置。
     */
    private Schedule schedule = new Schedule();

    /**
     * 获取默认提供商名称。
     *
     * @return 默认提供商别名
     */
    public String getDefaultProvider() {
        return defaultProvider;
    }

    public void setDefaultProvider(String defaultProvider) {
        this.defaultProvider = defaultProvider;
    }

    public Map<String, Provider> getProviders() {
        return providers;
    }

    public void setProviders(Map<String, Provider> providers) {
        this.providers = providers;
    }

    public Retry getRetry() {
        return retry;
    }

    public void setRetry(Retry retry) {
        this.retry = retry;
    }

    public Idempotency getIdempotency() {
        return idempotency;
    }

    public void setIdempotency(Idempotency idempotency) {
        this.idempotency = idempotency;
    }

    public Schedule getSchedule() {
        return schedule;
    }

    public void setSchedule(Schedule schedule) {
        this.schedule = schedule;
    }

    /**
     * 邮件幂等记录的本地驻留配置。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/11/11 13:31
     */
    public static class Idempotency {

        /**
         * 幂等记录的保留时间，到期后允许重新认领。
         */
        private Duration retention = Duration.ofHours(24);

        public Duration getRetention() {
            return retention;
        }

        public void setRetention(Duration retention) {
            this.retention = retention;
        }
    }

    /**
     * 定时发送配置。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/30 17:30
     */
    public static class Schedule {

        /**
         * 是否装配默认的进程内延迟投递调度器。
         */
        private boolean enabled = true;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }

    /**
     * 单个提供商的账号与连接参数。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2025/12/9 23:10
     */
    public static class Provider {

        /**
         * 绑定的内置服务商编码，例如 qq、ali、163、126、gmail；未配置时按别名同名匹配。
         */
        private String provider;

        /**
         * 认证用户名，通常为完整邮箱地址。
         */
        private String username;

        /**
         * 邮箱授权码或应用专用密码，不是登录密码。
         */
        private String password;

        /**
         * 默认发件人地址；未配置时取 {@code username}。
         */
        private String from;

        /**
         * SMTP 主机名；未配置时取内置服务商默认主机。
         */
        private String host;

        /**
         * SMTP 端口；未配置时取内置服务商默认端口。
         */
        private Integer port;

        /**
         * 是否使用隐式 SSL；{@code false} 表示 STARTTLS。
         */
        private Boolean ssl;

        /**
         * 路由优先级，值越小越优先。
         */
        private Integer priority;

        /**
         * 获取绑定的内置服务商编码。
         *
         * @return 内置服务商编码，允许为空
         */
        public String getProvider() {
            return provider;
        }

        public void setProvider(String provider) {
            this.provider = provider;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public String getFrom() {
            return from;
        }

        public void setFrom(String from) {
            this.from = from;
        }

        public String getHost() {
            return host;
        }

        public void setHost(String host) {
            this.host = host;
        }

        public Integer getPort() {
            return port;
        }

        public void setPort(Integer port) {
            this.port = port;
        }

        public Boolean getSsl() {
            return ssl;
        }

        public void setSsl(Boolean ssl) {
            this.ssl = ssl;
        }

        public Integer getPriority() {
            return priority;
        }

        public void setPriority(Integer priority) {
            this.priority = priority;
        }
    }

    /**
     * 邮件重发次数及退避间隔。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2025/12/9 23:10
     */
    public static class Retry {

        /**
         * 最大尝试次数，含首次发送。
         */
        private Integer maxAttempts = EmailConstant.DEFAULT_MAX_ATTEMPTS;

        /**
         * 基准延迟毫秒，指数退避：delay = base * 2^(attempt-1)。
         */
        private Long baseDelayMillis = EmailConstant.DEFAULT_BASE_DELAY_MILLIS;

        public Integer getMaxAttempts() {
            return maxAttempts;
        }

        public void setMaxAttempts(Integer maxAttempts) {
            this.maxAttempts = maxAttempts;
        }

        public Long getBaseDelayMillis() {
            return baseDelayMillis;
        }

        public void setBaseDelayMillis(Long baseDelayMillis) {
            this.baseDelayMillis = baseDelayMillis;
        }
    }
}
