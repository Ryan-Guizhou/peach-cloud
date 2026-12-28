package com.peach.auth.dao;

import com.peach.auth.entity.AuthPartyDO;
import com.peach.auth.vo.AuthPartyVO;
import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;

import java.util.List;

/**
 * 认证参与方数据访问。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 17:48
 */
@MybatisDao
public interface AuthPartyDao extends PeachDao<AuthPartyDO, AuthPartyVO> {

    /**
     * 查询绑定指定角色的用户账号列表。
     *
     * @param query 角色绑定查询条件
     * @return 用户账号列表
     */
    List<String> selectUserCodesByRole(AuthPartyDO query);
}
