package com.peach.auth.dao;

import com.peach.auth.vo.AvatarCleanupTaskVO;
import com.peach.common.annoation.MybatisDao;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;

import java.util.List;

/**
 * 全局头像持久补偿专用访问，文件清理前必须复核活跃引用。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 21:00
 */
@Indexed
@MybatisDao
public interface AvatarCleanupTaskDao {
    /**
     * 持久登记可回收候选，重复登记不会提前已有任务的执行时间。
     * @param id 目标记录主键或待写入记录主键
     * @param userId 账号业务ID
     * @param fileId 目标文件业务ID
     * @param now 当前业务时间
     * @param next 下次允许执行的时间
     * @return 实际受影响的记录行数
     */
    int register(@Param("id") String id, @Param("userId") String userId, @Param("fileId") String fileId,
                  @Param("now") String now, @Param("next") String next);

    /**
     * 有界扫描到期任务并支持进程中断后租约回收。
     * @param now 当前业务时间
     * @return 到期或租约已失效的头像清理候选
     */
    List<AvatarCleanupTaskVO> candidates(@Param("now") String now);

    /**
     * 查找上传响应丢失或登记前崩溃的24小时孤儿，只登记候选，不直接删除。
     * @param cutoff 候选记录的截止时间
     * @return 满足截止条件的孤儿文件候选
     */
    List<AvatarCleanupTaskVO> orphanFiles(@Param("cutoff") String cutoff);

    /**
     * 任务版本CAS认领，防止并发重复清理。
     * @param task 待认领或已认领的任务及其版本
     * @param now 当前业务时间
     * @param lease 任务认领租约截止时间
     * @return 实际受影响的记录行数
     */
    int claim(@Param("task") AvatarCleanupTaskVO task, @Param("now") String now, @Param("lease") String lease);

    /**
     * 清理、取消或重试必须匹配已认领任务版本。
     * @param task 待认领或已认领的任务及其版本
     * @param state 目标状态
     * @param now 当前业务时间
     * @param next 下次允许执行的时间
     * @return 实际受影响的记录行数
     */
    int finish(@Param("task") AvatarCleanupTaskVO task, @Param("state") String state,
                 @Param("now") String now, @Param("next") String next);
}
