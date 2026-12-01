package com.peach.auth.dao;

import com.peach.auth.entity.FunctionDO;
import com.peach.auth.entity.ResourceDO;
import com.peach.auth.qo.PlatformCatalogQO;
import com.peach.auth.vo.FunctionVO;
import com.peach.auth.vo.ResourceVO;
import com.peach.common.annoation.MybatisDao;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;

import java.util.List;

/**
 * 平台全局目录专用数据访问。所有定义必须满足 TENANT_ID IS NULL，
 * 不修改历史租户私有定义，不直接下发权限。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1
 */
@Indexed
@MybatisDao
public interface PlatformCatalogDao {

    List<FunctionVO> selectFunctions(PlatformCatalogQO query);

    List<ResourceVO> selectResources(PlatformCatalogQO query);

    FunctionVO lockFunction(@Param("id") String id);

    ResourceVO selectResource(@Param("id") String id);

    ResourceVO lockResource(@Param("id") String id);

    int insertFunction(FunctionDO row);

    int updateFunction(FunctionDO row);

    int insertResource(ResourceDO row);

    int updateResource(ResourceDO row);

    int countFunctionReferences(@Param("id") String id);

    int countResourceReferences(@Param("id") String id);
}
