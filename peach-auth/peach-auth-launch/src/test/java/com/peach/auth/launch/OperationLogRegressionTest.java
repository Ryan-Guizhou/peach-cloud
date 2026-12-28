package com.peach.auth.launch;

import com.peach.common.response.Response;
import com.peach.log.annoation.UserOperLog;
import com.peach.log.core.*;
import com.peach.log.interceptor.UserOperLogInterceptor;
import com.peach.log.vo.UserOperLogVO;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import org.aopalliance.intercept.MethodInvocation;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.*;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 操作日志必填映射、异常记录与失败批次保留回归。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 21:00
 */
class OperationLogRegressionTest {

    /**
     * 准备操作日志测试身份。
     */
    @BeforeEach void context() {
        var actor = new UserContext();
        actor.setOrgId("org"); actor.setUserCode("fixture-user");
        SecurityContextHolder.set(actor);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest("POST", "/fixture")));
    }

    /**
     * 清理操作日志测试上下文。
     */
    @AfterEach void clear() {
        UserOperLogQueue.getInstance().getAllUserOperLog();
        SecurityContextHolder.clear();
        RequestContextHolder.resetRequestAttributes();
    }

    @UserOperLog public Response fixture() { return Response.success(); }

    /**
     * 核验日志写入映射包含必需的机构标识。
     */
    @Test void mapperInsertIncludesMandatoryOrganisation() throws Exception {
        String resource = "com/peach/userservice/dao/UserOperLogDao.xml";
        var config = new Configuration();
        try (var stream = getClass().getClassLoader().getResourceAsStream(resource)) {
            new XMLMapperBuilder(stream, config, resource, config.getSqlFragments()).parse();
        }
        String sql = config.getMappedStatement("com.peach.log.dao.UserOperLogDao.insert").getBoundSql(new UserOperLogVO()).getSql();
        assertTrue(sql.contains("ORG_ID"));
    }

    /**
     * 验证批量写入失败时保留待重试记录。
     */
    @Test void failedBatchRemainsAvailableForRetry() {
        UserOperLogQueue.getInstance().getAllUserOperLog();
        var service = mock(IUserOperLogService.class);
        doThrow(new IllegalStateException("temporary storage failure")).doNothing().when(service).batchInsert(anyList());
        var task = new UserOperLogTask(service);
        var record = new UserOperLogVO(); record.setId("retry-fixture");
        UserOperLogQueue.getInstance().addOperLogQueue(record);
        assertDoesNotThrow(task::handleUserOperLog);
        assertDoesNotThrow(task::handleUserOperLog);
        verify(service, times(2)).batchInsert(argThat(batch -> batch.size() == 1 && "retry-fixture".equals(batch.getFirst().getId())));
    }

    /**
     * 验证记录业务失败时保留原始异常。
     */
    @Test void exceptionalBusinessResultIsStillRecordedWithoutReplacingException() throws Throwable {
        var invocation = mock(MethodInvocation.class);
        when(invocation.getMethod()).thenReturn(getClass().getMethod("fixture"));
        var original = new IllegalStateException("business failure");
        when(invocation.proceed()).thenThrow(original);
        assertSame(original, assertThrows(IllegalStateException.class, () -> new UserOperLogInterceptor().invoke(invocation)));
        List<UserOperLogVO> records = UserOperLogQueue.getInstance().getAllUserOperLog();
        assertEquals(1, records.size()); assertEquals("N", records.getFirst().getIsSuccess());
    }
}
