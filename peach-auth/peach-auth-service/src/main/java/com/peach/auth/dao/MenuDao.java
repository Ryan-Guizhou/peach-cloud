package com.peach.auth.dao;

import com.peach.auth.qo.MenuQO;
import com.peach.auth.qo.PlatformCatalogQO;
import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.auth.entity.MenuDO;
import com.peach.auth.vo.MenuVO;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;

import java.util.Collection;
import java.util.List;

/**
 * 菜单数据访问。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 16:59
 */
@Indexed
@MybatisDao
public interface MenuDao extends PeachDao<MenuDO, MenuVO> {

    List<MenuVO> selectByQO(MenuQO menuQO);

    List<MenuVO> selectByFuncCodes(@Param("tenantId") String tenantId,
                                   @Param("funcCodes") Collection<String> funcCodes);
    /** 查询同租户内可见目录，仅供补齐已授权菜单的父链。 */
    List<MenuVO> selectCatalogs(@Param("tenantId") String tenantId);
    /**
     * 只按已验证的全局功能稳定ID读取导航，不使用历史租户功能编码匹配。
     * @param funcIds 已授权全局功能ID集合
     * @return 当前授权可见导航
     */
    List<MenuVO> selectGlobalByFuncIds(@Param("funcIds") Collection<String> funcIds);
    /**
     * 分页读取全局菜单定义；不读取租户私有记录。
     * @param query 全局目录条件
     * @return 定义列表
     */
    List<MenuVO> selectGlobalPage(PlatformCatalogQO query);

    /**
     * 读取指定未删除的全局定义。
     * @param id 定义ID
     * @return 全局定义或空
     */
    MenuVO selectGlobalById(@Param("id") String id);

    /**
     * 在治理写事务中锁定全局定义。
     * @param id 定义ID
     * @return 全局定义或空
     */
    MenuVO lockGlobalById(@Param("id") String id);

    /**
     * 新增全局定义，稳定编码由唯一索引保护。
     * @param row 全局定义
     * @return 影响行数
     */
    int insertGlobal(MenuDO row);

    /**
     * 版本条件下更新全局定义，禁止修改历史租户记录。
     * @param row 含原版本的全局定义
     * @return 影响行数
     */
    int updateGlobal(MenuDO row);

    /**
     * 统计引用指定全局目录的未删除子菜单。
     * @param id 父菜单ID
     * @return 子菜单数量
     */
    int countGlobalChildren(@Param("id") String id);

    /**
     * 统计仍引用指定全局路由的叶子菜单。
     * @param funcId 全局功能ID
     * @param url 路由地址
     * @return 引用数量
     */
    int countGlobalRouteReferences(@Param("funcId") String funcId, @Param("url") String url);
}
