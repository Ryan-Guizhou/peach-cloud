package com.peach.auth.dao;

import com.peach.auth.vo.TenantInitTaskVO;
import com.peach.common.annoation.MybatisDao;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;

import java.util.List;

/**
 * 初始化任务专用状态访问；步骤状态和版本由数据库权威记录控制。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 17:00
 */
@Indexed
@MybatisDao
public interface TenantInitTaskDao {

    /**
     * 在租户创建事务中登记固定步骤。
     * @param row 由服务端构造的步骤
     * @param actor 创建人业务ID
     * @param now 当前业务时间
     * @return 插入记录数
     */
    int insertStep(@Param("row") TenantInitTaskVO row, @Param("actor") String actor, @Param("now") String now);

    /**
     * 仅扫描已实现且前置步骤成功的本地初始化任务，不抢占未实现步骤。
     * @param now 当前业务时间
     * @return 有限批次的可执行候选
     */
    List<TenantInitTaskVO> runnableSteps(@Param("now") String now);

    /**
     * 在租户锁后按候选版本锁定满足依赖的本地任务。
     * @param row 扫描候选
     * @param now 当前业务时间
     * @return 可执行任务或 null
     */
    TenantInitTaskVO lockRunnableStep(@Param("row") TenantInitTaskVO row, @Param("now") String now);

    /**
     * 在本地初始化事务内认领任务。
     * @param row 已锁定任务
     * @param owner 本次执行标识
     * @param now 开始时间
     * @param leaseExpire 租约过期时间
     * @return 影响行数
     */
    int claimStep(@Param("row") TenantInitTaskVO row, @Param("owner") String owner,
                  @Param("now") String now, @Param("leaseExpire") String leaseExpire);

    /**
     * 在实际业务记录写入的同一事务完成步骤。
     * @param row 已锁定任务
     * @param owner 本次执行标识
     * @param now 完成时间
     * @return 影响行数
     */
    int completeStep(@Param("row") TenantInitTaskVO row, @Param("owner") String owner, @Param("now") String now);

    /**
     * 失败事务回滚后以原候选版本记录重试；不覆盖其他执行者的结果。
     * @param row 扫描候选
     * @param now 当前时间
     * @param nextRetry 下一次执行时间，耗尽时为空
     * @return 影响行数
     */
    int recordStepFailure(@Param("row") TenantInitTaskVO row, @Param("now") String now,
                          @Param("nextRetry") String nextRetry);

    /**
     * 按租户读取完整任务清单。
     * @param tenantId 已验证的租户业务ID
     * @return 任务状态投影
     */
    List<TenantInitTaskVO> selectByTenantId(@Param("tenantId") String tenantId);

    /**
     * 取消未完成任务，仅在租户关闭事务中调用。
     * @param tenantId 租户业务ID
     * @param now 当前业务时间
     * @return 取消数量
     */
    int cancelUnfinished(@Param("tenantId") String tenantId, @Param("now") String now);

    /**
     * 已在租户锁内完成邀请确认、成员关系及角色分配后，原子标记管理员初始化成功。
     * @param tenantId 真实租户业务ID
     * @param now 确认时间
     * @return 成功更新的记录数
     */
    int completeOwnerInvitation(@Param("tenantId") String tenantId, @Param("now") String now);
    /**
     * 在租户锁内重新开放耗尽自动重试次数的已实现步骤，保留成功步骤。
     * @param tenantId 租户业务ID
     * @param now 当前业务时间
     * @return 重新开放的步骤数量
     */
    int retryExhausted(@Param("tenantId") String tenantId, @Param("now") String now);
}

