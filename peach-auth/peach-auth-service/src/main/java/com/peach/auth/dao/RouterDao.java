package com.peach.auth.dao;

import com.peach.auth.qo.PlatformCatalogQO;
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
    /**
     * 分页读取全局路由定义；不读取租户私有记录。
     * @param query 全局目录条件
     * @return 定义列表
     */
    List<RouterVO> selectGlobalPage(PlatformCatalogQO query);

    /**
     * 读取指定未删除的全局定义。
     * @param id 定义ID
     * @return 全局定义或空
     */
    RouterVO selectGlobalById(@Param("id") String id);

    /**
     * 在治理写事务中锁定全局定义。
     * @param id 定义ID
     * @return 全局定义或空
     */
    RouterVO lockGlobalById(@Param("id") String id);

    /**
     * 新增全局定义，稳定编码由唯一索引保护。
     * @param row 全局定义
     * @return 影响行数
     */
    int insertGlobal(RouterDO row);

    /**
     * 版本条件下更新全局定义，禁止修改历史租户记录。
     * @param row 含原版本的全局定义
     * @return 影响行数
     */
    int updateGlobal(RouterDO row);

    /**
     * 锁定全局路由地址对应的定义，避免并发菜单绑定与路由撤销。
     * @param url 路由地址
     * @return 全局路由或空
     */
    RouterVO lockGlobalByUrl(@Param("url") String url);
}
