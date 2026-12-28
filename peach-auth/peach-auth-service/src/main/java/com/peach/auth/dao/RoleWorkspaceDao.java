package com.peach.auth.dao;

import com.peach.auth.entity.AuthFunctionDO;
import com.peach.auth.entity.AuthPartyDO;
import com.peach.auth.entity.AuthResourceDO;
import com.peach.auth.entity.RoleDO;
import com.peach.auth.vo.AuthResourceVO;
import com.peach.auth.vo.MenuVO;
import com.peach.auth.vo.RoleVO;
import com.peach.auth.vo.UserVO;
import com.peach.common.annoation.MybatisDao;
import com.peach.satoken.context.UserContext;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 角色工作区的限定作用域查询与原子写入；role 携带服务端验证后的机构。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 21:00
 */
@MybatisDao
public interface RoleWorkspaceDao {

    /**
     * 锁定角色，串行化当前工作区写操作；不存在或不在当前范围时返回空。
     *
     * @param id 角色 ID
     * @param actor 当前登录上下文
     * @return 已锁定的角色
     */
    RoleVO lockRole(@Param("id") String id, @Param("actor") UserContext actor);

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
     * 逻辑删除该角色当前功能授权，随后由保留项恢复。
     *
     * @param role 已校验范围的角色
     */
    void deleteFunctions(RoleDO role);

    /**
     * 逻辑删除该角色当前资源授权，随后由保留项恢复。
     *
     * @param role 已校验范围的角色
     */
    void deleteResources(RoleDO role);

    /**
     * 逻辑删除该角色当前成员，随后由保留项恢复。
     *
     * @param role 已校验范围的角色
     */
    void deleteMembers(RoleDO role);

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
     * 锁定当前机构内用户；不存在、已删除或未绑定时返回空。
     *
     * @param orgId 目标机构
     * @param userCode 目标账号
     * @return 已锁定用户
     */
    UserVO lockUser(@Param("orgId") String orgId, @Param("userCode") String userCode);

    /**
     * 替换用户角色前逻辑删除当前机构的旧绑定，保留其他机构绑定。
     *
     * @param orgId 目标机构
     * @param userCode 目标账号
     */
    void deleteUserRoles(@Param("orgId") String orgId, @Param("userCode") String userCode);
}
