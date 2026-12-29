package com.peach.fileservice.dao;

import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.fileservice.entity.FileUploadSessionDO;
import com.peach.fileservice.vo.FileUploadSessionVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 管理分片会话的行锁、过期候选查询和条件状态更新。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/19 00:00
 */
@MybatisDao
public interface FileUploadSessionDao extends PeachDao<FileUploadSessionDO, FileUploadSessionVO> {

    /**
     * 更新上传会话状态
     *
     * @param sessionId 会话ID
     * @param sessionStatus 会话状态（INITIATED/UPLOADING/COMPLETED/ABORTED/EXPIRED/FAILED）
     * @param modifyTime 修改时间
     * @param modifier 修改人
     * @return 实际更新行数，未命中时返回零
     */
    int updateSessionStatus(@Param("sessionId") String sessionId, @Param("sessionStatus") String sessionStatus,
                             @Param("modifyTime") String modifyTime, @Param("modifier") String modifier);

    /**
     * 查询过期的上传会话列表
     *
     * <p>用于定时任务清理超时未完成的上传会话，释放临时资源。</p>
     *
     * @param nowTime 当前时间，用于判断是否过期
     * @return 过期的上传会话列表
     */
    List<FileUploadSessionVO> selectExpiredSessions(@Param("nowTime") String nowTime);
    /**
     * 锁定机构内的上传会话，避免完成与取消并发覆盖。
     *
     * @param orgId 文件所属机构标识
     * @param sessionId 分片上传会话标识
     * @return 未删除的会话，不存在或不属于该机构时返回空值
     */
    FileUploadSessionVO lockSession(@Param("orgId") String orgId, @Param("sessionId") String sessionId);
}
