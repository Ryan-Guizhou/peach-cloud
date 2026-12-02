package com.peach.auth.dao;

import com.peach.auth.dto.RoleDataPolicyDTO;
import com.peach.auth.dto.RoleFieldPolicyDTO;
import com.peach.auth.dto.RoleAssignmentDTO;
import com.peach.auth.vo.RoleVO;
import com.peach.auth.vo.ResourceVO;
import com.peach.common.annoation.MybatisDao;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;
import java.util.List;

/**
 * 稳定角色策略、分配及敏感任命持久化，不接受自由SQL。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Indexed
@MybatisDao
public interface RolePolicyDao {
    /**
     * 按稳定角色查询包含平台域的记录。
     * @param id 目标角色稳定业务ID
     * @return 符合限定条件的记录投影，不存在时为空
     */
    RoleVO role(@Param("id") String id);
    /**
     * 查询数据策略。
     * @param id 目标角色稳定业务ID
     * @return 目标角色的数据策略
     */
    List<RoleDataPolicyDTO> dataPolicies(@Param("id") String id);
    /**
     * 查询字段策略。
     * @param id 目标角色稳定业务ID
     * @return 目标角色的字段策略
     */
    List<RoleFieldPolicyDTO> fieldPolicies(@Param("id") String id);
    /**
     * 查询明确作用域分配。
     * @param id 目标角色稳定业务ID
     * @return 目标角色的明确作用域分配
     */
    List<RoleAssignmentDTO> assignments(@Param("id") String id);
    /**
     * 锁定角色，版本由服务验证。
     * @param id 目标角色稳定业务ID
     * @return 符合限定条件的记录投影，不存在时为空
     */
    RoleVO lockRole(@Param("id") String id);
    /**
     * 当前用户是否已分配或能够被该角色直接提升。
     * @param roleId 稳定角色业务ID
     * @param userId 账号业务ID
     * @return 符合限定的角色分配数量
     */
    int actorAssigned(@Param("roleId") String roleId, @Param("userId") String userId);
    /**
     * 验证目标为本租户有效成员。
     * @param tenantId 租户业务ID
     * @param userId 账号业务ID
     * @return 符合限定条件的有效成员数量
     */
    int activeMember(@Param("tenantId") String tenantId, @Param("userId") String userId);
    /**
     * 验证有效机构，ROOT不能作为业务机构分配。
     * @param tenantId 租户业务ID
     * @param orgId 组织机构业务ID
     * @return 符合限定条件的业务机构路径
     */
    String organizationPath(@Param("tenantId") String tenantId, @Param("orgId") String orgId);
    /**
     * 查询组织模式。
     * @param tenantId 租户业务ID
     * @return 目标租户的组织模式
     */
    String organizationMode(@Param("tenantId") String tenantId);
    /**
     * 清空旧策略，历史保持撤销状态。
     * @param id 目标角色稳定业务ID
     * @param actor 已核验的操作主体或当前登录上下文
     * @param now 当前业务时间
     */
    void revokePolicies(@Param("id") String id, @Param("actor") String actor, @Param("now") String now);
    /**
     * 撤销旧字段策略，不自动复活历史敏感许可。
     * @param id 目标角色稳定业务ID
     * @param actor 已核验的操作主体或当前登录上下文
     * @param now 当前业务时间
     */
    void revokeFieldPolicies(@Param("id") String id, @Param("actor") String actor, @Param("now") String now);
    /**
     * 显式登记数据策略。
     * @param id 目标记录主键或待写入记录主键
     * @param roleId 稳定角色业务ID
     * @param row 已校验的角色策略记录
     * @param config 校验后的策略配置序列化内容
     * @param actor 已核验的操作主体或当前登录上下文
     * @param now 当前业务时间
     */
    void saveData(@Param("id") String id, @Param("roleId") String roleId, @Param("row") RoleDataPolicyDTO row,
                  @Param("config") String config, @Param("actor") String actor, @Param("now") String now);
    /**
     * 显式登记字段策略。
     * @param id 目标记录主键或待写入记录主键
     * @param roleId 稳定角色业务ID
     * @param row 已校验的角色策略记录
     * @param actor 已核验的操作主体或当前登录上下文
     * @param now 当前业务时间
     */
    void saveField(@Param("id") String id, @Param("roleId") String roleId, @Param("row") RoleFieldPolicyDTO row,
                   @Param("actor") String actor, @Param("now") String now);
    /**
     * 字段能力上限与父功能是否有效。
     * @param tenantId 租户业务ID
     * @param business 已注册业务对象编码
     * @param field 已注册敏感字段编码
     * @return 符合字段能力上限的记录数量
     */
    int fieldEntitled(@Param("tenantId") String tenantId, @Param("business") String business, @Param("field") String field);
    /**
     * 初次任命时只读取明确开通且匹配注册操作的API资源。
     * @param tenantId 租户业务ID
     * @param codes 已注册操作资源编码集合
     * @return 明确开通并匹配操作的API资源
     */
    List<ResourceVO> operationResources(@Param("tenantId") String tenantId, @Param("codes") List<String> codes);
    /**
     * 当前租户明确开通的敏感API与按钮定义。
     * @param tenantId 租户业务ID
     * @param resourceIds 资源业务ID集合
     * @return 当前租户已开通的敏感资源
     */
    List<ResourceVO> privilegedResources(@Param("tenantId") String tenantId, @Param("ids") List<String> resourceIds);
    /**
     * 有敏感操作且没有字段委派模型的角色不能从普通成员维护入口转授。
     * @param roleId 稳定角色业务ID
     * @return 符合上述条件的记录数量
     */
    int privilegedGrantCount(@Param("roleId") String roleId);
    /**
     * 撤销旧成员分配。
     * @param id 目标角色稳定业务ID
     * @param actor 已核验的操作主体或当前登录上下文
     * @param now 当前业务时间
     */
    void revokeAssignments(@Param("id") String id, @Param("actor") String actor, @Param("now") String now);
    /**
     * 显式登记角色作用域分配。
     * @param id 目标记录主键或待写入记录主键
     * @param role 已校验范围及稳定标识的角色
     * @param row 已校验的角色作用域分配
     * @param actor 已核验的操作主体或当前登录上下文
     * @param now 当前业务时间
     */
    void saveAssignment(@Param("id") String id, @Param("role") RoleVO role, @Param("row") RoleAssignmentDTO row,
                        @Param("actor") String actor, @Param("now") String now);
    /**
     * CAS递增角色持久版本。
     * @param id 目标角色稳定业务ID
     * @param version 用于并发控制的预期记录版本
     * @param actor 已核验的操作主体或当前登录上下文
     * @param now 当前业务时间
     * @return 实际受影响的记录行数
     */
    int advanceVersion(@Param("id") String id, @Param("version") Long version, @Param("actor") String actor, @Param("now") String now);
}
