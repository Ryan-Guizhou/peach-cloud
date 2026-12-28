package com.peach.message.config;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpLogic;
import cn.dev33.satoken.stp.StpUtil;
import com.peach.common.constant.SaTokenConstant;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import com.peach.satoken.support.UserContextSupport;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Hooks;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.concurrent.ConcurrentLinkedQueue;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * 验证响应式线程切换、并发请求隔离和凭证机构恢复。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 19:30
 */
class MessageUserContextWebFilterTest {

    /**
     * 验证并发请求在线程切换后保持各自机构，完成后不泄漏线程身份。
     */
    @Test void concurrentRequestsRetainTheirOwnOrganizationAndClearWorkerState() {
        var accessor = new MessageUserContextAccessor();
        var worker = Schedulers.newSingle("message-context-test");
        accessor.afterPropertiesSet();
        Hooks.enableAutomaticContextPropagation();
        try {
            var filter = spy(new MessageUserContextWebFilter(mock(UserContextSupport.class), accessor));
            var observed = new ConcurrentLinkedQueue<String>();
            for (int index = 0; index < 12; index++) {
                var actor = new UserContext();
                actor.setOrgId("org-" + index);
                doReturn(actor).when(filter).loadContext("request-" + index);
            }
            Flux.range(0, 12).flatMap(index -> {
                String token = "request-" + index;
                String org = "org-" + index;
                var exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/message/pageList")
                        .header("Authorization", token));
                return filter.filter(exchange, request -> Mono.delay(Duration.ofMillis(2), worker)
                        .doOnNext(ignored -> {
                            assertEquals(org, SecurityContextHolder.currentOrgId());
                            observed.add(org);
                        }).then());
            }).blockLast(Duration.ofSeconds(10));
            assertEquals(12, observed.size());
            assertEquals(12, observed.stream().distinct().count());
            assertNull(SecurityContextHolder.get());
            assertNull(Mono.fromCallable(SecurityContextHolder::get).subscribeOn(worker).block());
        } finally {
            worker.dispose();
            Hooks.disableAutomaticContextPropagation();
            accessor.destroy();
            SecurityContextHolder.clear();
        }
    }

    /**
     * 验证身份无法恢复时，消息接口不会进入业务处理。
     */
    @Test void missingLoginContextNeverReachesBusinessCode() {
        var filter = spy(new MessageUserContextWebFilter(mock(UserContextSupport.class), new MessageUserContextAccessor()));
        doReturn(null).when(filter).loadContext("invalid");
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/message/pageList")
                .header("Authorization", "invalid"));
        assertThrows(ResponseStatusException.class, () -> filter.filter(exchange, request -> {
            fail("Unauthenticated request reached business code");
            return Mono.empty();
        }).block());
    }

    /**
     * 验证凭证绑定的机构优先于用户共享档案中的机构。
     */
    @Test void tokenSessionOrganizationOverridesSharedUserProfile() {
        var support = mock(UserContextSupport.class);
        var logic = mock(StpLogic.class);
        var session = mock(SaSession.class);
        var profile = new UserContext();
        profile.setUserId("user");
        profile.setOrgId("profile-org");
        profile.setOrgName("Profile organization");
        when(logic.getLoginIdByToken("token")).thenReturn("user");
        when(logic.getTokenSessionByToken("token", false)).thenReturn(session);
        when(session.getString(SaTokenConstant.TOKEN_SESSION_ORG_ID)).thenReturn("token-org");
        when(support.getUserContextByUserId("user")).thenReturn(profile);
        try (var stp = mockStatic(StpUtil.class)) {
            stp.when(StpUtil::getStpLogic).thenReturn(logic);
            var filter = new MessageUserContextWebFilter(support, new MessageUserContextAccessor());
            var actor = filter.loadContext("token");
            assertNotNull(actor);
            assertEquals("token-org", actor.getOrgId());
            assertNull(actor.getOrgName());
        }
    }
}
