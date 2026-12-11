package com.peach.auth.dao;

import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.auth.entity.AuthFunctionDO;
import com.peach.auth.vo.AuthFunctionVO;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 认证功能数据访问。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 17:47
 */
@MybatisDao
public interface AuthFunctionDao extends PeachDao<AuthFunctionDO, AuthFunctionVO> {

    List<AuthFunctionVO> selectByPartyCodes(@Param("orgId") String orgId,
                                            @Param("partyCodes") Collection<String> partyCodes);
}
