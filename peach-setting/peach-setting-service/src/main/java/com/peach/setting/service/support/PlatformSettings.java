package com.peach.setting.service.support;

import com.peach.common.PeachEntity;
import com.peach.common.audit.AuditContext;
import com.peach.common.exception.BusinessException;
import org.springframework.dao.DuplicateKeyException;

/**
 * 平台公共配置作用域及管理端身份检查。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:29
 */
public final class PlatformSettings {

    /**
     * 全平台共用配置的固定机构作用域。
     */
    public static final String SCOPE = "PLATFORM";

    private PlatformSettings() {
    }

    /**
     * 管理请求仍须通过网关资源授权，公共数据不从请求获取机构。
     */
    public static void requireActor() {
        if (AuditContext.currentUserId().isEmpty()) {
            throw new BusinessException("Login context is missing");
        }
    }

    /**
     * 阻止按主键修改尚未完成公共数据迁移的记录。
     *
     * @param orgId
     */
    public static void requireScope(String orgId) {
        requireActor();
        if (!SCOPE.equals(orgId)) {
            throw new BusinessException("Platform setting was not found");
        }
    }

    /**
     * 限定新增查询入口的分页资源，拒绝缺失、负数或超大单页。
     *
     * @param query 查询条件
     */
    public static void requirePage(PeachEntity query) {
        if (query == null || query.getPageNum() == null || query.getPageSize() == null
                || query.getPageNum() < 1 || query.getPageSize() < 1 || query.getPageSize() > 100) {
            throw new BusinessException("Invalid option page");
        }
    }

    /**
     * 将公共编码的唯一约束冲突转换为业务失败，不输出SQL或冲突原值。
     *
     * @param write 当前事务中的持久化操作
     */
    public static void persist(Runnable write) {
        try {
            write.run();
        } catch (DuplicateKeyException exception) {
            throw new BusinessException("Setting code already exists");
        }
    }
}
