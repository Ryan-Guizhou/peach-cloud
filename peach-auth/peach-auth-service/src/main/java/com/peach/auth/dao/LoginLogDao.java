package com.peach.auth.dao;

import com.peach.auth.entity.LoginLogDO;
import com.peach.auth.qo.LoginLogQO;
import com.peach.common.annoation.MybatisDao;
import com.peach.satoken.context.UserContext;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;

import java.util.List;

/**
 * 登录审计持久化；不提供单条更新和用户删除操作。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 20:00
 */
@Indexed
@MybatisDao
public interface LoginLogDao {

    /**
     * 插入一条白名单审计记录。
     *
     * @param row 已脱敏的登录审计
     */
    void insert(LoginLogDO row);

    /**
     * 按服务端已验证范围稳定分页查询。
     *
     * @param query 含租户或未归属范围的查询条件
     * @return 当前页审计记录
     */
    List<LoginLogDO> selectByQO(LoginLogQO query);

    /**
     * 按主键读取审计；调用方负责验证当前租户或未归属事件的平台审计权限。
     *
     * @param id 日志 ID
     * @return 审计记录，不存在时为空
     */
    LoginLogDO selectById(String id);

    /**
     * 校验当前身份的活动角色在当前租户和机构下的显式资源授权。
     *
     * @param actor 当前登录上下文
     * @param permission 资源权限编码
     * @return 有权限时大于 0
     */
    int hasPermission(@Param("actor") UserContext actor, @Param("permission") String permission);

    /**
     * 后台保留期清理，删除所有严格早于截止时间的日志。
     *
     * @param cutoff 由内部任务计算的固定截止时间
     * @return 删除数量
     */
    int deleteExpired(@Param("cutoff") String cutoff);
}
