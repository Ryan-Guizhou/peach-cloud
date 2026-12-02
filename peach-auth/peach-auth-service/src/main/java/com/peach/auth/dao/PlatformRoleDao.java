package com.peach.auth.dao;

import com.peach.auth.vo.PlatformMemberVO;
import com.peach.auth.vo.ResourceVO;
import com.peach.auth.vo.RoleVO;
import com.peach.auth.vo.MenuVO;
import com.peach.auth.vo.RouterVO;
import com.peach.common.annoation.MybatisDao;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;
import java.util.List;

/**
 * 平台角色显式授权及治理目标，不与租户角色路径混用。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Indexed
@MybatisDao
public interface PlatformRoleDao {
    /**
     * 查询当前有效平台身份，包括显式普通平台角色。
     * @param userId 账号业务ID
     * @return 符合限定条件的记录投影，不存在时为空
     */
    PlatformMemberVO identity(@Param("userId") String userId);
    /**
     * 读取平台角色列表。
     * @return 平台角色列表
     */
    List<RoleVO> roles();
    /**
     * 查询指定普通平台角色。
     * @param id 目标角色稳定业务ID
     * @return 符合限定条件的记录投影，不存在时为空
     */
    RoleVO role(@Param("id") String id);
    /**
     * 创建普通平台角色。
     * @param id 目标记录主键或待写入记录主键
     * @param code 目标角色业务编码
     * @param name 目标角色名称
     * @param actor 已核验的操作主体或当前登录上下文
     * @param now 当前业务时间
     * @return 实际受影响的记录行数
     */
    int insertRole(@Param("id") String id, @Param("code") String code, @Param("name") String name,
                   @Param("actor") String actor, @Param("now") String now);
    /**
     * CAS更新普通角色。
     * @param id 目标记录主键或待写入记录主键
     * @param version 用于并发控制的预期记录版本
     * @param name 目标角色名称
     * @param actor 已核验的操作主体或当前登录上下文
     * @param now 当前业务时间
     * @return 实际受影响的记录行数
     */
    int updateRole(@Param("id") String id, @Param("version") Long version, @Param("name") String name,
                   @Param("actor") String actor, @Param("now") String now);
    /**
     * 当前角色明确资源ID。
     * @param id 目标角色稳定业务ID
     * @return 角色明确绑定的资源ID集合
     */
    List<String> resourceIds(@Param("id") String id);
    /**
     * 当前角色明确成员。
     * @param id 目标角色稳定业务ID
     * @return 角色明确绑定的成员账号ID集合
     */
    List<String> userIds(@Param("id") String id);
    /**
     * 当前角色明确治理租户。
     * @param id 目标角色稳定业务ID
     * @return 角色明确绑定的治理租户集合
     */
    List<String> targets(@Param("id") String id);
    /**
     * 可授予的普通平台目录。
     * @return 限定范围内可授予的资源定义
     */
    List<ResourceVO> availableResources();
    /**
     * 有效成员完整路径上的资源定义。
     * @param userId 账号业务ID
     * @return 当前主体完整授权路径中的资源定义
     */
    List<ResourceVO> effectiveResources(@Param("userId") String userId);
    /**
     * 当前平台身份最早角色或分配、授权截止点。
     * @param userId 账号业务ID
     * @return 最早有效截止时间，无截止限制时可能为空
     */
    String snapshotExpiry(@Param("userId") String userId);
    /**
     * 平台域有效导航定义，服务层仅保留已授权功能及必要祖先。
     * @return 平台域有效导航菜单
     */
    List<MenuVO> navigationMenus();
    /**
     * 平台域已授权功能对应路由。
     * @param functionIds 已授权的全局功能业务ID集合
     * @return 已授权功能对应的路由定义
     */
    List<RouterVO> navigationRoutes(@Param("funcIds") List<String> functionIds);
    /**
     * 普通治理许可，目标租户必须来自同一路径分配。
     * @param userId 账号业务ID
     * @param permission 待校验的治理资源权限编码
     * @param tenantId 租户业务ID
     * @return 满足完整治理路径的记录数，大于0表示存在许可
     */
    int permission(@Param("userId") String userId, @Param("permission") String permission,
                   @Param("tenantId") String tenantId);
    /**
     * 普通治理角色对某动作的明确目标集合。
     * @param userId 账号业务ID
     * @param permission 待校验的治理资源权限编码
     * @return 当前主体可执行该治理操作的目标租户集合
     */
    List<String> manageableTenants(@Param("userId") String userId, @Param("permission") String permission);
    /**
     * 撤销旧普通平台角色功能；显式完整配置后再登记。
     * @param id 目标角色稳定业务ID
     * @param actor 已核验的操作主体或当前登录上下文
     * @param now 当前业务时间
     */
    void revokeFunctions(@Param("id") String id, @Param("actor") String actor, @Param("now") String now);
    /**
     * 撤销旧普通平台角色关系；显式完整配置后再登记。
     * @param id 目标角色稳定业务ID
     * @param actor 已核验的操作主体或当前登录上下文
     * @param now 当前业务时间
     */
    void revokeResources(@Param("id") String id, @Param("actor") String actor, @Param("now") String now);
    /**
     * 撤销普通平台角色分配。
     * @param id 目标角色稳定业务ID
     * @param actor 已核验的操作主体或当前登录上下文
     * @param now 当前业务时间
     */
    void revokeAssignments(@Param("id") String id, @Param("actor") String actor, @Param("now") String now);
    /**
     * 核对可管理真实租户存在。
     * @param id 目标记录主键或待写入记录主键
     * @return 存在的目标租户记录数
     */
    int tenantExists(@Param("id") String id);
    /**
     * 删除普通平台角色。
     * @param id 目标角色稳定业务ID
     * @param version 用于并发控制的预期记录版本
     * @return 实际受影响的记录行数
     */
    int deleteRole(@Param("id") String id, @Param("version") Long version);
    /**
     * 登记一个固定平台或目标租户分配。
     * @param id 目标记录主键或待写入记录主键
     * @param role 已校验范围及稳定标识的角色
     * @param userId 账号业务ID
     * @param scopeType 角色分配作用域类型
     * @param scopeRef 角色分配作用域引用
     * @param actor 已核验的操作主体或当前登录上下文
     * @param now 当前业务时间
     * @return 实际受影响的记录行数
     */
    int assign(@Param("id") String id, @Param("role") RoleVO role, @Param("userId") String userId,
               @Param("scopeType") String scopeType, @Param("scopeRef") String scopeRef,
               @Param("actor") String actor, @Param("now") String now);
}
