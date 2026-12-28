package com.peach.auth.dao;

import com.peach.auth.entity.AuthResourceDO;
import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.auth.vo.AuthResourceVO;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 认证资源数据访问。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 17:47
 */
@MybatisDao
public interface AuthResourceDao extends PeachDao<AuthResourceDO, AuthResourceVO> {

    /**
     * 按机构和授权主体查询资源授权。
     *
     * @param orgId 机构标识
     * @param partyCodes 授权主体编码集合
     * @return 主体资源授权列表
     */
    List<AuthResourceVO> selectByPartyCodes(@Param("orgId") String orgId,
                                            @Param("partyCodes") Collection<String> partyCodes);
}
