package com.peach.satoken.autoconfigure;

import java.util.Set;

import org.springframework.beans.factory.ObjectProvider;

import org.springframework.beans.factory.InitializingBean;

import com.peach.common.constant.InternalEndpointPolicy;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.same.SaSameUtil;
import com.peach.satoken.config.PeachSaTokenProperties;
import com.peach.satoken.filter.UserContextFilter;
import com.peach.satoken.config.UserContextProperties;
import com.peach.satoken.security.SatokenEndpointMatcher;
import com.peach.satoken.support.UserContextSupport;
import com.peach.satoken.support.ButtonPermissionService;
import com.peach.satoken.internal.TrustedServiceContext;
import com.peach.satoken.data.DataAuthorizationProvider;
import com.peach.satoken.data.AuthorizationWriteGuard;
import org.springframework.jdbc.core.JdbcTemplate;
import javax.sql.DataSource;
import com.peach.satoken.data.RemoteDataAuthorizationProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.satoken.internal.TrustedServiceFilter;
import org.springframework.core.env.Environment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * PeachSa令牌Web自动配置。
 * <p>负责注册业务服务侧 Same-Token 拦截器和当前用户上下文恢复过滤器。请求 ID 已统一由
 * {@code peach-observability-starter} 管理，Sa-Token 不再注册重复过滤器。该配置只在
 * Servlet Web 应用中生效，响应式网关不依赖该自动配置。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/10/10 15:30
 */
@Slf4j
@AutoConfiguration(afterName = {"org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration",
        "org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration"})
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass({SaInterceptor.class, WebMvcConfigurer.class})
@EnableConfigurationProperties({PeachSaTokenProperties.class, UserContextProperties.class})
public class PeachSaTokenWebAutoConfiguration {

    /** 正式业务服务不能通过关闭开关退化为无上下文或无凭证检查。 */
    @Bean
    public InitializingBean securityConfigurationGuard(
            Environment environment, ObjectProvider<StringRedisTemplate> redis) {
        return () -> {
            String application = environment.getProperty("spring.application.name", "");
            if (Set.of("peach-auth", "peach-setting", "peach-fileservice", "peach-message",
                    "peach-monitor", "peach-scheduled", "peach-generator").contains(application)
                    && (!environment.getProperty("peach.satoken.user-context.enabled", Boolean.class, true)
                    || !environment.getProperty("peach.satoken.same-token.enabled", Boolean.class, true)
                    || redis.getIfAvailable() == null)) {
                throw new IllegalStateException("Business services require user context, Same-Token and Redis authorization");
            }
        };
    }

    /** 有界内部请求验签先于用户上下文恢复。 */
    @Bean
    @ConditionalOnBean(StringRedisTemplate.class)
    public FilterRegistrationBean<TrustedServiceFilter> trustedServiceFilter(Environment environment,
                                                                            StringRedisTemplate redis) {
        FilterRegistrationBean<TrustedServiceFilter> registration =
                new FilterRegistrationBean<>(new TrustedServiceFilter(environment, redis));
        registration.setName("peachTrustedServiceFilter");
        registration.setOrder(-10);
        return registration;
    }

    /** 业务授权编译使用当前用户凭证，auth 自身使用本地实现。 */
    @Bean
    @ConditionalOnMissingBean(DataAuthorizationProvider.class)
    public DataAuthorizationProvider remoteDataAuthorizationProvider(Environment environment, ObjectMapper mapper) {
        return new RemoteDataAuthorizationProvider(environment, mapper);
    }

    @Bean
    @ConditionalOnBean(DataSource.class)
    @ConditionalOnMissingBean(AuthorizationWriteGuard.class)
    public AuthorizationWriteGuard authorizationWriteGuard(DataSource dataSource) {
        return new AuthorizationWriteGuard(new JdbcTemplate(dataSource));
    }

    @Bean
    @ConditionalOnBean(StringRedisTemplate.class)
    @ConditionalOnMissingBean(ButtonPermissionService.class)
    public ButtonPermissionService buttonPermissionService(StringRedisTemplate redis) {
        return new ButtonPermissionService(redis);
    }

    /**
     * 注册业务服务侧 Same-Token 拦截器。
     *
     * <p>公开端点与当前用户上下文过滤器使用同一套白名单；公开端点直接放行，
     * 非公开端点必须携带网关或可信服务注入的 Same-Token。</p>
     *
     * @param properties Sa-Token 扩展配置
     * @param userContextProperties 当前用户上下文与公开端点配置
     * @return MVC 拦截器配置
     */
    @Bean
    @ConditionalOnProperty(prefix = "peach.satoken.same-token", name = "enabled",
            havingValue = "true", matchIfMissing = true)
    public WebMvcConfigurer peachSaTokenWebMvcConfigurer(PeachSaTokenProperties properties,
                                                         UserContextProperties userContextProperties) {
        return new PeachSaTokenWebMvcConfigurer(properties, userContextProperties);
    }

    /**
     * 创建 Redis 用户上下文读取组件。
     *
     * @param stringRedisTemplate 字符串 Redis 模板
     * @return 用户上下文读取组件
     */
    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnBean(StringRedisTemplate.class)
    @ConditionalOnProperty(prefix = "peach.satoken.user-context", name = "enabled",
            havingValue = "true", matchIfMissing = true)
    public UserContextSupport userContextSupport(StringRedisTemplate stringRedisTemplate) {
        return new UserContextSupport(stringRedisTemplate);
    }

    /**
     * 创建当前用户上下文恢复过滤器。
     *
     * @param properties 当前用户上下文配置
     * @param userContextSupport 用户上下文读取组件
     * @return 当前用户上下文恢复过滤器
     */
    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnBean(UserContextSupport.class)
    @ConditionalOnProperty(prefix = "peach.satoken.user-context", name = "enabled",
            havingValue = "true", matchIfMissing = true)
    public UserContextFilter userContextFilter(UserContextProperties properties, UserContextSupport userContextSupport) {
        return new UserContextFilter(properties, userContextSupport);
    }

    /**
     * 注册当前用户上下文恢复过滤器。
     *
     * @param filter 当前用户上下文恢复过滤器
     * @return Servlet 过滤器注册对象
     */
    @Bean
    @ConditionalOnBean(UserContextFilter.class)
    public FilterRegistrationBean<UserContextFilter> userContextFilterRegistration(UserContextFilter filter) {
        FilterRegistrationBean<UserContextFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setName("peachUserContextFilter");
        registration.setOrder(0);
        return registration;
    }

    /**
     * PeachSa令牌WebMvcConfigurer。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/20 16:58
     */

    private static final class PeachSaTokenWebMvcConfigurer implements WebMvcConfigurer {

        private final PeachSaTokenProperties properties;

        private final UserContextProperties userContextProperties;

        private final SatokenEndpointMatcher endpointMatcher = new SatokenEndpointMatcher();

        private PeachSaTokenWebMvcConfigurer(PeachSaTokenProperties properties,
                                             UserContextProperties userContextProperties) {
            this.properties = properties;
            this.userContextProperties = userContextProperties;
        }

        @Override
        public void addInterceptors(InterceptorRegistry registry) {
            registry.addInterceptor(new SaInterceptor(handler -> {
                String path = SaHolder.getRequest().getRequestPath();
                String method = SaHolder.getRequest().getMethod();
                if (properties.getSameToken().isLogPath()) {
                    log.debug("Sa-Token same-token check entered, method={}, path={}", method, path);
                }
                if (endpointMatcher.matches(userContextProperties.getPublicEndpoints(), method, path)) {
                    if (properties.getSameToken().isLogPath()) {
                        log.debug("Sa-Token same-token check skipped for public endpoint, method={}, path={}",
                                method, path);
                    }
                    return;
                }
                if (InternalEndpointPolicy.requiresServiceIdentity(path) && TrustedServiceContext.isVerified()) {
                    return;
                }
                SaSameUtil.checkCurrentRequestToken();
            })).addPathPatterns("/**")
                    .excludePathPatterns(properties.getSameToken().getExcludePathPatterns());
        }
    }
}
