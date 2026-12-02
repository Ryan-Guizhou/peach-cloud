package com.peach.auth.dao;

import com.peach.auth.vo.AuthorizationPathVO;
import com.peach.common.annoation.MybatisDao;
import com.peach.satoken.context.UserContext;
import com.peach.satoken.data.FieldGrant;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;
import java.util.List;

/**
 * 通过稳定身份、角色分配与能力上限编译授权路径。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1
 */
@Indexed
@MybatisDao
public interface AuthorizationDao {
    /** 按当前可信身份和已注册资源查询完整操作路径。 */
    List<AuthorizationPathVO> paths(@Param("actor") UserContext actor, @Param("business") String business,
                                     @Param("operation") String operation, @Param("resources") List<String> resources);

    /** 查询同一路径上且能力上限有效的字段许可。 */
    List<FieldGrant> fields(@Param("tenantId") String tenantId, @Param("roleId") String roleId,
                           @Param("business") String business, @Param("operation") String operation);

    /** 复核一条已注册策略中的所有机构引用。 */
    int countOrganizations(@Param("tenantId") String tenantId, @Param("ids") List<String> ids);
}
