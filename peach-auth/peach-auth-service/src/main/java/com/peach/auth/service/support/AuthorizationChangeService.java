package com.peach.auth.service.support;

import cn.dev33.satoken.session.SaSession;
import com.peach.auth.dao.SecurityRevisionDao;
import com.peach.auth.vo.SecurityRevisionVO;
import com.peach.common.constant.SaTokenConstant;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.data.AuthorizationWriteGuard;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.HashSet;
import java.util.Set;

/**
 * 数据库版本及恢复日志驱动的授权撤销屏障。
 * Redis 不可用时拒绝变更；提交或回滚后由独立事务核对真源并发布新世代。
 * 世代不复用，因此无需扫描全部令牌来证明旧会话已失效。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@Slf4j
@Service
public class AuthorizationChangeService {

    private static final Object CHANGES = AuthorizationChangeService.class;

    private final SecurityRevisionDao dao;

    private final StringRedisTemplate redis;

    private final TransactionTemplate recovery;

    private final AuthorizationWriteGuard writeGuard;

    public AuthorizationChangeService(SecurityRevisionDao dao, StringRedisTemplate redis,
                                      PlatformTransactionManager transactionManager, AuthorizationWriteGuard writeGuard) {
        this.dao = dao;
        this.redis = redis;
        this.writeGuard = writeGuard;
        this.recovery = new TransactionTemplate(transactionManager);
        this.recovery.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** 在现有事务中开始租户授权变更。 */
    public void beginTenantChange(String tenantId) {
        requireTenant(tenantId);
        begin("TENANT:" + tenantId);
    }

    /** 在现有事务中开始全局目录或平台权限变更。 */
    public void beginGlobalChange() {
        begin("GLOBAL");
    }

    /** 登录计算前绑定全局世代；调用者事务锁覆盖快照生成。 */
    public void captureGlobalVersion(SaSession session) {
        session.set(SaTokenConstant.TOKEN_SESSION_GLOBAL_REVISION, capture("GLOBAL"));
    }

    /** 登录计算前绑定全局及租户世代，允许没有业务机构的真实租户。 */
    public void captureTenantVersion(SaSession session, String tenantId) {
        requireTenant(tenantId);
        captureGlobalVersion(session);
        session.set(SaTokenConstant.TOKEN_SESSION_TENANT_REVISION, capture("TENANT:" + tenantId));
    }

    private String capture(String key) {
        requireTransaction();
        dao.ensure(key, UniqueIdFacade.generateUuid(), DateUtil.nowTime());
        SecurityRevisionVO row = dao.lock(key);
        String value = revision(row);
        if (!"READY".equals(row.getState()) || !value.equals(redis.opsForValue().get(redisKey(key)))) {
            throw new BusinessException("Authorization recovery is pending; retry authentication");
        }
        return value;
    }

    private void begin(String key) {
        requireTransaction();
        Set<String> changed = currentChanges();
        if (changed.isEmpty() && SecurityContextHolder.get() != null) {
            writeGuard.requireCurrent();
        }
        // 所有修改先取得全局目录锁，目录维护与租户改授权不能并发编译旧定义。
        dao.ensure("GLOBAL", UniqueIdFacade.generateUuid(), DateUtil.nowTime());
        dao.lock("GLOBAL");
        dao.ensure(key, UniqueIdFacade.generateUuid(), DateUtil.nowTime());
        dao.lock(key);
        if (!changed.add(key)) {
            return;
        }
        redis.opsForValue().set(redisKey(key), "BLOCKED:" + UniqueIdFacade.generateUuid());
        String blocked = redis.opsForValue().get(redisKey(key));
        if (blocked == null || !blocked.startsWith("BLOCKED:")) {
            throw new BusinessException("Authorization barrier is unavailable");
        }
        if (dao.advance(key, UniqueIdFacade.generateUuid(), DateUtil.nowTime()) != 1) {
            throw new BusinessException("Authorization revision cannot advance");
        }
        if (key.startsWith("TENANT:") && dao.advanceTenant(key.substring(7)) != 1) {
            throw new BusinessException("Tenant authorization version cannot advance");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                try {
                    recoverScope(key, status != STATUS_COMMITTED);
                } catch (RuntimeException exception) {
                    // 不解除屏障；数据库日志/周期扫描负责重试，不伪装业务事务回滚。
                    log.error("Authorization publication pending, scope={}, reason={}", key,
                            exception.getClass().getSimpleName());
                }
            }
        });
    }

    @SuppressWarnings("unchecked")
    private Set<String> currentChanges() {
        Set<String> changes = (Set<String>) TransactionSynchronizationManager.getResource(CHANGES);
        if (changes == null) {
            changes = new HashSet<>();
            TransactionSynchronizationManager.bindResource(CHANGES, changes);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    TransactionSynchronizationManager.unbindResourceIfPossible(CHANGES);
                }
            });
        }
        return changes;
    }

    /**
     * 从已提交真源恢复单个范围；丢键、未知阻断及回滚均推进新版本后才放行。
     * 数据库锁跨越 Redis 发布，乱序恢复者不能发布旧版本。
     */
    public void recoverScope(String key, boolean forceNewGeneration) {
        recovery.executeWithoutResult(status -> {
            dao.ensure(key, UniqueIdFacade.generateUuid(), DateUtil.nowTime());
            SecurityRevisionVO row = dao.lock(key);
            String cached = redis.opsForValue().get(redisKey(key));
            if (!forceNewGeneration && "READY".equals(row.getState()) && revision(row).equals(cached)) {
                return;
            }
            // 所有恢复都换世代；包括在数据库回滚后仍存在的 Redis 屏障。
            redis.opsForValue().set(redisKey(key), "BLOCKED:" + UniqueIdFacade.generateUuid());
            if (dao.advance(key, UniqueIdFacade.generateUuid(), DateUtil.nowTime()) != 1) {
                throw new BusinessException("Authorization recovery revision cannot advance");
            }
            if (key.startsWith("TENANT:")) {
                dao.advanceTenant(key.substring(7));
            }
            SecurityRevisionVO next = dao.lock(key);
            dao.ready(key, next.getGeneration());
            // DB 提交成功后才发布 READY，且在后续恢复持锁读取时重核真源。
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    recovery.executeWithoutResult(inner -> {
                        SecurityRevisionVO committed = dao.lock(key);
                        if ("READY".equals(committed.getState())) {
                            redis.opsForValue().set(redisKey(key), revision(committed));
                        }
                    });
                }
            });
        });
    }

    /** 分页恢复已登记范围，不扫描 Redis Keyspace。 */
    public void recoverAll(boolean invalidateGlobal) {
        recoverScope("GLOBAL", invalidateGlobal);
        String after = "";
        while (true) {
            var keys = dao.scopes(after);
            if (keys.isEmpty()) {
                return;
            }
            for (String key : keys) {
                if (!"GLOBAL".equals(key)) {
                    recoverScope(key, false);
                }
            }
            after = keys.getLast();
        }
    }

    private String revision(SecurityRevisionVO row) {
        if (row == null || row.getAuthVersion() == null || row.getAuthVersion() < 0
                || row.getGeneration() == null) {
            throw new BusinessException("Authorization revision is unavailable");
        }
        return row.getAuthVersion() + ":" + row.getGeneration();
    }

    private String redisKey(String key) {
        return SaTokenConstant.AUTH_REVISION_PREFIX + key;
    }

    private void requireTenant(String id) {
        if (id == null || !id.matches("[A-Za-z0-9_-]{1,64}")) {
            throw new BusinessException("A real tenant identifier is required");
        }
    }

    private void requireTransaction() {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("Authorization revision requires a database transaction");
        }
    }
}
