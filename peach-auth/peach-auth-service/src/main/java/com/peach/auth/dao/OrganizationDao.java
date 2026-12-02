package com.peach.auth.dao;

import com.peach.auth.entity.OrganizationDO;
import com.peach.auth.qo.OrganizationQO;
import com.peach.auth.vo.OrganizationVO;
import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import org.springframework.stereotype.Indexed;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 机构数据访问。
 * <p>负责机构基础 CRUD 以及带查询条件的列表查询。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/8 14:10
 */
@Indexed
@MybatisDao
public interface OrganizationDao extends PeachDao<OrganizationDO, OrganizationVO> {

    List<OrganizationVO> selectByQO(OrganizationQO organizationQO);

    /**
     * 按可信租户及业务ID读取机构，包含技术根。
     * @param tenantId 租户业务ID
     * @param orgId 机构业务ID
     * @return 未删除机构或 null
     */
    OrganizationVO selectScopedById(@Param("tenantId") String tenantId, @Param("orgId") String orgId);

    /**
     * 只更新业务机构允许编辑的基础资料；父节点、状态及归属不能通过此入口变更。
     * @param row 已确认范围和版本的机构资料
     * @return 影响行数
     */
    int updateScopedDetails(OrganizationDO row);

    /**
     * 检查当前数据库中仍引用该机构的主数据与业务记录。
     * @param tenantId 可信租户业务ID
     * @param orgId 机构业务ID
     * @return 存在任何已知引用时大于0
     */
    int countReferences(@Param("tenantId") String tenantId, @Param("orgId") String orgId);

    /**
     * 按机构及租户范围、当前版本逻辑删除非根节点。
     * @param row 已核验的机构及当前版本
     * @return 影响行数
     */
    int deleteScoped(OrganizationDO row);

    /**
     * 租户重命名时同步技术根名称；只允许租户生命周期事务调用。
     * @param tenantId 租户业务ID
     * @param orgId 根机构业务ID
     * @param name 租户新名称
     * @param actorId 操作人业务ID
     * @param now 当前业务时间
     * @return 影响行数
     */
    int renameRoot(@Param("tenantId") String tenantId, @Param("orgId") String orgId,
                   @Param("name") String name, @Param("actorId") String actorId, @Param("now") String now);
    /**
     * 读取同租户完整子树，供移动预览及路径版本更新使用。
     * @param tenantId 目标租户业务ID
     * @param path 当前节点的物化机构路径
     * @return 当前租户指定路径下的机构子树
     */
    List<OrganizationVO> selectSubtree(@Param("tenantId") String tenantId, @Param("path") String path);

    /**
     * 统计本租户组织作用域分配，移动须显式确认范围变化。
     * @param tenantId 目标租户业务ID
     * @return 符合限定条件的记录数量
     */
    int countOrganizationAssignments(@Param("tenantId") String tenantId);

    /**
     * 持有树锁后逐节点更新物化路径、层级及直接父节点。
     * @param row 已校验且包含目标范围及并发版本的记录
     * @return 实际受影响的记录行数
     */
    int moveScoped(OrganizationDO row);

    /**
     * 在租户锁内按目标机构及原版本更新机构状态。
     * @param row 已校验且包含目标范围及并发版本的记录
     * @return 实际受影响的记录行数
     */
    int statusScoped(OrganizationDO row);
}
