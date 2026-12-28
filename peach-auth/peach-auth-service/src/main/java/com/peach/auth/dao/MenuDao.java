package com.peach.auth.dao;

import com.peach.auth.qo.MenuQO;
import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.auth.entity.MenuDO;
import com.peach.auth.vo.MenuVO;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 菜单数据访问。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 16:59
 */
@MybatisDao
public interface MenuDao extends PeachDao<MenuDO, MenuVO> {

    /**
     * 按菜单筛选条件加载导航项。
     *
     * @param menuQO 菜单筛选条件
     * @return 匹配的菜单
     */
    List<MenuVO> selectByQO(MenuQO menuQO);

    /**
     * 按功能编码集合查找关联菜单。
     *
     * @param funcCodes 功能编码集合
     * @return 关联菜单列表
     */
    List<MenuVO> selectByFuncCodes(@Param("funcCodes") Collection<String> funcCodes);

    /**
     * 查询可见目录，仅供补齐已授权菜单的父链。
     *
     * @return 可见目录列表
     */
    List<MenuVO> selectCatalogs();
}
