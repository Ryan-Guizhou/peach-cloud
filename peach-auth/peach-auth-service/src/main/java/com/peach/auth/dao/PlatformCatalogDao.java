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
 * @CreateTime 2026/12/1 00:00
 */
@Indexed
@MybatisDao
public interface PlatformCatalogDao {

    /**
     * 按平台目录查询条件读取全局功能定义，不读取客户自定义数据。
     * @param query 包含平台目录分页及过滤条件的查询
     * @return 符合查询条件的全局功能定义列表
     */
    List<FunctionVO> selectFunctions(PlatformCatalogQO query);

    /**
     * 按平台目录查询条件读取全局资源定义。
     * @param query 包含平台目录分页及过滤条件的查询
     * @return 符合查询条件的全局资源定义列表
     */
    List<ResourceVO> selectResources(PlatformCatalogQO query);

    /**
     * 按稳定ID锁定全局功能定义，串行化目录写入。
     * @param id 全局目录定义的稳定业务ID
     * @return 锁定的功能定义，不存在时为空
     */
    FunctionVO lockFunction(@Param("id") String id);

    /**
     * 按稳定ID查询全局资源定义。
     * @param id 全局目录定义的稳定业务ID
     * @return 目标资源定义，不存在时为空
     */
    ResourceVO selectResource(@Param("id") String id);

    /**
     * 按稳定ID锁定全局资源定义。
     * @param id 全局目录定义的稳定业务ID
     * @return 锁定的资源定义，不存在时为空
     */
    ResourceVO lockResource(@Param("id") String id);

    /**
     * 新增全局功能定义，保持目录业务编码唯一。
     * @param row 已校验且包含目标范围及并发版本的记录
     * @return 实际受影响的记录行数
     */
    int insertFunction(FunctionDO row);

    /**
     * 更新已校验的全局功能定义。
     * @param row 已校验且包含目标范围及并发版本的记录
     * @return 实际受影响的记录行数
     */
    int updateFunction(FunctionDO row);

    /**
     * 新增关联全局功能的资源定义。
     * @param row 已校验且包含目标范围及并发版本的记录
     * @return 实际受影响的记录行数
     */
    int insertResource(ResourceDO row);

    /**
     * 更新已校验的全局资源定义。
     * @param row 已校验且包含目标范围及并发版本的记录
     * @return 实际受影响的记录行数
     */
    int updateResource(ResourceDO row);

    /**
     * 统计目标功能仍被引用的记录，供删除前校验。
     * @param id 全局目录定义的稳定业务ID
     * @return 符合限定条件的记录数量
     */
    int countFunctionReferences(@Param("id") String id);

    /**
     * 统计目标资源仍被引用的记录，供删除前校验。
     * @param id 全局目录定义的稳定业务ID
     * @return 符合限定条件的记录数量
     */
    int countResourceReferences(@Param("id") String id);
}
