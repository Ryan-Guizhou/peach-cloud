package com.peach.auth.dao;

import com.peach.auth.entity.UserOrgDO;
import com.peach.auth.vo.UserOrgVO;
import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户Org数据访问。
 * 用于维护用户与机构之间的绑定关系，以及登录时的当前机构上下文查询。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/8 14:10
 */
@MybatisDao
public interface UserOrgDao extends PeachDao<UserOrgDO, UserOrgVO> {

    /**
     * 列出用户的机构归属。
     *
     * @param userId 用户标识
     * @return 用户机构关系列表
     */
    List<UserOrgVO> selectByUserId(@Param("userId") String userId);

    /**
     * 机构停用或删除前取得需撤销权限缓存的账号。
     * @param orgId 目标机构
     * @return 机构内有效绑定的账号
     */
    List<String> selectUserCodesByOrg(@Param("orgId") String orgId);
}
