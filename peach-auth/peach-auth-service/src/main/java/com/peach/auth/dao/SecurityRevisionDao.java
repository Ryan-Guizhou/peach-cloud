package com.peach.auth.dao;

import com.peach.auth.vo.SecurityRevisionVO;
import com.peach.common.annoation.MybatisDao;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 安全版本的行锁、事务日志及恢复查询。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@MybatisDao
public interface SecurityRevisionDao {

    /**
     * 确保指定权限域存在持久修订记录，重复登记不覆盖当前世代。
     * @param key 全局或真实租户权限域键
     * @param id 目标记录主键或待写入记录主键
     * @param now 当前业务时间
     */
    void ensure(@Param("key") String key, @Param("id") String id, @Param("now") String now);

    /**
     * 在事务中锁定权限域修订记录，以便串行化授权变更。
     * @param key 全局或真实租户权限域键
     * @return 符合限定条件的记录投影，不存在时为空
     */
    SecurityRevisionVO lock(@Param("key") String key);

    /**
     * 推进持久授权版本并写入新世代，等待缓存恢复。
     * @param key 全局或真实租户权限域键
     * @param generation 授权修订的新世代标识
     * @param now 当前业务时间
     * @return 实际受影响的记录行数
     */
    int advance(@Param("key") String key, @Param("generation") String generation, @Param("now") String now);

    /**
     * 仅将匹配世代的修订标记为就绪，防止覆盖后续变更。
     * @param key 全局或真实租户权限域键
     * @param generation 授权修订的新世代标识
     */
    void ready(@Param("key") String key, @Param("generation") String generation);

    /**
     * 按权限域键游标查询待恢复的下一批范围。
     * @param after 上一批处理结束的权限域键游标
     * @return 下一批权限域键集合
     */
    List<String> scopes(@Param("after") String after);

    /**
     * 推进真实租户的持久授权版本。
     * @param tenantId 租户业务ID
     * @return 实际受影响的记录行数
     */
    int advanceTenant(@Param("tenantId") String tenantId);
}
