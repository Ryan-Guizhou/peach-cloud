package com.peach.storage.quickstart;

import com.peach.enums.StorageCapability;
import com.peach.request.BatchDeleteObjectsRequest;
import com.peach.response.BatchDeleteResult;
import com.peach.storage.StorageTemplate;
import com.peach.storage.quickstart.example.BrowserUploadExample;
import com.peach.storage.quickstart.example.StorageManagementExample;
import com.peach.storage.spi.StorageProvider;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 守住批量部分成功、Provider 能力拒绝及上传对象范围边界，不访问真实存储。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/10 00:00
 */
class StorageManagementExampleTest {

    private final StorageTemplate storage = mock(StorageTemplate.class);
    private final StorageProvider provider = mock(StorageProvider.class);

    /**
     * 验证执行前拒绝不支持的批量删除。
     */
    @Test
    void shouldRejectUnsupportedBatchDeleteBeforeDeleting() {
        when(storage.provider("local")).thenReturn(provider);

        assertThatIllegalArgumentException().isThrownBy(() -> new StorageManagementExample(storage)
                .deleteBatch("local", List.of("quickstart/a")));
        verify(storage, never()).batchDelete(eq("local"), any(BatchDeleteObjectsRequest.class));
    }

    /**
     * 验证部分删除失败不会被误报为成功。
     */
    @Test
    void shouldExposePartialBatchDeleteAsFailure() {
        when(storage.provider("local")).thenReturn(provider);
        when(provider.supports(StorageCapability.BATCH_DELETE)).thenReturn(true);
        List<String> keys = List.of("quickstart/a", "quickstart/b");
        when(storage.batchDelete(eq("local"), any(BatchDeleteObjectsRequest.class)))
                .thenReturn(new BatchDeleteResult("local", "test", keys, 1));

        assertThatIllegalStateException().isThrownBy(() -> new StorageManagementExample(storage)
                .deleteBatch("local", keys)).withMessageContaining("partially completed");
    }

    /**
     * 验证拒绝写入示例前缀之外的对象。
     */
    @Test
    void shouldRejectUploadOutsideQuickstartPrefix() {
        assertThatIllegalArgumentException().isThrownBy(() -> new BrowserUploadExample(storage)
                .createToken("local", "production/object"));
        verifyNoInteractions(storage);
    }
}
