package com.peach.auth.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.auth.dao.UserAvatarHistoryDao;
import com.peach.auth.dao.UserDao;
import com.peach.auth.vo.AvatarHistoryVO;
import com.peach.common.response.Response;
import com.peach.fileservice.openfeign.FileFeignClient;
import com.peach.fileservice.vo.FileUploadVO;
import com.peach.redission.distrbutedlock.support.DistributedLockTemplate;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 守住个人资料的可信身份、锁与事务顺序，以及头像文件的提交后清理和回滚补偿契约。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 17:02
 */
class UserProfileServiceImplTest {

    private final UserDao users = mock(UserDao.class);

    private final UserAvatarHistoryDao history = mock(UserAvatarHistoryDao.class);

    private final FileFeignClient files = mock(FileFeignClient.class);

    private final ObjectMapper mapper = mock(ObjectMapper.class);

    private final DistributedLockTemplate locks = mock(DistributedLockTemplate.class);

    private final RecordingTransactionManager transactions = new RecordingTransactionManager();

    private final UserProfileServiceImpl service = new UserProfileServiceImpl(users, history, files, mapper,
            mock(StringRedisTemplate.class), locks, transactions);

    @BeforeEach
    void setUp() {
        UserContext context = new UserContext();
        context.setUserId("user-a");
        SecurityContextHolder.set(context);
        when(locks.call(eq("USER_PROFILE"), eq("user-a"), any())).thenAnswer(call -> {
            assertThat(transactions.completed).isFalse();
            transactions.lockHeld = true;
            try {
                Supplier<?> action = call.getArgument(2);
                return action.get();
            } finally {
                assertThat(transactions.completed).isTrue();
                transactions.lockHeld = false;
            }
        });
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clear();
    }

    @Test
    void shouldRejectProfileRequestWithoutTrustedIdentity() {
        SecurityContextHolder.clear();

        assertThatThrownBy(service::getCurrentProfile).isInstanceOf(IllegalStateException.class)
                .hasMessage("Login context is missing");

        verifyNoInteractions(users, history, files);
    }

    @Test
    void shouldRejectMissingCurrentUserWithoutFallingBackToOtherAccounts() {
        assertThatThrownBy(service::getCurrentProfile).isInstanceOf(IllegalStateException.class)
                .hasMessage("Current user does not exist");

        verify(users).selectById("user-a");
        verifyNoInteractions(history, files);
    }

    @Test
    void shouldCompensateNewUploadOnlyAfterLocalRollback() {
        MockMultipartFile file = prepareUpload();
        when(history.selectActiveByUserId("user-a")).thenReturn(List.of());
        doThrow(new IllegalStateException("Insert failed")).when(history).insert(any());
        when(files.delete("new-file")).thenAnswer(call -> {
            assertThat(transactions.rolledBack).isTrue();
            assertThat(transactions.lockHeld).isTrue();
            return Response.success();
        });

        assertThatThrownBy(() -> service.uploadAvatar(file)).hasMessage("Insert failed");

        verify(files).delete("new-file");
        assertThat(transactions.committed).isFalse();
    }

    @Test
    void shouldCleanOverflowOnlyAfterLocalCommitAndKeepNewAvatar() {
        MockMultipartFile file = prepareUpload();
        List<AvatarHistoryVO> previous = new ArrayList<>();
        for (int index = 1; index <= 10; index++) {
            AvatarHistoryVO item = new AvatarHistoryVO();
            item.setAvatarHistoryId("history-" + index);
            item.setFileId("file-" + index);
            previous.add(item);
        }

        AvatarHistoryVO current = new AvatarHistoryVO();
        current.setAvatarHistoryId("new-history");
        current.setFileId("new-file");
        current.setIsCurrent(1);
        when(history.selectActiveByUserId("user-a")).thenReturn(previous, List.of(current));
        when(history.updateOrder(anyString(), eq("user-a"), anyInt(), anyInt(), anyString(), eq("user-a")))
                .thenReturn(1);
        when(history.markDeleted(anyList(), eq("user-a"), anyString(), eq("user-a"))).thenReturn(1);
        when(files.delete("file-10")).thenAnswer(call -> {
            assertThat(transactions.committed).isTrue();
            assertThat(transactions.lockHeld).isTrue();
            return Response.success();
        });

        assertThat(service.uploadAvatar(file).getFileId()).isEqualTo("new-file");

        verify(files).delete("file-10");
        verify(files, never()).delete("new-file");
        assertThat(transactions.rolledBack).isFalse();
    }

    /**
     * 构造通过文件头检查的上传响应，不调用外部文件服务。
     * @return 测试图片
     */
    private MockMultipartFile prepareUpload() {
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png",
                new byte[]{(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a});
        FileUploadVO uploaded = new FileUploadVO();
        uploaded.setFileId("new-file");
        when(files.upload(eq(file), eq("USER_AVATAR"), eq("user-a"), eq("PROFILE_AVATAR"),
                eq("avatar.png"), eq("image/png"), eq("用户头像"), isNull()))
                .thenReturn(Response.success(uploaded));
        when(mapper.convertValue(any(), eq(FileUploadVO.class))).thenReturn(uploaded);
        return file;
    }

    /**
     * 使用真实 Spring 事务同步回调但不连接外部数据库，记录锁、提交和回滚的先后关系。
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/1 17:02
     */
    private static class RecordingTransactionManager extends AbstractPlatformTransactionManager {

        private boolean lockHeld;

        private boolean committed;

        private boolean rolledBack;

        private boolean completed;

        @Override
        protected Object doGetTransaction() {
            return new Object();
        }

        @Override
        protected void doBegin(Object transaction, TransactionDefinition definition) {
            assertThat(lockHeld).isTrue();
            assertThat(definition.getIsolationLevel()).isEqualTo(TransactionDefinition.ISOLATION_READ_COMMITTED);
        }

        @Override
        protected void doCommit(DefaultTransactionStatus status) {
            assertThat(lockHeld).isTrue();
            committed = true;
            completed = true;
        }

        @Override
        protected void doRollback(DefaultTransactionStatus status) {
            assertThat(lockHeld).isTrue();
            rolledBack = true;
            completed = true;
        }
    }
}
