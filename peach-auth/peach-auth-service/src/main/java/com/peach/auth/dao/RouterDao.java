package com.peach.auth.dao;

import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.auth.entity.RouterDO;
import com.peach.auth.qo.RouterQO;
import com.peach.auth.vo.RouterVO;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;

import java.util.Collection;
import java.util.List;

/**
 * 路由数据访问。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 17:45
 */
@Indexed
@MybatisDao
public interface RouterDao extends PeachDao<RouterDO, RouterVO> {

    List<RouterVO> selectByQO(RouterQO routerQO);

    int countByRouterCode(RouterDO routerDO);

    List<RouterVO> selectByFuncCodes(@Param("tenantId") String tenantId,
                                     @Param("funcCodes") Collection<String> funcCodes);

    List<RouterVO> selectPublicRouters(@Param("tenantId") String tenantId);
    /**
     * 只按已验证的全局功能稳定ID读取导航，不使用历史租户功能编码匹配。
     * @param funcIds 已授权全局功能ID集合
     * @return 当前授权可见导航
     */
    List<RouterVO> selectGlobalByFuncIds(@Param("funcIds") Collection<String> funcIds);
}
