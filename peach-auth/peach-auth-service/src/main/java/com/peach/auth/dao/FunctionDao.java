package com.peach.auth.dao;

import com.peach.auth.entity.FunctionDO;
import com.peach.auth.qo.FunctionQO;
import com.peach.auth.vo.FunctionVO;
import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;

import java.util.List;

/**
 * 功能数据访问。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 17:46
 */
@MybatisDao
public interface FunctionDao extends PeachDao<FunctionDO, FunctionVO> {
    /**
     * 按功能条件查询，返回稳定排序的完整树数据。
     *
     * @param query 功能查询条件
     * @return 稳定排序的功能列表
     */
    List<FunctionVO> selectByQO(FunctionQO query);

    /**
     * 锁定功能定义；调用方必须在事务内使用，同一功能的资源维护共享此锁。
     *
     * @param query 查询条件
     * @return 命中的功能记录，未命中时为空
     */
    FunctionVO lockByCode(FunctionDO query);

    /**
     * 统计当前功能下的下级、资源、菜单、路由及授权引用。
     *
     * @param query 查询条件
     * @return 关联引用数量
     */
    int countReferences(FunctionDO query);
}
