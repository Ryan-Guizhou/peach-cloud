package com.peach.auth.dao;

import com.peach.auth.vo.FunctionVO;
import com.peach.auth.vo.ResourceVO;
import com.peach.common.annoation.MybatisDao;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;

import java.util.List;

/**
 * 租户初始能力开通数据访问；仅以明确登记的全局业务ID建立能力上限。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1
 */
@Indexed
@MybatisDao
public interface TenantEntitlementDao {

    /** 锁定所有显式标记为新租户必需的全局功能，包括配置不合法的记录。 */
    List<FunctionVO> lockRequiredFunctions();

    /** 锁定所有显式标记为新租户必需的全局资源。 */
    List<ResourceVO> lockRequiredResources();

    /** 仅当不存在历史授权记录时登记初始化功能授权，不恢复撤销记录。 */
    int insertInitialFunction(@Param("id") String id, @Param("tenantId") String tenantId,
                              @Param("funcId") String funcId, @Param("now") String now);

    /** 仅当不存在历史授权记录时登记初始化资源授权。 */
    int insertInitialResource(@Param("id") String id, @Param("tenantId") String tenantId,
                              @Param("resourceId") String resourceId, @Param("now") String now);

    /** 统计当前有效的指定功能授权。 */
    int countEnabledFunction(@Param("tenantId") String tenantId, @Param("funcId") String funcId,
                             @Param("now") String now);

    /** 统计当前有效的指定资源授权。 */
    int countEnabledResource(@Param("tenantId") String tenantId, @Param("resourceId") String resourceId,
                             @Param("now") String now);
}
