package com.peach.auth.dao;

import com.peach.auth.entity.AuthFunctionDO;
import com.peach.auth.entity.AuthResourceDO;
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
    /**
     * 按全局定义和稳定角色创建初始功能授权；不恢复已经存在的历史记录。
     * @param row 初始功能授权
     * @return 新增行数
     */
    int insertInitialRoleFunction(@Param("row") AuthFunctionDO row);

    /**
     * 核对初始功能授权与长期有效租户开通记录。
     * @param row 初始功能授权
     * @return 有效且一致的记录数量
     */
    int countInitialRoleFunction(@Param("row") AuthFunctionDO row);

    /**
     * 在同一个稳定角色功能授权下登记初始资源。
     * @param row 初始资源授权
     * @return 新增行数
     */
    int insertInitialRoleResource(@Param("row") AuthResourceDO row);

    /**
     * 核对初始资源授权及同角色的功能授权，不恢复历史撤销记录。
     * @param row 初始资源授权
     * @return 有效且一致的记录数量
     */
    int countInitialRoleResource(@Param("row") AuthResourceDO row);
    /** Set an explicit sensitive entitlement expiry under the locked tenant transaction. */
    int setSensitiveExpiry(@Param("tenantId") String tenantId, @Param("definitionId") String definitionId,
                           @Param("version") Long version, @Param("endTime") String endTime, @Param("now") String now);

    /** Revoke ordinary role grants without reviving them when capability is re-enabled. */
    int revokeResourceGrants(@Param("tenantId") String tenantId, @Param("definitionId") String definitionId,
                             @Param("actorId") String actorId, @Param("now") String now);

    /** Revoke field policy grants for the disabled registered FIELD capability. */
    int revokeFieldGrants(@Param("tenantId") String tenantId, @Param("definitionId") String definitionId,
                          @Param("actorId") String actorId, @Param("now") String now);
}
