package com.peach.auth.dao;

import com.peach.auth.entity.AuthFunctionDO;
import com.peach.auth.entity.AuthPartyDO;
import com.peach.auth.entity.AuthResourceDO;
import com.peach.auth.entity.RoleDO;
import com.peach.auth.vo.AuthResourceVO;
import com.peach.auth.vo.FunctionVO;
import com.peach.auth.vo.ResourceVO;
import com.peach.auth.vo.MenuVO;
import com.peach.auth.vo.RoleVO;
import com.peach.auth.vo.UserVO;
import com.peach.common.annoation.MybatisDao;
import com.peach.satoken.context.UserContext;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;

import java.util.List;

/**
 * 角色工作区的限定作用域查询与原子写入；role 携带服务端验证后的租户和机构。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 21:00
 */
@Indexed
@MybatisDao
public interface RoleWorkspaceDao {

    /**
     * 查询当前有效租户管理员完整分配路径。
     * @param actor 已核验的操作主体或当前登录上下文
     * @return 有效租户管理员路径数量
     */
    int hasTenantAdmin(@Param("actor") UserContext actor);

    /**
     * 读取租户已开通全局功能，供工作区选择。
     * @param tenantId 租户业务ID
     * @return 租户已开通的可选全局功能
     */
    List<FunctionVO> availableFunctions(@Param("tenantId") String tenantId);

    /**
     * 读取租户已开通普通全局资源，不将FIELD写入AUTH_RESOURCE。
     * @param tenantId 租户业务ID
     * @return 限定范围内可授予的资源定义
     */
    List<ResourceVO> availableResources(@Param("tenantId") String tenantId);
    /**
     * 读取真实租户技术根，仅用于内部角色存储锚点。
     * @param tenantId 租户业务ID
     * @return 真实租户技术根标识
     */
    String tenantRoot(@Param("tenantId") String tenantId);

    /**
     * 校验当前上下文是否拥有显式资源权限。
     *
     * @param actor 当前登录上下文
     * @param permission 资源权限编码
     * @return 有权限时大于 0
     */
    int hasPermission(@Param("actor") UserContext actor, @Param("permission") String permission);

    /**
     * 检查同一有效角色路径同时拥有机构管理能力、明确租户级角色范围和已启用的租户级数据策略。
     * 旧机构角色不能只凭按钮权限自动升级成全租户管理。
     * @param actor 当前可信身份
     * @param permission 已注册的机构操作资源
     * @param operation 固定机构业务操作编码
     * @return 有效路径数量
     */
    int hasTenantOrganizationPermission(@Param("actor") UserContext actor, @Param("permission") String permission,
                                        @Param("operation") String operation);

    /**
     * 锁定活跃租户授权写入范围，先于角色锁获取。
     * @param tenantId 租户业务ID
     * @return 锁定的有效租户标识
     */
    String lockTenantAuthority(@Param("tenantId") String tenantId);

    /**
     * 查询当前机构内具备显式转授许可的有效功能。
     * @param actor 已核验的操作主体或当前登录上下文
     * @return 可转授功能编码集合
     */
    List<String> delegableFunctionCodes(@Param("actor") UserContext actor);

    /**
     * 功能及资源必须位于同一个有效且可转授的角色路径。
     * @param actor 已核验的操作主体或当前登录上下文
     * @return 完整路径上可转授的资源授权
     */
    List<AuthResourceVO> delegableResources(@Param("actor") UserContext actor);

    /**
     * 区分当前有效授权与尚未删除但已停用的功能。
     * @param role 已校验范围及稳定标识的角色
     * @return 当前有效的功能授权编码集合
     */
    List<String> activeFunctionCodes(RoleDO role);

    /**
     * 查询当前用户是否已经被分配目标角色。
     * @param role 已校验范围及稳定标识的角色
     * @param userId 账号业务ID
     * @return 符合限定的角色分配数量
     */
    int actorAssigned(@Param("role") RoleDO role, @Param("userId") String userId);

    /**
     * 查找尚需专用比较逻辑的行级、字段级与扩大范围策略。
     * @param role 已校验范围及稳定标识的角色
     * @return 符合上述条件的记录数量
     */
    int countExtendedPolicies(RoleDO role);

    /**
     * 查找角色已有转授许可，防止普通成员分配间接扩大转授权。
     * @param role 已校验范围及稳定标识的角色
     * @return 符合上述条件的记录数量
     */
    int countDelegableRoleGrants(RoleDO role);

    /**
     * 锁定角色，串行化当前工作区写操作；不存在或不在当前范围时返回空。
     *
     * @param id 角色 ID
     * @param actor 当前登录上下文
     * @return 已锁定的角色
     */
    RoleVO lockRole(@Param("id") String id, @Param("actor") UserContext actor);

    /**
     * 查询当前租户已开通且仍有效的功能定义。
     * @param tenantId 当前租户业务 ID
     * @return 有效功能编码
     */
    List<String> entitledFunctionCodes(@Param("tenantId") String tenantId);

    /**
     * 查询父功能及资源开通均有效的资源定义。
     * @param tenantId 当前租户业务 ID
     * @return 有效资源业务 ID
     */
    List<String> entitledResourceIds(@Param("tenantId") String tenantId);

    /**
     * 读取角色已授权的功能编码。
     *
     * @param role 已校验范围的角色
     * @return 功能编码
     */
    List<String> functions(RoleDO role);

    /**
     * 读取角色已授权的资源。
     *
     * @param role 已校验范围的角色
     * @return 资源授权
     */
    List<AuthResourceVO> resources(RoleDO role);

    /**
     * 读取角色可选菜单。
     *
     * @param role 已校验范围的角色
     * @return 菜单
     */
    List<MenuVO> menus(RoleDO role);

    /**
     * 读取当前机构可分配用户。
     *
     * @param role 已校验范围的角色
     * @return 用户
     */
    List<UserVO> users(RoleDO role);

    /**
     * 读取已加入该角色的用户编码。
     *
     * @param role 已校验范围的角色
     * @return 用户编码
     */
    List<String> memberCodes(RoleDO role);

    /**
     * 撤销单项功能，保留其余授权的状态及转授属性。
     * @param role 已校验范围及稳定标识的角色
     * @param funcCode 待撤销的功能编码
     */
    void deleteFunction(@Param("role") RoleDO role, @Param("funcCode") String funcCode);

    /**
     * 撤销单项资源，清除已撤销项的转授许可。
     * @param role 已校验范围及稳定标识的角色
     * @param grant 待撤销的资源授权
     */
    void deleteResource(@Param("role") RoleDO role, @Param("grant") AuthResourceVO grant);

    /**
     * 撤销单个成员关系，不重建未变更的成员分配。
     * @param role 已校验范围及稳定标识的角色
     * @param userCode 待撤销关系的用户编码
     */
    void deleteMember(@Param("role") RoleDO role, @Param("userCode") String userCode);

    /**
     * 插入或恢复一条功能授权。
     *
     * @param row 功能授权
     */
    void insertFunction(AuthFunctionDO row);

    /**
     * 插入或恢复一条资源授权。
     *
     * @param row 资源授权
     */
    void insertResource(AuthResourceDO row);

    /**
     * 插入或恢复一条角色成员。
     *
     * @param row 角色成员
     */
    void insertMember(AuthPartyDO row);

    /**
     * 统计仍引用该角色的授权或成员。
     *
     * @param role 已校验范围的角色
     * @return 引用数量
     */
    int countReferences(RoleDO role);

    /**
     * 更新角色默认跳转地址。
     *
     * @param role 已校验范围的角色
     * @param url 站内跳转地址
     */
    void updateDefault(@Param("role") RoleDO role, @Param("url") String url);
    /**
     * 读取受保护初始管理员已显式绑定的全局功能定义。
     * @param role 服务端已校验的目标角色
     * @return 有效稳定功能授权
     */
    List<FunctionVO> selectStableFunctions(RoleDO role);

    /**
     * 读取同一稳定角色路径上的普通全局资源定义。
     * @param role 服务端已校验的目标角色
     * @return 有效稳定资源授权
     */
    List<ResourceVO> selectStableResources(RoleDO role);

    /**
     * 读取该角色全局功能关联的可见菜单及真实路由。
     * @param role 服务端已校验的目标角色
     * @return 可见全局菜单
     */
    List<MenuVO> selectStableMenus(RoleDO role);
}
