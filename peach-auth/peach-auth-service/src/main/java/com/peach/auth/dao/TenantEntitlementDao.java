package com.peach.auth.dao;

import com.peach.auth.qo.TenantCapabilityQO;
import com.peach.auth.vo.TenantCapabilityVO;
import com.peach.auth.vo.FunctionVO;
import com.peach.auth.vo.ResourceVO;
import com.peach.common.annoation.MybatisDao;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;

import java.util.List;

/**
 * 租户初始能力开通数据访问；仅以明确登记的全局业务ID建立能力上限。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1
 */
@Indexed
@MybatisDao
public interface TenantEntitlementDao {

    /** 锁定所有显式标记为新租户必需的全局功能，包括配置不合法的记录。 */
    List<FunctionVO> lockRequiredFunctions();

    /** 锁定所有显式标记为新租户必需的全局资源。 */
    List<ResourceVO> lockRequiredResources();

    /** 仅当不存在历史授权记录时登记初始化功能授权，不恢复撤销记录。 */
    int insertInitialFunction(@Param("id") String id, @Param("tenantId") String tenantId,
                              @Param("funcId") String funcId, @Param("now") String now);

    /** 仅当不存在历史授权记录时登记初始化资源授权。 */
    int insertInitialResource(@Param("id") String id, @Param("tenantId") String tenantId,
                              @Param("resourceId") String resourceId, @Param("now") String now);

    /** 统计当前有效的指定功能授权。 */
    int countEnabledFunction(@Param("tenantId") String tenantId, @Param("funcId") String funcId,
                             @Param("now") String now);

    /** 统计当前有效的指定资源授权。 */
    int countEnabledResource(@Param("tenantId") String tenantId, @Param("resourceId") String resourceId,
                             @Param("now") String now);
    /**
     * 查询指定租户的全局功能目录及历史能力记录。
     * @param query 已校验租户查询
     * @return 当前页目录
     */
    List<TenantCapabilityVO> selectFunctionCapabilities(TenantCapabilityQO query);

    /**
     * 锁定指定租户与定义唯一对应的历史开通记录。
     * @param tenantId 租户业务ID
     * @param definitionId 定义业务ID
     * @return 历史记录或空
     */
    TenantCapabilityVO lockFunctionEntitlement(@Param("tenantId") String tenantId, @Param("definitionId") String definitionId);

    /**
     * 首次开通指定全局定义，唯一约束防止重复写入。
     * @param id 记录主键
     * @param tenantId 租户业务ID
     * @param definitionId 定义业务ID
     * @param actorId 操作者
     * @param now 业务时间
     * @return 影响行数
     */
    int insertManualFunction(@Param("id") String id, @Param("tenantId") String tenantId,
                         @Param("definitionId") String definitionId, @Param("actorId") String actorId,
                         @Param("now") String now);

    /**
     * 按原版本改变能力状态，不删除历史记录。
     * @param tenantId 租户业务ID
     * @param definitionId 定义业务ID
     * @param version 原版本
     * @param state 目标状态
     * @param actorId 操作者
     * @param now 业务时间
     * @return 影响行数
     */
    int updateFunctionEntitlement(@Param("tenantId") String tenantId, @Param("definitionId") String definitionId,
                              @Param("version") Long version, @Param("state") String state,
                              @Param("actorId") String actorId, @Param("now") String now);

    /**
     * 查询指定租户的全局资源目录及历史能力记录。
     * @param query 已校验租户查询
     * @return 当前页目录
     */
    List<TenantCapabilityVO> selectResourceCapabilities(TenantCapabilityQO query);

    /**
     * 锁定指定租户与定义唯一对应的历史开通记录。
     * @param tenantId 租户业务ID
     * @param definitionId 定义业务ID
     * @return 历史记录或空
     */
    TenantCapabilityVO lockResourceEntitlement(@Param("tenantId") String tenantId, @Param("definitionId") String definitionId);

    /**
     * 首次开通指定全局定义，唯一约束防止重复写入。
     * @param id 记录主键
     * @param tenantId 租户业务ID
     * @param definitionId 定义业务ID
     * @param actorId 操作者
     * @param now 业务时间
     * @return 影响行数
     */
    int insertManualResource(@Param("id") String id, @Param("tenantId") String tenantId,
                         @Param("definitionId") String definitionId, @Param("actorId") String actorId,
                         @Param("now") String now);

    /**
     * 按原版本改变能力状态，不删除历史记录。
     * @param tenantId 租户业务ID
     * @param definitionId 定义业务ID
     * @param version 原版本
     * @param state 目标状态
     * @param actorId 操作者
     * @param now 业务时间
     * @return 影响行数
     */
    int updateResourceEntitlement(@Param("tenantId") String tenantId, @Param("definitionId") String definitionId,
                              @Param("version") Long version, @Param("state") String state,
                              @Param("actorId") String actorId, @Param("now") String now);

    /**
     * 统计本租户仍处于开启状态的直接子功能和资源；包含未来生效的记录。
     * @param tenantId 租户业务ID
     * @param definitionId 全局功能ID
     * @return 依赖记录数
     */
    int countEnabledDependents(@Param("tenantId") String tenantId, @Param("definitionId") String definitionId);
}
