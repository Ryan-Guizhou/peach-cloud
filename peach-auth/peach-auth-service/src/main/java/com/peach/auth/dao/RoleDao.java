package com.peach.auth.dao;

import com.peach.auth.qo.RoleQO;
import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.auth.entity.RoleDO;
import com.peach.auth.vo.RoleVO;
import org.springframework.stereotype.Indexed;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 角色数据访问。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 17:44
 */
@Indexed
@MybatisDao
public interface RoleDao extends PeachDao<RoleDO, RoleVO> {

    List<RoleVO> selectByUser(RoleQO roleQO);

    List<RoleVO> selectByQO(RoleQO roleQO);

    /**
     * 新建租户的保留角色，显式写入稳定系统角色键。
     * @param role 已校验归属的系统角色
     * @return 影响行数
     */
    int insertReservedRole(RoleDO role);

    /**
     * 查询租户技术根上的保留角色编码，包括已删除记录以识别唯一键冲突。
     * @param tenantId 真实租户业务ID
     * @param orgId 已核验的技术根机构ID
     * @param roleCode 系统保留角色编码
     * @return 现有角色；不存在时返回空
     */
    RoleVO selectReservedRole(@Param("tenantId") String tenantId, @Param("orgId") String orgId,
                              @Param("roleCode") String roleCode);
}
