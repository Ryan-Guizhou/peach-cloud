package com.peach.auth.dao;

import com.peach.auth.entity.OrganizationDO;
import com.peach.auth.qo.OrganizationQO;
import com.peach.auth.vo.OrganizationVO;
import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;

import java.util.List;

/**
 * 机构数据访问。
 * 负责机构基础 CRUD 以及带查询条件的列表查询。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/8 14:10
 */
@MybatisDao
public interface OrganizationDao extends PeachDao<OrganizationDO, OrganizationVO> {

    /**
     * 按机构查询条件加载匹配的组织。
     *
     * @param organizationQO 机构筛选条件
     * @return 机构列表
     */
    List<OrganizationVO> selectByQO(OrganizationQO organizationQO);

    /**
     * 锁定有效机构，防止删除与更新并发。
     *
     * @param id 机构 ID
     * @return 机构，不存在时为空
     */
    OrganizationVO lockById(String id);

    /**
     * 机构删除时同事务停用关联授权，保留历史记录。
     *
     * @param id 待删除机构 ID
     */
    void retireUserOrganizations(String id);

    /**
     * 机构删除时同事务停用关联授权，保留历史记录。
     *
     * @param id 待删除机构 ID
     */
    void retireRoleMembers(String id);

    /**
     * 机构删除时同事务停用关联授权，保留历史记录。
     *
     * @param id 待删除机构 ID
     */
    void retireFunctionGrants(String id);

    /**
     * 机构删除时同事务停用关联授权，保留历史记录。
     *
     * @param id 待删除机构 ID
     */
    void retireResourceGrants(String id);

    /**
     * 机构删除时同事务停用关联授权，保留历史记录。
     *
     * @param id 待删除机构 ID
     */
    void retireRoles(String id);
}
