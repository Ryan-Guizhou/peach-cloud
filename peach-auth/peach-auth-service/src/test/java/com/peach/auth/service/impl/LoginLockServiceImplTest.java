package com.peach.auth.service.impl;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 登录锁基础设施返回未知状态时必须拒绝认证，合法脚本状态正常解析。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 17:25
 */
class LoginLockServiceImplTest {

    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);

    private final LoginLockServiceImpl service = new LoginLockServiceImpl(redis);

    @Test
    void shouldRejectMissingLockStatus() {
        assertThatThrownBy(() -> service.checkLock("account"))
                .isInstanceOf(IllegalStateException.class);
    }

    /**
     * 验证未知 Redis 锁定响应不被解释为未锁定。
     */
    @Test
    void shouldRejectUnknownLockStatus() {
        when(redis.execute(any(RedisScript.class), anyList(), anyString()))
                .thenReturn(List.of("UNKNOWN"));

        assertThatThrownBy(() -> service.checkLock("account"))
                .isInstanceOf(IllegalStateException.class);
    }

    /**
     * 验证仅明确的成功解锁状态允许登录继续。
     */
    @Test
    void shouldAcceptExplicitUnlockedStatus() {
        when(redis.execute(any(RedisScript.class), anyList(), anyString()))
                .thenReturn(List.of("OK"));

        assertThat(service.checkLock("account").isLocked()).isFalse();
    }

    @Test
    void shouldRejectMissingFailureRecord() {
        assertThatThrownBy(() -> service.recordFailure("account"))
                .isInstanceOf(IllegalStateException.class);
    }

    /**
     * 验证登录失败记录中的永久锁定标志及次数能够正确解析。
     */
    @Test
    void shouldParsePermanentFailureRecord() {
        when(redis.execute(any(RedisScript.class), anyList(),
                anyString(), anyString(), anyString(), anyString()))
                .thenReturn(List.of(10L, -1L, 1L));

        var status = service.recordFailure("account");
        assertThat(status.isLocked()).isTrue();
        assertThat(status.isPermanent()).isTrue();
        assertThat(status.getFailCount()).isEqualTo(10);
    }

    /**
     * 验证不一致的失败记录被拒绝，而不是解释为可登录。
     */
    @Test
    void shouldRejectInconsistentFailureRecord() {
        when(redis.execute(any(RedisScript.class), anyList(),
                anyString(), anyString(), anyString(), anyString()))
                .thenReturn(List.of(10L, 0L, 0L));

        assertThatThrownBy(() -> service.recordFailure("account"))
                .isInstanceOf(IllegalStateException.class);
    }
}
