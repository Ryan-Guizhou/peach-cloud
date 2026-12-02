package com.peach.satoken.filter;

import com.peach.common.constant.InternalEndpointPolicy;

import cn.dev33.satoken.stp.StpUtil;
import com.peach.common.constant.PlatformEndpointPolicy;
import com.peach.satoken.config.UserContextProperties;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import com.peach.satoken.security.SatokenEndpointMatcher;
import com.peach.satoken.support.UserContextSupport;
import com.peach.satoken.internal.TrustedServiceContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Servlet 业务服务的用户上下文过滤器。受保护请求从已认证令牌及对应范围的缓存恢复上下文，
 * 不允许用户级缓存改变当前租户机构，并在请求结束时清理线程上下文。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/10/10 15:30
 */
@Slf4j
public class UserContextFilter extends OncePerRequestFilter {

    private final UserContextProperties properties;

    private final UserContextSupport userContextSupport;

    private final SatokenEndpointMatcher endpointMatcher = new SatokenEndpointMatcher();

    /**
     * 创建当前用户上下文恢复过滤器。
     *
     * @param properties         用户上下文配置，包含公开端点白名单
     * @param userContextSupport Redis 用户上下文读取组件
     */
    public UserContextFilter(UserContextProperties properties, UserContextSupport userContextSupport) {
        this.properties = properties;
        this.userContextSupport = userContextSupport;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String method = request.getMethod();
        String path = request.getRequestURI();

        SecurityContextHolder.clear();

        if (InternalEndpointPolicy.requiresServiceIdentity(path)) {
            if (!TrustedServiceContext.isVerified()) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Verified service identity required");
                return;
            }
            filterChain.doFilter(request, response);
            return;
        }
        if (isPublic(method, path)) {
            log.debug("User context loading skipped for public endpoint, method={}, path={}", method, path);
            filterChain.doFilter(request, response);
            return;
        }

        Object loginId = StpUtil.getLoginIdDefaultNull();
        if (loginId == null) {
            log.warn("User context loading rejected because loginId is missing, method={}, path={}", method, path);
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Login required");
            return;
        }

        String userId = String.valueOf(loginId).trim();
        if (userId.isEmpty()) {
            log.warn("User context loading rejected because loginId is empty, method={}, path={}", method, path);
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Login required");
            return;
        }

        UserContext context = userContextSupport.getUserContextByUserId(userId);
        if (context == null) {
            log.warn("User context cache unavailable, userId={}, method={}, path={}", userId, method, path);
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Current user cache is unavailable");
            return;
        }

        // 平台令牌不得直连客户业务接口；租户令牌也不能进入独立平台治理入口。
        boolean platform = "PLATFORM".equals(context.getAuthDomain());
        if ((platform && !PlatformEndpointPolicy.allows(method, path))
                || (!platform && PlatformEndpointPolicy.isGovernancePath(path))) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Permission domain denied");
            return;
        }

        if (!userContextSupport.isApiAllowed(context, method, path)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "API permission denied");
            return;
        }
        context.setRequestPath(path);
        try {
            SecurityContextHolder.set(context);
            log.debug("User context loaded, userId={}, method={}, path={}", userId, method, path);
            filterChain.doFilter(request, response);
        } finally {
            SecurityContextHolder.clear();
            log.trace("SecurityContextHolder cleared, userId={}", userId);
        }
    }

    /**
     * 判断当前请求是否命中公开端点白名单。
     *
     * @param method HTTP 请求方法
     * @param path   Servlet 请求路径
     * @return 命中公开端点白名单时返回 {@code true}
     */
    private boolean isPublic(String method, String path) {
        return endpointMatcher.matches(properties.getPublicEndpoints(), method, path);
    }
}
