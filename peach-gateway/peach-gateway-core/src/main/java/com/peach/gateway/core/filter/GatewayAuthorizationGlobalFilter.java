package com.peach.gateway.core.filter;

import com.peach.common.constant.InternalEndpointPolicy;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.exception.DisableServiceException;
import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import cn.dev33.satoken.exception.NotSafeException;
import cn.dev33.satoken.reactor.context.SaReactorSyncHolder;
import cn.dev33.satoken.stp.StpUtil;
import com.peach.common.constant.SaTokenConstant;
import com.peach.common.constant.PlatformEndpointPolicy;
import com.peach.gateway.core.GatewayRateLimitRedisConfiguration;
import com.peach.gateway.core.config.GatewaySaTokenProperties;
import com.peach.gateway.core.constant.GatewayConstant;
import com.peach.gateway.core.security.GatewaySecurityEndpointMatcher;
import com.peach.gateway.core.security.GatewayTokenContext;
import com.peach.gateway.core.security.GatewayTokenContextResolver;
import com.peach.gateway.core.support.GatewayFilterSupport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Indexed;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.Locale;

/**
 * 请求进入下游服务前校验 Sa-Token 登录态及 API 资源权限，公开端点按配置跳过。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/11 14:45
 */
@Slf4j
@Indexed
@Component
public class GatewayAuthorizationGlobalFilter implements GlobalFilter, Ordered {

    /** 请求路径分隔符。 */
    private static final String PATH_SEPARATOR = "/";

    private final GatewaySaTokenProperties properties;

    private final ReactiveStringRedisTemplate redisTemplate;

    private final GatewayTokenContextResolver tokenContextResolver;

    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    private final GatewaySecurityEndpointMatcher endpointMatcher = new GatewaySecurityEndpointMatcher();

    public GatewayAuthorizationGlobalFilter(GatewaySaTokenProperties properties,
                                            @Qualifier(GatewayRateLimitRedisConfiguration.REACTIVE_STRING_REDIS_TEMPLATE_BEAN_NAME)
                                            ObjectProvider<ReactiveStringRedisTemplate> redisTemplateProvider,
                                            GatewayTokenContextResolver tokenContextResolver) {
        this.properties = properties;
        this.redisTemplate = redisTemplateProvider.getIfAvailable();
        this.tokenContextResolver = tokenContextResolver;
    }


    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        String path = exchange.getRequest().getURI().getRawPath();
        String method = exchange.getRequest().getMethod().name();
        if (path == null || path.indexOf('%') >= 0 || path.contains("//") || path.contains("\\")
                || path.contains("/./") || path.contains("/../") || path.contains(";")
                || InternalEndpointPolicy.requiresServiceIdentity(path) || path.contains("/external/")) {
            return GatewayFilterSupport.writeError(exchange, HttpStatus.FORBIDDEN, "Invalid public service path");
        }
        ServerWebExchange sanitized = exchange.mutate().request(exchange.getRequest().mutate().headers(headers ->
                headers.keySet().removeIf(name -> name.toLowerCase(Locale.ROOT).startsWith("x-peach-service-")
                        || name.equalsIgnoreCase("X-Peach-Target-Tenant")
                        || name.equalsIgnoreCase("X-User-Id") || name.equalsIgnoreCase("X-Tenant-Id")
                        || name.equalsIgnoreCase("X-Org-Id"))).build()).build();
        if (endpointMatcher.matches(properties.getPublicEndpoints(), method, path)) {
            if (properties.isLogPath()) {
                log.info("Gateway authorization skipped, method={}, path={}", method, path);
            }
            return chain.filter(sanitized);
        }
        // 账号版本门禁不依赖API资源权限开关，受保护请求必须能读取Redis。
        if (redisTemplate == null) {
            log.warn("Gateway API permission store is unavailable");
            return GatewayFilterSupport.writeError(exchange, HttpStatus.SERVICE_UNAVAILABLE,
                    "Authorization service unavailable");
        }

        return Mono.fromCallable(() -> {
                    SaReactorSyncHolder.setContext(exchange);
                    try {
                        StpUtil.checkLogin();
                        return StpUtil.getLoginIdAsString();
                    } finally {
                        SaReactorSyncHolder.clearContext();
                    }
                })
                .subscribeOn(Schedulers.boundedElastic())
                .onErrorResume(exception -> handleAuthenticationError(exchange, method, path, exception)
                        .then(Mono.empty()))
                .flatMap(loginId -> checkApiPermission(loginId, method, path, exchange)
                        .flatMap(allowed -> Boolean.TRUE.equals(allowed)
                                ? chain.filter(sanitized)
                                : handlePermissionError(exchange, method, path)));
    }

    /**
     * 校验当前用户是否拥有 API 资源访问权限。
     *
     * @param loginId 当前登录 ID
     * @param method 请求方法
     * @param path 请求路径
     * @param exchange 当前网关交换上下文
     * @return 允许访问时返回 {@code true}
     */
    private Mono<Boolean> checkApiPermission(String loginId, String method, String path,
                                             ServerWebExchange exchange) {
        if (redisTemplate == null) {
            return Mono.just(false);
        }

        String resourceCode = buildApiResourceCode(method, path);
        if (isBlank(loginId) || isBlank(resourceCode)) {
            return Mono.just(false);
        }
        return tokenContextResolver.resolve(exchange)
                .flatMap(context -> checkRevisions(context)
                        .filter(Boolean.TRUE::equals)
                        .flatMap(ready -> checkApiPermissionForContext(loginId, context, resourceCode, method, path))
                        .filter(Boolean.TRUE::equals)
                        .flatMap(allowed -> checkRevisions(context)))
                .defaultIfEmpty(false)
                .onErrorResume(exception -> {
                    log.warn("Gateway API permission check failed, method={}, path={}, reason={}",
                            method, path, exception.getClass().getSimpleName());
                    return Mono.just(false);
                });
    }

    /**
     * 使用当前 Token Session 对应的业务上下文校验 API 资源权限。
     *
     * @param loginId 当前登录 ID
     * @param context 当前 Token Session 上下文
     * @param resourceCode 当前请求资源编码
     * @param method 请求方法
     * @param path 请求路径
     * @return 允许访问时返回 {@code true}
     */
    /** 在权限读取前后复核数据库版本读模型，阻断或缺失时拒绝。 */
    private Mono<Boolean> checkRevisions(GatewayTokenContext context) {
        if (context.globalRevision() == null || !context.globalRevision().matches("[0-9]+:[a-fA-F0-9]{32}")) {
            return Mono.just(false);
        }
        return redisTemplate.opsForValue().get(SaTokenConstant.AUTH_REVISION_PREFIX + "GLOBAL")
                .filter(context.globalRevision()::equals)
                .flatMap(value -> context.isPlatform() ? Mono.just(true)
                        : redisTemplate.opsForValue().get(SaTokenConstant.AUTH_REVISION_PREFIX + "TENANT:" + context.tenantId())
                            .map(current -> current.equals(context.tenantRevision())))
                .defaultIfEmpty(false);
    }

    /**
     * 结合令牌授权域和授权版本校验目标接口访问权限。
     * @param loginId 登录账号标识
     * @param context 当前令牌上下文
     * @param resourceCode 目标资源编码
     * @param method 请求方法
     * @param path 请求路径
     * @return 异步授权判定结果
     */
    private Mono<Boolean> checkApiPermissionForContext(String loginId, GatewayTokenContext context,
                                                        String resourceCode, String method, String path) {
        if (context.isPlatform()) {
            if (!PlatformEndpointPolicy.allows(method, path)
                    || !SaTokenConstant.isValidUserAuthVersion(context.userAuthVersion())
                    || !SaTokenConstant.isValidUserAuthVersion(context.memberVersion())) {
                return Mono.just(false);
            }

            String accountKey = SaTokenConstant.userAuthVersionKey(loginId);
            String platformKey = SaTokenConstant.platformContextCacheKey(loginId, context.memberId());
            return redisTemplate.opsForValue().get(accountKey)
                    .filter(context.userAuthVersion()::equals)
                    .flatMap(version -> redisTemplate.opsForValue().get(platformKey))
                    .filter(context.memberVersion()::equals)
                    .flatMap(version -> redisTemplate.opsForValue().get(accountKey))
                    .filter(context.userAuthVersion()::equals)
                    .flatMap(version -> PlatformEndpointPolicy.isAccountOperation(method, path) ? Mono.just(true)
                            : Mono.just(context.apiPermissions().stream().anyMatch(candidate -> apiResourceMatches(candidate, method, path))))
                    .defaultIfEmpty(false);
        }
        if (PlatformEndpointPolicy.isGovernancePath(path)) {
            return Mono.just(false);
        }

        String key = SaTokenConstant.userApiResourceCacheKey(
                loginId, context.tenantId(), context.orgId());
        String contextKey = SaTokenConstant.userContextCacheKey(
                loginId, context.tenantId(), context.orgId());
        String versionKey = SaTokenConstant.userAuthVersionKey(loginId);
        // 旧账号版本、缺失版本、阻断均拒绝；资源权限关闭时也不得跳过身份版本门禁。
        if (!SaTokenConstant.isValidUserAuthVersion(context.userAuthVersion())) {
            return Mono.just(false);
        }

        return redisTemplate.opsForValue().get(versionKey)
                .filter(context.userAuthVersion()::equals)
                .flatMap(version -> redisTemplate.hasKey(contextKey))
                .filter(Boolean.TRUE::equals)
                .flatMap(ready -> {
                    if (PlatformEndpointPolicy.isAccountOperation(method, path)) {
                        return Mono.just(true);
                    }
                    return Mono.just(context.apiPermissions().stream()
                            .anyMatch(candidate -> apiResourceMatches(candidate, method, path)));
                })
                .filter(Boolean.TRUE::equals)
                .flatMap(allowed -> redisTemplate.opsForValue().get(versionKey)
                        .map(context.userAuthVersion()::equals))
                .defaultIfEmpty(false);
    }

    /**
     * 构建 API 资源编码。
     *
     * @param method 请求方法
     * @param path 请求路径
     * @return API 资源编码
     */
    private String buildApiResourceCode(String method, String path) {
        if (isBlank(method) || isBlank(path)) {
            return "";
        }
        String normalizedPath = path.trim();
        if (!normalizedPath.startsWith(PATH_SEPARATOR)) {
            normalizedPath = PATH_SEPARATOR + normalizedPath;
        }
        return method.trim().toUpperCase(Locale.ENGLISH) + ":" + normalizedPath;
    }

    /**
     * 判断已授权 API 资源编码是否匹配当前请求。
     *
     * @param resourceCode 已授权 API 资源编码
     * @param method 当前请求方法
     * @param path 当前请求路径
     * @return 匹配时返回 {@code true}
     */
    private boolean apiResourceMatches(String resourceCode, String method, String path) {
        if (isBlank(resourceCode) || isBlank(method) || isBlank(path)) {
            return false;
        }
        int separator = resourceCode.indexOf(':');
        if (separator <= 0 || separator >= resourceCode.length() - 1) {
            return false;
        }
        String resourceMethod = resourceCode.substring(0, separator).trim().toUpperCase(Locale.ENGLISH);
        String resourcePath = resourceCode.substring(separator + 1).trim();
        if (!"ANY".equals(resourceMethod) && !resourceMethod.equals(method.trim().toUpperCase(Locale.ENGLISH))) {
            return false;
        }
        String normalizedPath = path.trim();
        if (!normalizedPath.startsWith(PATH_SEPARATOR)) {
            normalizedPath = PATH_SEPARATOR + normalizedPath;
        }
        if (!resourcePath.startsWith(PATH_SEPARATOR)) {
            resourcePath = PATH_SEPARATOR + resourcePath;
        }
        return pathMatcher.match(resourcePath, normalizedPath);
    }

    /**
     * 处理 API 权限不足响应。
     *
     * @param exchange 当前网关交换上下文
     * @param method 请求方法
     * @param path 请求路径
     * @return 响应写入完成信号
     */
    private Mono<Void> handlePermissionError(ServerWebExchange exchange, String method, String path) {
        String requestId = exchange.getRequest().getHeaders().getFirst(GatewayConstant.REQUEST_ID_HEADER);
        log.warn("Gateway API permission rejected, requestId={}, method={}, path={}",
                requestId, method, path);
        return GatewayFilterSupport.writeError(exchange, HttpStatus.FORBIDDEN, "Permission denied");
    }

    /**
     * 处理认证异常并写入安全错误响应。
     *
     * @param exchange 当前网关交换上下文
     * @param method 请求方法
     * @param path 请求路径
     * @param e 认证异常
     * @return 响应写入完成信号
     */
    private Mono<Void> handleAuthenticationError(ServerWebExchange exchange, String method,
                                                String path, Throwable e) {
        HttpStatus status = resolveStatus(e);
        String requestId = exchange.getRequest().getHeaders().getFirst(GatewayConstant.REQUEST_ID_HEADER);
        log.warn("Gateway authorization rejected, requestId={}, method={}, path={}, status={}, reason={}, detail={}",
                requestId, method, path, status.value(), e.getClass().getSimpleName(),
                resolveAuthenticationRejectDetail(exchange, e));
        return GatewayFilterSupport.writeError(exchange, status, resolveMessage(e));
    }

    /**
     * 提取认证拒绝的诊断类型及请求头存在性，不输出凭证值。
     * @param exchange 当前网关交换上下文
     * @param e 认证异常
     * @return 不包含令牌值的诊断信息
     */
    private String resolveAuthenticationRejectDetail(ServerWebExchange exchange, Throwable e) {
        if (e instanceof NotLoginException notLoginException) {
            String tokenName = StpUtil.getTokenName();
            boolean configuredHeaderExists = exchange.getRequest().getHeaders().containsKey(tokenName);
            boolean authorizationHeaderExists = exchange.getRequest().getHeaders().containsKey("Authorization");
            return "type=" + notLoginException.getType()
                    + ", code=" + notLoginException.getCode()
                    + ", tokenName=" + tokenName
                    + ", configuredHeaderExists=" + configuredHeaderExists
                    + ", authorizationHeaderExists=" + authorizationHeaderExists
                    + ", saTokenDao=" + SaManager.getSaTokenDao().getClass().getName();
        }
        return e.getClass().getSimpleName();
    }

    /**
     * 将认证异常映射为 HTTP 状态码。
     *
     * @param e 认证异常
     * @return HTTP 状态码
     */
    private HttpStatus resolveStatus(Throwable e) {
        if (e instanceof NotLoginException) {
            return HttpStatus.UNAUTHORIZED;
        }
        if (e instanceof NotPermissionException || e instanceof NotRoleException || e instanceof NotSafeException
                || e instanceof DisableServiceException) {
            return HttpStatus.FORBIDDEN;
        }
        if (e instanceof RedisConnectionFailureException) {
            return HttpStatus.SERVICE_UNAVAILABLE;
        }
        return HttpStatus.INTERNAL_SERVER_ERROR;
    }

    /**
     * 将认证异常映射为安全的客户端错误信息。
     *
     * @param e 认证异常
     * @return 客户端错误信息
     */
    private String resolveMessage(Throwable e) {
        if (e instanceof NotLoginException) {
            return "Authentication required";
        }
        if (e instanceof NotPermissionException) {
            return "Permission denied";
        }
        if (e instanceof NotRoleException) {
            return "Role permission denied";
        }
        if (e instanceof NotSafeException) {
            return "Secondary authentication required";
        }
        if (e instanceof DisableServiceException) {
            return "Account access restricted";
        }
        if (e instanceof RedisConnectionFailureException) {
            return "Authentication service unavailable";
        }
        return "Authentication service error";
    }

    /**
     * 判断字符串是否为空。
     *
     * @param value 待检查字符串
     * @return 为空时返回 {@code true}
     */
    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    @Override
    public int getOrder() {
        return -200;
    }
}
