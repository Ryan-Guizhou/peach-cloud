package com.peach.auth.dao;

import com.peach.common.annoation.MybatisDao;
import com.peach.satoken.context.UserContext;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;

/**
 * 在既有授权日志表同步写入安全事件，不保存原请求和敏感值。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Indexed
@MybatisDao
public interface SecurityAuditDao {
    /**
     * 同步记录安全变更或披露授权结果。
     * @param id 目标记录主键或待写入记录主键
     * @param actor 已核验的操作主体或当前登录上下文
     * @param targetTenantId 安全操作的目标租户ID
     * @param targetId 安全操作的目标业务标识
     * @param action 已登记的安全事件动作编码
     * @param fields 安全事件涉及的字段编码集合
     * @param reason 不包含敏感原值的审计原因编码
     * @param now 当前业务时间
     * @return 实际受影响的记录行数
     */
    int insert(@Param("id") String id, @Param("actor") UserContext actor, @Param("targetTenantId") String targetTenantId,
               @Param("targetId") String targetId, @Param("action") String action,
               @Param("fields") String fields, @Param("reason") String reason, @Param("now") String now);
}
