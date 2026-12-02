package com.peach.auth.dao;

import com.peach.common.annoation.MybatisDao;
import com.peach.satoken.context.UserContext;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;

/**
 * 在既有授权日志表同步写入安全事件，不保存原请求和敏感值。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1
 */
@Indexed
@MybatisDao
public interface SecurityAuditDao {
    /** 同步记录安全变更或披露授权结果。 */
    int insert(@Param("id") String id, @Param("actor") UserContext actor, @Param("targetTenantId") String targetTenantId,
               @Param("targetId") String targetId, @Param("action") String action,
               @Param("fields") String fields, @Param("reason") String reason, @Param("now") String now);
}
