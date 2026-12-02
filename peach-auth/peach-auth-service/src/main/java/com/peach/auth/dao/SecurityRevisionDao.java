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

    void ensure(@Param("key") String key, @Param("id") String id, @Param("now") String now);

    SecurityRevisionVO lock(@Param("key") String key);

    int advance(@Param("key") String key, @Param("generation") String generation, @Param("now") String now);

    void ready(@Param("key") String key, @Param("generation") String generation);

    List<String> scopes(@Param("after") String after);

    int advanceTenant(@Param("tenantId") String tenantId);
}
