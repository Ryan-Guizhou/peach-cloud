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
}

