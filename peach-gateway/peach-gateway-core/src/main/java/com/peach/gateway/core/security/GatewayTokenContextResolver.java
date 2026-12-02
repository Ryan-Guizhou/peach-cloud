package com.peach.gateway.core.security;

import cn.dev33.satoken.reactor.context.SaReactorSyncHolder;
import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpUtil;
import com.peach.common.constant.SaTokenConstant;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import java.util.List;
import java.util.Collection;

/**
 * 从当前请求 Token Session 解析可信租户上下文，并在同一请求内复用解析结果。
 *
 * <p>Sa-Token DAO 通过 Lettuce 阻塞 API 读取 Token Session。读取和上下文绑定都在 boundedElastic 上完成，
 * 避免在 Netty EventLoop 中等待 Redis。解析结果存放在当前 ServerWebExchange 属性中，供认证和限流复用。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/06
 */
@Component
public class GatewayTokenContextResolver {

    private static final String EXCHANGE_ATTRIBUTE = "peach.gateway.token-context";

    /**
     * 解析当前请求凭证对应的租户上下文。
     *
     * @param exchange 当前请求上下文
     * @return 完整租户上下文；Token Session 缺失或上下文不完整时返回空信号
     */
    public Mono<GatewayTokenContext> resolve(ServerWebExchange exchange) {
        return Mono.defer(() -> {
            GatewayTokenContext cached = exchange.getAttribute(EXCHANGE_ATTRIBUTE);
            if (cached != null) {
                return Mono.just(cached);
            }

            return Mono.fromCallable(() -> {
                        SaReactorSyncHolder.setContext(exchange);
                        try {
                            String token = StpUtil.getTokenValue();
                            if (token == null || token.isBlank()) {
                                return null;
                            }
                            return StpUtil.getStpLogic().getTokenSessionByToken(token, false);
                        } finally {
                            SaReactorSyncHolder.clearContext();
                        }
                    })
                    .subscribeOn(Schedulers.boundedElastic())
                    .flatMap(session -> session == null ? Mono.empty() : toContext(session))
                    .doOnNext(context -> exchange.getAttributes().put(EXCHANGE_ATTRIBUTE, context));
        });
    }

    /**
     * 将 Sa-Token Session 转换为完整业务上下文。
     *
     * @param session Token Session
     * @return 完整上下文；租户、机构或有效上下文版本缺失时返回空信号
     */
    Mono<GatewayTokenContext> toContext(SaSession session) {
        return Mono.justOrEmpty(session)
                .flatMap(value -> {
                    String tenantId = normalize(value.getString(SaTokenConstant.TOKEN_SESSION_TENANT_ID));
                    String orgId = normalize(value.getString(SaTokenConstant.TOKEN_SESSION_ORG_ID));
                    String version = normalize(value.getString(SaTokenConstant.TOKEN_SESSION_CONTEXT_VERSION));
                    String userAuthVersion = value.getString(SaTokenConstant.TOKEN_SESSION_USER_AUTH_VERSION);
                    if (!isValidVersion(version) || !SaTokenConstant.isValidUserAuthVersion(userAuthVersion)) {
                        return Mono.empty();
                    }

                    String globalRevision = value.getString(SaTokenConstant.TOKEN_SESSION_GLOBAL_REVISION);
                    String tenantRevision = value.getString(SaTokenConstant.TOKEN_SESSION_TENANT_REVISION);
                    String ready = value.getString(SaTokenConstant.TOKEN_SESSION_SNAPSHOT_READY);
                    String validUntil = value.getString(SaTokenConstant.TOKEN_SESSION_AUTH_VALID_UNTIL);
                    Object apis = value.get(SaTokenConstant.TOKEN_SESSION_API_PERMISSIONS);
                    if (!"READY".equals(ready) || !validDeadline(validUntil) || !(apis instanceof Collection<?> resources)
                            || resources.size() > 5000 || resources.stream().anyMatch(item -> !(item instanceof String))) {
                        return Mono.empty();
                    }
                    List<String> permissions = resources.stream().map(String.class::cast).toList();
                    String domain = value.getString(SaTokenConstant.TOKEN_SESSION_AUTH_DOMAIN);
                    if ("PLATFORM".equals(domain)) {
                        String memberId = normalize(value.getString(SaTokenConstant.TOKEN_SESSION_MEMBER_ID));
                        String memberVersion = value.getString(SaTokenConstant.TOKEN_SESSION_MEMBER_VERSION);
                        if (tenantId != null || orgId != null || memberId == null
                                || !SaTokenConstant.isValidUserAuthVersion(memberVersion)) {
                            return Mono.empty();
                        }

                        return Mono.just(new GatewayTokenContext(null, null, userAuthVersion,
                                domain, memberId, memberVersion, globalRevision, null, permissions, validUntil, ready));
                    }

                    // 历史租户令牌只能按原有真实租户机构恢复，绝不能解释为平台身份。
                    if ((domain != null && !"TENANT".equals(domain)) || tenantId == null) {
                        return Mono.empty();
                    }

                    return Mono.just(new GatewayTokenContext(tenantId, orgId, userAuthVersion, "TENANT", null, null, globalRevision, tenantRevision, permissions, validUntil, ready));
                });
    }

    /**
     * 判断会话是否具有有效的上下文版本。
     * @param version 会话上下文版本
     * @return 正整数版本返回 true
     */
    private boolean validDeadline(String value) {
        try {
            return value != null && Long.parseLong(value) > System.currentTimeMillis();
        } catch (NumberFormatException exception) {
            return false;
        }
    }

    /**
     * 判断上下文版本是否为可解析的正整数。
     * @param version 会话上下文版本
     * @return 版本是否合法
     */
    private boolean isValidVersion(String version) {
        if (version == null) {
            return false;
        }
        try {
            return Long.parseLong(version) > 0;
        } catch (NumberFormatException exception) {
            return false;
        }
    }

    /**
     * 规范化上下文字段。
     * @param value 会话字段
     * @return 去除首尾空格的非空值
     */
    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
