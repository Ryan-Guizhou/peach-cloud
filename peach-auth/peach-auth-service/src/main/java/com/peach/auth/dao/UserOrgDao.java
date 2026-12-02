package com.peach.auth.dao;

import com.peach.auth.entity.UserOrgDO;
import com.peach.auth.vo.UserOrgVO;
import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;

import java.util.List;

/**
 * 用户Org数据访问。
 * <p>用于维护用户与租户、机构之间的绑定关系，以及登录时的当前机构上下文查询。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/8 14:10
 */
@Indexed
@MybatisDao
public interface UserOrgDao extends PeachDao<UserOrgDO, UserOrgVO> {
    /**
     * 查询该租户绑定的用户，用于状态变更后的定向会话撤销。
     * @param tenantId 租户业务 ID
     * @return 去重的用户 ID
     */
    List<String> selectUserIdsByTenantId(@Param("tenantId") String tenantId);

    List<UserOrgVO> selectByUserId(@Param("userId") String userId);

    List<UserOrgVO> selectByUserIdAndTenantId(@Param("userId") String userId, @Param("tenantId") String tenantId);

    /** 成员锁与租户锁内先停用归属，保留历史关系并清除默认机构。 */
    int disableMemberOrganizations(@Param("tenantId") String tenantId, @Param("userId") String userId,
                                    @Param("actor") String actor, @Param("now") String now);

    /** 显式恢复或新增某个已校验机构归属；不会赋予任何角色。 */
    int assignMemberOrganization(@Param("id") String id, @Param("tenantId") String tenantId,
                                  @Param("userId") String userId, @Param("orgId") String orgId,
                                  @Param("isDefault") boolean isDefault, @Param("actor") String actor,
                                  @Param("now") String now);
}
