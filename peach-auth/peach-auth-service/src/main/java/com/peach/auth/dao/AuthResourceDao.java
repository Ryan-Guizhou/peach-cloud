package com.peach.auth.dao;

import com.peach.auth.entity.AuthResourceDO;
import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.auth.vo.AuthResourceVO;
import com.peach.auth.vo.UserOrgVO;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;

import java.util.Collection;
import java.util.List;

/**
 * 认证资源数据访问。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 17:47
 */
@Indexed
@MybatisDao
public interface AuthResourceDao extends PeachDao<AuthResourceDO, AuthResourceVO> {

    List<AuthResourceVO> selectByPartyCodes(@Param("tenantId") String tenantId,
                                            @Param("orgId") String orgId,
                                            @Param("partyCodes") Collection<String> partyCodes);
    /**
     * 计算已验证租户机构绑定下初始管理员的普通全局授权。
     * @param actor 实际用户租户机构绑定
     * @return 同一完整稳定角色路径上的有效许可
     */
    List<AuthResourceVO> selectStableByBinding(@Param("actor") UserOrgVO actor);

    /**
     * 查询账号及该租户全部可能影响当前权限路径的最早有效截止点。
     * @param actor 已核验的操作者及上下文
     * @return 最早有效截止时间，无截止限制时可能为空
     */
    String snapshotExpiry(@Param("actor") UserOrgVO actor);
}
