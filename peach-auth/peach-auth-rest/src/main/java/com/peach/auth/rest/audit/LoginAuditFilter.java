package com.peach.auth.rest.audit;

import com.peach.common.constant.PubCommonConst;
import com.peach.common.constant.AuthApiConstant;

import com.peach.auth.service.support.LoginAuditContext;
import com.peach.auth.service.support.LoginSessionCoordinator;
import com.peach.auth.service.support.LoginAuditProperties;
import com.peach.auth.service.support.LoginLogWriter;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.StringUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.Map;

/**
 * 认证请求审计边界：不读取请求体，仅采集白名单元数据；审计故障不改变认证返回。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 20:00
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Order(Ordered.LOWEST_PRECEDENCE - 20)
public class LoginAuditFilter extends OncePerRequestFilter {

    private final LoginLogWriter writer;
    private final LoginAuditProperties properties;
    /**
     * 需要记录登录审计的请求路径。
     */
    private static final Map<String, String> EVENTS_BY_PATH = Map.of(
            AuthApiConstant.ROOT + AuthApiConstant.LOGIN, "LOGIN",
            AuthApiConstant.ROOT + AuthApiConstant.LOGOUT, "LOGOUT",
            AuthApiConstant.ROOT + AuthApiConstant.CHECK_CAPTCHA, "CAPTCHA");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !PubCommonConst.REQUEST_POST.equals(request.getMethod()) || !EVENTS_BY_PATH.containsKey(path(request));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String event = EVENTS_BY_PATH.get(path(request));
        String previousTrace = MDC.get("traceId");
        String trace = previousTrace;
        if (trace == null || !trace.matches("[0-9a-fA-F]{16,32}")) {
            trace = UniqueIdFacade.generateUuid();
        }
        LoginAuditContext.begin(event, sourceIp(request), browser(request.getHeader(PubCommonConst.USER_AGENT)), trace);
        MDC.put("traceId", trace);
        if ("CAPTCHA".equals(event)) {
            LoginAuditContext.reason("CAPTCHA_FAILED");
        }

        try {
            chain.doFilter(request, response);
        } catch (IOException | ServletException | RuntimeException ex) {
            LoginAuditContext.reason("INTERNAL_ERROR");
            throw ex;
        } finally {
            try {
                var row = LoginAuditContext.finish();
                // 等待用户确认属于登录中间步骤，不能记为一次登录失败。
                if (row != null && !LoginSessionCoordinator.CONFIRM_REQUIRED.equals(row.getReasonCode())
                        && !("CAPTCHA".equals(event) && "SUCCESS".equals(row.getResult()))) {
                    writer.save(row);
                }
            } catch (RuntimeException ex) {
                log.error("Login audit write failed, errorType={}", ex.getClass().getSimpleName());
            } finally {
                LoginAuditContext.clear();
                if (previousTrace == null) {
                    MDC.remove("traceId");
                } else {
                    MDC.put("traceId", previousTrace);
                }
            }
        }
    }

    private static String path(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }

    /**
     * 只从显式信任的直连代理解析转发链，并从右向左剥离可信跳点；不解析主机名。
     */
    public String sourceIp(HttpServletRequest request) {
        String current = request.getRemoteAddr();
        if (!properties.getTrustedProxies().contains(current)) {
            return safeIp(current);
        }

        String forwarded = request.getHeader(PubCommonConst.HEADER_FORWARDED_FOR);
        if (forwarded == null || forwarded.length() > 1024) {
            return safeIp(current);
        }

        String[] hops = forwarded.split(",");
        for (int i = hops.length - 1; i >= 0 && properties.getTrustedProxies().contains(current); i--) {
            String candidate = StringUtil.trim(hops[i]);
            if ("unknown".equals(safeIp(candidate))) {
                return safeIp(request.getRemoteAddr());
            }
            current = candidate;
        }
        return safeIp(current);
    }

    /**
     * 为登录审计提取可安全记录的客户端地址。
     *
     * @param value 待处理的值
     * @return 可记录的地址
     */
    private static String safeIp(String value) {
        if (value == null || !value.matches("[0-9a-fA-F:.]{1,45}")) {
            return "unknown";
        }
        if (!value.contains(":") && !value.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}")) {
            return "unknown";
        }

        try {
            return InetAddress.getByName(value).getHostAddress();
        } catch (UnknownHostException ex) {
            return "unknown";
        }
    }

    /**
     * 从请求信息识别浏览器类型。
     *
     * @param value 待处理的值
     * @return 浏览器标识
     */
    private static String browser(String value) {
        String ua = value == null ? "" : value.substring(0, Math.min(value.length(), 1024)).toLowerCase(Locale.ROOT);
        String family = ua.contains("edg/") ? "Edge"
                : ua.contains("firefox/") ? "Firefox"
                : ua.contains("chrome/") ? "Chrome"
                : ua.contains("safari/") ? "Safari"
                : "Other";
        String os = ua.contains("android") ? "Android"
                : ua.contains("iphone") || ua.contains("ipad") ? "iOS"
                : ua.contains("windows") ? "Windows"
                : ua.contains("macintosh") ? "macOS"
                : ua.contains("linux") ? "Linux"
                : "Other";
        return family + " / " + os;
    }
}
