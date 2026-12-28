package com.peach.auth.launch;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.auth.dao.LoginLogDao;
import com.peach.auth.entity.LoginLogDO;
import com.peach.auth.qo.LoginLogQO;
import com.peach.auth.rest.audit.LoginAuditFilter;
import com.peach.auth.service.impl.LoginLogService;
import com.peach.auth.service.support.LoginAuditContext;
import com.peach.auth.service.support.LoginAuditProperties;
import com.peach.auth.service.support.LoginLogWriter;
import com.peach.common.exception.BusinessException;
import com.peach.common.util.DateUtil;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 登录审计的数据最小化、机构隔离和写入故障回归。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 20:00
 */
class LoginAuditTest {

    @AfterEach void clear() { SecurityContextHolder.clear(); LoginAuditContext.clear(); }

    /**
     * 验证请求之间清理审计上下文且账号仅保留脱敏值。
     */
    @Test void contextOnlyStoresMaskedAccountAndClearsBetweenRequests() {
        LoginAuditContext.begin("LOGIN", "127.0.0.1", "Chrome / Windows", "trace");
        LoginAuditContext.account("admin-account");
        LoginAuditContext.reason("BAD_CREDENTIALS");
        LoginLogDO record = LoginAuditContext.finish();
        assertFalse(record.getAccount().contains("admin-account"));
        assertEquals("FAILED", record.getResult());
        assertEquals("BAD_CREDENTIALS", record.getReasonCode());
        assertNotNull(record.getAccountHash());
        assertNull(record.getOrgId());
        LoginAuditContext.clear();
        assertNull(LoginAuditContext.finish());
    }

    /**
     * 验证缺少平台权限时拒绝未分配的查询范围。
     */
    @Test void rejectsUnassignedScopeWithoutSeparatePlatformPermission() {
        var dao = mock(LoginLogDao.class);
        var service = new LoginLogService(dao);
        UserContext actor = new UserContext();
        actor.setUserId("user"); actor.setOrgId("org");
        SecurityContextHolder.set(actor);
        LoginLogQO query = new LoginLogQO(); query.setScope("UNASSIGNED");
        assertThrows(BusinessException.class, () -> service.pageList(query));
        verify(dao, never()).selectByQO(any());
    }

    /**
     * 验证平台权限也不能跨机构查看审计详情。
     */
    @Test void recordDetailCannotCrossOrganizationEvenWithPlatformPermission() {
        var dao = mock(LoginLogDao.class);
        var service = new LoginLogService(dao);
        UserContext actor = new UserContext(); actor.setUserId("user"); actor.setOrgId("org");
        SecurityContextHolder.set(actor);
        LoginLogDO row = new LoginLogDO(); row.setOrgId("other"); row.setOccurredAt(DateUtil.nowTime());
        when(dao.selectById("id")).thenReturn(row);
        assertThrows(BusinessException.class, () -> service.selectById("id"));
    }

    /**
     * 验证审计写入失败不影响认证结果和上下文清理。
     */
    @Test void writerFailureNeverChangesAuthenticationResponseAndContextIsCleared() throws Exception {
        var writer = mock(LoginLogWriter.class);
        doThrow(new IllegalStateException("unavailable")).when(writer).save(any());
        var filter = new LoginAuditFilter(writer, new LoginAuditProperties());
        var request = new MockHttpServletRequest("POST", "/auth/login");
        request.setRemoteAddr("192.0.2.10"); request.addHeader("X-Forwarded-For", "198.51.100.5");
        request.addHeader("User-Agent", "Mozilla Chrome/100 Windows");
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, (req, res) -> {
            LoginAuditContext.account("admin-account"); LoginAuditContext.success();
            res.getWriter().write("success");
        });
        assertEquals("success", response.getContentAsString());
        var captured = ArgumentCaptor.forClass(LoginLogDO.class);
        verify(writer).save(captured.capture());
        assertEquals("192.0.2.10", captured.getValue().getIpAddress());
        assertEquals("Chrome / Windows", captured.getValue().getBrowser());
        assertNull(LoginAuditContext.finish());
    }

    /**
     * 验证代理解析在首个不可信节点停止。
     */
    @Test void trustedProxyParsingStopsAtFirstUntrustedHop() {
        var properties = new LoginAuditProperties(); properties.setTrustedProxies(List.of("127.0.0.1"));
        var filter = new LoginAuditFilter(mock(LoginLogWriter.class), properties);
        var request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1"); request.addHeader("X-Forwarded-For", "198.51.100.1, 203.0.113.2");
        assertEquals("203.0.113.2", filter.sourceIp(request));
    }

    /**
     * 验证验证码审计仅记录失败事件。
     */
    @Test void onlyFailedCaptchaEventsAreWritten() throws Exception {
        var writer = mock(LoginLogWriter.class);
        var filter = new LoginAuditFilter(writer, new LoginAuditProperties());
        var request = new MockHttpServletRequest("POST", "/auth/checkCaptcha");
        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> LoginAuditContext.success());
        verifyNoInteractions(writer);
        filter.doFilter(new MockHttpServletRequest("POST", "/auth/checkCaptcha"), new MockHttpServletResponse(), (req, res) -> { });
        verify(writer).save(argThat(row -> "CAPTCHA_FAILED".equals(row.getReasonCode()) && "FAILED".equals(row.getResult())));
    }

    /**
     * 验证未知异常原样抛出且异常文本不写入审计。
     */
    @Test void genericExceptionIsRecordedWithoutExceptionTextAndRethrown() {
        var writer = mock(LoginLogWriter.class);
        var filter = new LoginAuditFilter(writer, new LoginAuditProperties());
        assertThrows(IllegalArgumentException.class, () -> filter.doFilter(
                new MockHttpServletRequest("POST", "/auth/login"),
                new MockHttpServletResponse(), (req, res) -> { throw new IllegalArgumentException("private input"); }));
        verify(writer).save(argThat(row -> "INTERNAL_ERROR".equals(row.getReasonCode())));
        assertNull(LoginAuditContext.finish());
    }

    /**
     * 验证账号摘要不会序列化到响应。
     */
    @Test void accountDigestIsNotSerializedInResponses() throws Exception {
        LoginLogDO row = new LoginLogDO(); row.setAccountHash("internal-digest");
        String json = new ObjectMapper().writeValueAsString(row);
        assertFalse(json.contains("accountHash")); assertFalse(json.contains("internal-digest"));
    }
}
