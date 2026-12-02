package com.peach.auth.dao;

import com.peach.auth.entity.TenantDO;
import com.peach.auth.qo.TenantQO;
import com.peach.auth.vo.TenantVO;
import com.peach.common.annoation.MybatisDao;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;

import java.util.List;

/**
 * 租户主数据访问；查询排除已删除记录，状态变更带版本条件。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/21 18:00
 */
@Indexed
@MybatisDao
public interface TenantDao {

    /**
     * 按查询条件分页读取租户。
     *
     * @param query 租户查询条件
     * @return 当前页租户
     */
    List<TenantVO> selectByQO(TenantQO query);

    /**
     * 按主键读取未删除租户；不存在时返回空。
     *
     * @param id 租户主键
     * @return 租户视图，不存在时为空
     */
    TenantVO selectById(@Param("id") String id);

    /**
     * 按租户业务 ID 读取未删除租户。
     *
     * @param tenantId 租户业务 ID
     * @return 租户视图，不存在时为空
     */
    TenantVO selectByTenantId(@Param("tenantId") String tenantId);

    /**
     * 统计同一编码的未删除租户，更新时排除自身。
     *
     * @param code 租户编码
     * @param excludeId 排除的主键，新增时为空
     * @return 冲突数量
     */
    int countByCode(@Param("code") String code, @Param("excludeId") String excludeId);

    /**
     * 插入租户；唯一约束冲突由服务转换为业务异常。
     *
     * @param tenant 待插入租户
     * @return 影响行数
     */
    int insert(TenantDO tenant);

    /**
     * 更新租户资料，不改状态和删除标记。
     *
     * @param tenant 待更新租户
     * @return 影响行数
     */
    int updateDetails(TenantDO tenant);

    /**
     * 按主键和版本更新状态；版本不匹配时影响行数为 0。
     *
     * @param tenant 含目标状态和版本的租户
     * @return 影响行数
     */
    int updateStatus(TenantDO tenant);

    /**
     * 按主键和版本做逻辑删除；版本不匹配时影响行数为 0。
     *
     * @param tenant 待删除租户
     * @return 影响行数
     */
    int logicalDelete(TenantDO tenant);
    /**
     * 锁定当前租户主记录，串行化初始化、机构变更及生命周期更新。
     * @param tenantId 租户业务 ID
     * @return 未删除租户或 null
     */
    TenantVO lockByTenantId(@Param("tenantId") String tenantId);

    /**
     * 在持有租户锁的事务内发布唯一技术根。
     * @param tenantId 租户业务 ID
     * @param rootOrgId 根机构业务 ID
     * @param now 当前业务时间
     * @return 影响行数
     */
    int recordRoot(@Param("tenantId") String tenantId, @Param("rootOrgId") String rootOrgId,
                   @Param("now") String now);

    /**
     * 初始化步骤耗尽重试时更新租户初始化状态，不改变生命周期。
     * @param tenantId 租户业务 ID
     * @param now 当前业务时间
     * @return 影响行数
     */
    int markInitializationFailed(@Param("tenantId") String tenantId, @Param("now") String now);
    /**
     * 从初始化失败状态恢复待执行状态，保持租户生命周期及已存在根机构不变。
     * @param tenant 当前已锁定租户及操作人信息
     * @return 影响行数
     */
    int restartInitialization(TenantDO tenant);
    /**
     * 完成开通，前置任务由持有租户锁的初始化服务逐项核验。
     * @param tenantId 目标租户业务ID
     * @param now 当前业务时间
     * @return 实际受影响的记录行数
     */
    int activateInitialized(@Param("tenantId") String tenantId, @Param("now") String now);

    /**
     * 核验有效首任管理员、角色及账号，不以任务标志代替业务事实。
     * @param tenantId 目标租户业务ID
     * @param now 当前业务时间
     * @return 符合限定条件的记录数量
     */
    int countReadyAdministrators(@Param("tenantId") String tenantId, @Param("now") String now);

    /**
     * 按稳定命名空间幂等登记角色发号规则，绝不重置序号。
     * @param tenantId 目标租户业务ID
     * @param now 当前业务时间
     * @return 实际受影响的记录行数
     */
    int initializeRoleCode(@Param("tenantId") String tenantId, @Param("now") String now);

    /**
     * 检查租户命名空间的有效角色发号规则。
     * @param tenantId 目标租户业务ID
     * @return 符合限定条件的记录数量
     */
    int countReadyRoleCode(@Param("tenantId") String tenantId);

    /**
     * 查出已开通功能使用的业务模块，模块校验器必须全部存在且就绪。
     * @param tenantId 目标租户业务ID
     * @param now 当前业务时间
     * @return 当前租户已开通且需要就绪校验的模块集合
     */
    List<String> selectEnabledModules(@Param("tenantId") String tenantId, @Param("now") String now);
    /**
     * 迁移模式前检查业务机构和机构作用域分配，不自动迁移记录或扩大角色。
     * @param tenantId 目标租户业务ID
     * @param mode 目标组织模式
     * @return 符合限定条件的记录数量
     */
    int countModeConflicts(@Param("tenantId") String tenantId, @Param("mode") String mode);

    /**
     * 在租户锁和权限屏障内按当前版本改变模式。
     * @param tenantId 目标租户业务ID
     * @param version 用于并发检测的预期版本
     * @param mode 目标组织模式
     * @param actorId 操作人业务ID
     * @param now 当前业务时间
     * @return 实际受影响的记录行数
     */
    int changeOrganizationMode(@Param("tenantId") String tenantId, @Param("version") Long version,
                               @Param("mode") String mode, @Param("actorId") String actorId, @Param("now") String now);
}
