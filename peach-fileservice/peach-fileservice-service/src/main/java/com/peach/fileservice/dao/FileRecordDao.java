package com.peach.fileservice.dao;

import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.fileservice.entity.FileRecordDO;
import com.peach.fileservice.qo.FileQueryQO;
import com.peach.fileservice.vo.FileRecordVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 查询文件记录并处理逻辑删除和恢复，物理清理前统计仍受保护的引用。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/19 00:00
 */
@MybatisDao
public interface FileRecordDao extends PeachDao<FileRecordDO, FileRecordVO> {

    /**
     * 根据查询条件分页查询文件记录列表
     *
     * @param qo 文件查询参数对象，支持按文件名、类型、状态、时间范围等条件查询
     * @return 文件记录视图对象列表
     */
    List<FileRecordVO> selectByQO(FileQueryQO qo);

    /**
     * 根据文件ID查询文件详情
     *
     * @param fileId 文件ID
     * @return 文件记录视图对象（包含关联的文件对象信息），不存在时返回null
     */
    FileRecordVO selectDetailByFileId(@Param("fileId") String fileId);

    /**
     * 统计指定文件对象的活跃引用数量
     *
     * 用于判断文件对象是否仍被使用，决定是否物理删除存储对象。
     *
     * @param orgId 机构ID
     * @param objectId 文件对象ID
     * @return 活跃引用数量
     */
    int countActiveByObjectId(@Param("orgId") String orgId, @Param("objectId") String objectId);

    /**
     * 逻辑删除文件记录
     *
     * 将文件标记为已删除状态，设置过期删除时间，
     * 在保留期内可通过恢复操作还原。
     *
     * @param fileId 文件ID
     * @param fileStatus 文件状态（设置为 DELETED）
     * @param deleteTime 删除时间
     * @param expireDeleteTime 过期删除时间（超过此时间后物理删除）
     * @param isDelete 删除标记（1-已删除）
     * @param modifyTime 修改时间
     * @param modifier 修改人
     * @return 状态变更的记录数，零表示没有匹配原状态的记录
     */
    int logicalDelete(@Param("fileId") String fileId, @Param("fileStatus") String fileStatus,
                       @Param("deleteTime") String deleteTime, @Param("expireDeleteTime") String expireDeleteTime,
                       @Param("isDelete") Integer isDelete, @Param("modifyTime") String modifyTime,
                       @Param("modifier") String modifier);

    /**
     * 根据文件ID恢复已删除的文件
     *
     * 将逻辑删除的文件恢复为正常状态，仅在保留期内有效。
     *
     * @param fileId 文件ID
     * @param fileStatus 文件状态（恢复为 ACTIVE）
     * @param isDelete 删除标记（0-未删除）
     * @param modifyTime 修改时间
     * @param modifier 修改人
     * @return 状态变更的记录数，零表示没有匹配原状态的记录
     */
    int restoreByFileId(@Param("fileId") String fileId, @Param("fileStatus") String fileStatus,
                         @Param("isDelete") Integer isDelete, @Param("modifyTime") String modifyTime,
                         @Param("modifier") String modifier);

    /**
     * 查询过期的已删除文件记录
     *
     * 用于定时任务物理删除超过保留期的文件记录，释放存储空间。
     *
     * @param nowTime 当前时间，用于判断是否超过过期删除时间
     * @return 过期的已删除文件记录列表
     */
    List<FileRecordVO> selectExpiredDeletedRecords(@Param("nowTime") String nowTime);
    /**
     * 统计仍有效、处于恢复期或机构归属不明的引用。
     *
     * @param orgId 文件所属机构标识
     * @param objectId 底层存储对象标识
     * @param nowTime 判断恢复期限的当前时间
     * @return 阻止物理删除的引用数
     */
    int countProtectedRecords(@Param("orgId") String orgId, @Param("objectId") String objectId,
                              @Param("nowTime") String nowTime);
}
