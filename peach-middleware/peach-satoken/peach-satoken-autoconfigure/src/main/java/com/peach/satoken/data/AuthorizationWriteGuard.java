package com.peach.satoken.data;

import cn.dev33.satoken.stp.StpUtil;
import com.peach.common.constant.SaTokenConstant;
import com.peach.common.exception.BusinessException;
import com.peach.satoken.context.SecurityContextHolder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 关键业务写事务持有共享授权版本行锁，使撤权与业务提交具有明确先后关系。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
public class AuthorizationWriteGuard {

    private final JdbcTemplate jdbc;

    public AuthorizationWriteGuard(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** 校验当前真实会话版本并持锁至外层事务完成。 */
    public void requireCurrent() {
        var actor = SecurityContextHolder.get();
        if (!TransactionSynchronizationManager.isActualTransactionActive() || actor == null) {
            throw new BusinessException("A protected business transaction is required");
        }
        var session = StpUtil.getTokenSession();
        try {
            if (!"READY".equals(session.getString(SaTokenConstant.TOKEN_SESSION_SNAPSHOT_READY))
                    || Long.parseLong(session.getString(SaTokenConstant.TOKEN_SESSION_AUTH_VALID_UNTIL)) <= System.currentTimeMillis()) {
                throw new BusinessException("Authorization snapshot expired");
            }
        } catch (NumberFormatException exception) {
            throw new BusinessException("Authorization snapshot is unavailable");
        }
        var accounts = jdbc.queryForList("SELECT AUTH_VERSION FROM PEACH_USER WHERE USER_ID = ? "
                + "AND STATUS IN ('ENABLE','1') AND COALESCE(IS_DELETE,0) = 0 FOR UPDATE", actor.getUserId());
        String accountVersion = session.getString(SaTokenConstant.TOKEN_SESSION_USER_AUTH_VERSION);
        if (accounts.size() != 1 || accountVersion == null
                || !accountVersion.equals(String.valueOf(accounts.getFirst().get("AUTH_VERSION")))) {
            throw new BusinessException("Account authorization changed");
        }
        check("GLOBAL", session.getString(SaTokenConstant.TOKEN_SESSION_GLOBAL_REVISION));
        if ("TENANT".equals(actor.getAuthDomain())) {
            check("TENANT:" + actor.getTenantId(), session.getString(SaTokenConstant.TOKEN_SESSION_TENANT_REVISION));
        }
    }

    /**
     * 加锁读取就绪的授权修订版本，并校验其与当前会话一致。
     * @param key 授权域键
     * @param expected 会话中的预期修订版本
     */
    private void check(String key, String expected) {
        var values = jdbc.queryForList("SELECT CONCAT(AUTH_VERSION, ':', GENERATION) AS REVISION "
                + "FROM PEACH_AUTH_REVISION WHERE DOMAIN_KEY = ? AND STATE = 'READY' AND IS_DELETE = 0 FOR UPDATE", key);
        if (expected == null || values.size() != 1 || !expected.equals(values.getFirst().get("REVISION"))) {
            throw new BusinessException("Authorization changed; authenticate again");
        }
    }
}
