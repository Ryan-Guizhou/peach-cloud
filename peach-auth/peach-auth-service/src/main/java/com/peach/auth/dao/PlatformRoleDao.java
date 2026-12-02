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
 * @CreateTime 2026/12/1
 */
@Indexed
@MybatisDao
public interface PlatformRoleDao {
    /** 查询当前有效平台身份，包括显式普通平台角色。 */
    PlatformMemberVO identity(@Param("userId") String userId);
    /** 读取平台角色列表。 */
    List<RoleVO> roles();
    /** 查询指定普通平台角色。 */
    RoleVO role(@Param("id") String id);
    /** 创建普通平台角色。 */
    int insertRole(@Param("id") String id, @Param("code") String code, @Param("name") String name,
                   @Param("actor") String actor, @Param("now") String now);
    /** CAS更新普通角色。 */
    int updateRole(@Param("id") String id, @Param("version") Long version, @Param("name") String name,
                   @Param("actor") String actor, @Param("now") String now);
    /** 当前角色明确资源ID。 */
    List<String> resourceIds(@Param("id") String id);
    /** 当前角色明确成员。 */
    List<String> userIds(@Param("id") String id);
    /** 当前角色明确治理租户。 */
    List<String> targets(@Param("id") String id);
    /** 可授予的普通平台目录。 */
    List<ResourceVO> availableResources();
    /** 有效成员完整路径上的资源定义。 */
    List<ResourceVO> effectiveResources(@Param("userId") String userId);
    /** 当前平台身份最早角色或分配、授权截止点。 */
    String snapshotExpiry(@Param("userId") String userId);
    /** 平台域有效导航定义，服务层仅保留已授权功能及必要祖先。 */
    List<MenuVO> navigationMenus();
    /** 平台域已授权功能对应路由。 */
    List<RouterVO> navigationRoutes(@Param("funcIds") List<String> functionIds);
    /** 普通治理许可，目标租户必须来自同一路径分配。 */
    int permission(@Param("userId") String userId, @Param("permission") String permission,
                   @Param("tenantId") String tenantId);
    /** 普通治理角色对某动作的明确目标集合。 */
    List<String> manageableTenants(@Param("userId") String userId, @Param("permission") String permission);
    /** 撤销旧普通平台角色功能；显式完整配置后再登记。 */
    void revokeFunctions(@Param("id") String id, @Param("actor") String actor, @Param("now") String now);
    /** 撤销旧普通平台角色关系；显式完整配置后再登记。 */
    void revokeResources(@Param("id") String id, @Param("actor") String actor, @Param("now") String now);
    /** 撤销普通平台角色分配。 */
    void revokeAssignments(@Param("id") String id, @Param("actor") String actor, @Param("now") String now);
    /** 核对可管理真实租户存在。 */
    int tenantExists(@Param("id") String id);
    /** 删除普通平台角色。 */
    int deleteRole(@Param("id") String id, @Param("version") Long version);
    /** 登记一个固定平台或目标租户分配。 */
    int assign(@Param("id") String id, @Param("role") RoleVO role, @Param("userId") String userId,
               @Param("scopeType") String scopeType, @Param("scopeRef") String scopeRef,
               @Param("actor") String actor, @Param("now") String now);
}
