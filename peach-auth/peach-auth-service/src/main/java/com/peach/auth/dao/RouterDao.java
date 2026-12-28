package com.peach.auth.dao;

import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.auth.entity.RouterDO;
import com.peach.auth.qo.RouterQO;
import com.peach.auth.vo.RouterVO;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 路由数据访问。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 17:45
 */
@MybatisDao
public interface RouterDao extends PeachDao<RouterDO, RouterVO> {

    /**
     * 按路由条件查询页面定义。
     *
     * @param routerQO 路由筛选条件
     * @return 路由列表
     */
    List<RouterVO> selectByQO(RouterQO routerQO);

    /**
     * 统计占用路由编码的记录，更新时排除自身。
     *
     * @param routerDO 待检查的路由
     * @return 占用编码的记录数
     */
    int countByRouterCode(RouterDO routerDO);

    /**
     * 查询指定功能对应的路由。
     *
     * @param funcCodes 功能编码集合
     * @return 功能路由列表
     */
    List<RouterVO> selectByFuncCodes(@Param("funcCodes") Collection<String> funcCodes);

    /**
     * 加载无需功能授权的公共路由。
     *
     * @return 公共路由列表
     */
    List<RouterVO> selectPublicRouters();
}
