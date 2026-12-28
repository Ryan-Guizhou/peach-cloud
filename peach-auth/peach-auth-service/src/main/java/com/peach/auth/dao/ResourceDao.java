package com.peach.auth.dao;

import com.peach.auth.qo.ResourceQO;
import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.auth.entity.ResourceDO;
import com.peach.auth.vo.ResourceVO;

import java.util.List;

/**
 * 资源数据访问。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 17:44
 */
@MybatisDao
public interface ResourceDao extends PeachDao<ResourceDO, ResourceVO> {

    /**
     * 查询满足筛选条件的功能资源。
     *
     * @param resourceQO 资源筛选条件
     * @return 资源列表
     */
    List<ResourceVO> selectByQO(ResourceQO resourceQO);
    /**
     * 统计资源在当前应用与功能下的授权引用。
     *
     * @param query 查询条件
     * @return 授权引用数
     */
    int countReferences(ResourceDO query);
}
