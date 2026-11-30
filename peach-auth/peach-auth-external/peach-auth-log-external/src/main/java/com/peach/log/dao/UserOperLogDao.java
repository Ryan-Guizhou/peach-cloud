package com.peach.log.dao;

import org.apache.ibatis.annotations.Param;

import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.log.entity.UserOperLogDO;
import com.peach.log.vo.UserOperLogVO;
import org.springframework.stereotype.Indexed;

/**
 * 用户操作日志数据访问。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/18 18:51
 */
@Indexed
@MybatisDao
public interface UserOperLogDao extends PeachDao<UserOperLogDO, UserOperLogVO> {

    /**
     * 后台保留期清理，删除所有严格早于截止时间的日志。
     * @param cutoff 由内部任务计算的固定截止时间
     * @return 删除数量
     */
    int deleteExpired(@Param("cutoff") String cutoff);
}
