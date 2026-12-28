package com.peach.observability.web;

import com.peach.observability.config.PeachObservabilityProperties;
import jakarta.servlet.DispatcherType;
import com.peach.observability.core.ObservabilityConstants;
import com.peach.observability.core.RequestIdResolver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 请求IdServlet过滤器Test。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */

class RequestIdServletFilterTest {

    /**
     * 验证异步再次分派保留标识且恢复线程日志上下文。
     */
    @Test
    void asyncRedispatchPreservesOriginalRequestIdAndRestoresThreadMdc() throws Exception {
        PeachObservabilityProperties.RequestId properties = new PeachObservabilityProperties.RequestId();
        RequestIdResolver resolver = new RequestIdResolver(properties, () -> "generated-request-id");
        RequestIdServletFilter filter = new RequestIdServletFilter(properties, resolver);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setDispatcherType(DispatcherType.ASYNC);
        request.setAttribute(ObservabilityConstants.REQUEST_ID_ATTRIBUTE, "original-request-id");
        request.addHeader(properties.getHeaderName(), "different-incoming-id");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MDC.put(ObservabilityConstants.REQUEST_ID_MDC_KEY, "outer-context-id");

        filter.doFilter(request, response, (actualRequest, actualResponse) -> {
            assertThat(MDC.get(ObservabilityConstants.REQUEST_ID_MDC_KEY)).isEqualTo("original-request-id");
            assertThat(actualRequest.getAttribute(ObservabilityConstants.REQUEST_ID_ATTRIBUTE))
                    .isEqualTo("original-request-id");
        });

        assertThat(response.getHeader(properties.getHeaderName())).isEqualTo("original-request-id");
        assertThat(MDC.get(ObservabilityConstants.REQUEST_ID_MDC_KEY)).isEqualTo("outer-context-id");
    }

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    /**
     * 验证请求标识可见且结束后恢复上下文。
     */
    @Test
    void shouldExposeRequestIdAndRestoreMdc() throws Exception {
        PeachObservabilityProperties.RequestId properties = new PeachObservabilityProperties.RequestId();
        RequestIdResolver resolver = new RequestIdResolver(properties, () -> "generated-request-id");
        RequestIdServletFilter filter = new RequestIdServletFilter(properties, resolver);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(properties.getHeaderName(), "upstream-request-id");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MDC.put(ObservabilityConstants.REQUEST_ID_MDC_KEY, "previous-request-id");

        filter.doFilter(request, response, (actualRequest, actualResponse) -> {
            assertThat(MDC.get(ObservabilityConstants.REQUEST_ID_MDC_KEY)).isEqualTo("upstream-request-id");
            assertThat(actualRequest.getAttribute(ObservabilityConstants.REQUEST_ID_ATTRIBUTE))
                    .isEqualTo("upstream-request-id");
        });

        assertThat(response.getHeader(properties.getHeaderName())).isEqualTo("upstream-request-id");
        assertThat(MDC.get(ObservabilityConstants.REQUEST_ID_MDC_KEY)).isEqualTo("previous-request-id");
    }
}
