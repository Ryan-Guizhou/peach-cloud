package com.peach.auth.dao;

import org.apache.ibatis.annotations.Param;

import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.auth.entity.AuthLogDO;
import com.peach.auth.vo.AuthLogVO;
import org.springframework.stereotype.Indexed;

/**
 * 认证日志数据访问。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 17:47
 */
@Indexed
@MybatisDao
public interface AuthLogDao extends PeachDao<AuthLogDO, AuthLogVO> {
    /**
     * 后台保留期清理，删除所有严格早于截止时间的日志。
     * @param cutoff 由内部任务计算的固定截止时间
     * @return 删除数量
     */
    int deleteExpired(@Param("cutoff") String cutoff);
}
