package com.peach.storage.quickstart;

import com.peach.response.InitiateMultipartUploadResult;
import com.peach.storage.StorageTemplate;
import com.peach.storage.quickstart.example.BrowserUploadExample;
import com.peach.storage.quickstart.example.StorageManagementExample;
import com.peach.storage.quickstart.example.StorageWorkflowExample;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 守住分片准备失败仍取消会话，以及清理失败不覆盖主失败的生命周期契约。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
class StorageWorkflowExampleTest {

    /**
     * 验证准备分片失败时中止会话。
     */
    @Test
    void shouldAbortMultipartSessionWhenPartPreparationFails() {
        BrowserUploadExample browser = mock(BrowserUploadExample.class);
        InitiateMultipartUploadResult session = new InitiateMultipartUploadResult(
                "test", "bucket", "quickstart/session.bin", "session-id");
        when(browser.begin(eq("test"), anyString())).thenReturn(session);
        IllegalStateException failure = new IllegalStateException("Part preparation failed");
        when(browser.prepare(session, 1)).thenThrow(failure);
        StorageWorkflowExample example = new StorageWorkflowExample(mock(StorageTemplate.class),
                mock(StorageManagementExample.class), browser);

        assertThatThrownBy(() -> example.prepareAndAbortMultipart("test")).isSameAs(failure);
        verify(browser).abort(session);
    }

    /**
     * 验证中止失败时仍保留最初异常。
     */
    @Test
    void shouldPreserveOriginalFailureWhenAbortingAlsoFails() {
        BrowserUploadExample browser = mock(BrowserUploadExample.class);
        InitiateMultipartUploadResult session = new InitiateMultipartUploadResult(
                "test", "bucket", "quickstart/session.bin", "session-id");
        when(browser.begin(eq("test"), anyString())).thenReturn(session);
        IllegalStateException original = new IllegalStateException("Part preparation failed");
        IllegalStateException cleanup = new IllegalStateException("Abort failed");
        when(browser.prepare(session, 1)).thenThrow(original);
        doThrow(cleanup).when(browser).abort(session);
        StorageWorkflowExample example = new StorageWorkflowExample(mock(StorageTemplate.class),
                mock(StorageManagementExample.class), browser);

        assertThatThrownBy(() -> example.prepareAndAbortMultipart("test"))
                .isSameAs(original).hasSuppressedException(cleanup);
    }
}
