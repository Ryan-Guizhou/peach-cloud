package com.peach.auth.dao;

import com.peach.auth.qo.RoleQO;
import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.auth.entity.RoleDO;
import com.peach.auth.vo.RoleVO;

import java.util.List;
import org.apache.ibatis.annotations.Param;

/**
 * 角色数据访问。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 17:44
 */
@MybatisDao
public interface RoleDao extends PeachDao<RoleDO, RoleVO> {

    /**
     * 获取用户绑定的角色。
     *
     * @param roleQO 角色筛选条件
     * @return 用户角色列表
     */
    List<RoleVO> selectByUser(RoleQO roleQO);

    /**
     * 按角色属性筛选角色列表。
     *
     * @param roleQO 角色筛选条件
     * @return 匹配的角色
     */
    List<RoleVO> selectByQO(RoleQO roleQO);

    /**
     * 创建或恢复目标机构的预制管理员角色。
     *
     * @param orgId 目标机构
     * @param operator 操作人 ID
     */
    void provisionAdministratorRole(@Param("orgId") String orgId, @Param("operator") String operator);

    /**
     * 为预制管理员账号建立目标机构绑定，不改变其默认机构。
     *
     * @param orgId 目标机构
     * @param operator 操作人 ID
     */
    void provisionAdministratorOrganization(@Param("orgId") String orgId, @Param("operator") String operator);

    /**
     * 将预制管理员账号绑定到目标机构的管理员角色。
     *
     * @param orgId 目标机构
     * @param operator 操作人 ID
     */
    void provisionAdministratorMember(@Param("orgId") String orgId, @Param("operator") String operator);

    /**
     * 补齐预制管理员角色的有效功能授权，不改变其他角色。
     *
     * @param operator 操作人 ID
     */
    void provisionAdministratorFunctions(@Param("operator") String operator);

    /**
     * 补齐预制管理员角色的有效资源授权，不改变其他角色。
     *
     * @param operator 操作人 ID
     */
    void provisionAdministratorResources(@Param("operator") String operator);

    /**
     * 固定顺序锁定预制管理员角色，使自动补齐与角色工作区保存串行。
     *
     * @return 已锁定的角色
     */
    List<RoleVO> lockProvisionedAdministrators();

    /**
     * 查询需要刷新权限缓存的全部有效角色。
     *
     * @return 角色的机构与编码
     */
    List<RoleVO> selectPermissionRoles();
}
