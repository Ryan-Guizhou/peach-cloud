package com.peach.auth.dao;

import com.peach.auth.entity.UserOrgDO;
import com.peach.auth.vo.UserOrgVO;
import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户Org数据访问。
 * <p>用于维护用户与机构之间的绑定关系，以及登录时的当前机构上下文查询。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/8 14:10
 */
@MybatisDao
public interface UserOrgDao extends PeachDao<UserOrgDO, UserOrgVO> {

    List<UserOrgVO> selectByUserId(@Param("userId") String userId);
}
