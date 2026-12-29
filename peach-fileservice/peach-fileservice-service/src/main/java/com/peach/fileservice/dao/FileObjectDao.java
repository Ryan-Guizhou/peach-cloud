package com.peach.fileservice.dao;

import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.fileservice.entity.FileObjectDO;
import com.peach.fileservice.vo.FileObjectVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 按机构和内容定位可复用对象，维护多条文件记录共享的引用计数和存储状态。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/19 00:00
 */
@MybatisDao
public interface FileObjectDao extends PeachDao<FileObjectDO, FileObjectVO> {

    /**
     * 根据SHA256和文件大小查询活跃的文件对象
     *
     * <p>用于秒传检测，判断相同内容的文件是否已存在。</p>
     *
     * @param orgId 当前机构，仅在机构内复用文件
     * @param hashSha256 文件SHA256哈希值
     * @param fileSize 文件大小（字节）
     * @return 活跃的文件对象，不存在时返回null
     */
    FileObjectVO selectActiveBySha256AndSize(@Param("orgId") String orgId,
                                              @Param("hashSha256") String hashSha256, @Param("fileSize") Long fileSize);

    /**
     * 增加文件对象的引用计数
     *
     * 复用已有物理对象时与新增记录同事务执行。
     *
     * @param objectId 文件对象ID
     * @param count 增加的数量
     * @param modifyTime 修改时间
     * @param modifier 修改人
     * @return 实际更新行数，未命中时返回零
     */
    int increaseRefCount(@Param("objectId") String objectId, @Param("count") Integer count,
                          @Param("modifyTime") String modifyTime, @Param("modifier") String modifier);

    /**
     * 减少文件对象的引用计数
     *
     * 引用不足时拒绝扣减，计数归零后仍须检查恢复期。
     *
     * @param objectId 文件对象ID
     * @param count 减少的数量
     * @param modifyTime 修改时间
     * @param modifier 修改人
     * @return 实际更新行数，未命中时返回零
     */
    int decreaseRefCount(@Param("objectId") String objectId, @Param("count") Integer count,
                          @Param("modifyTime") String modifyTime, @Param("modifier") String modifier);

    /**
     * 更新文件对象的存储状态
     *
     * @param objectId 文件对象ID
     * @param storageStatus 存储状态（UPLOADING/ACTIVE/DELETE_PENDING/DELETED/UPLOAD_FAILED）
     * @param isDelete 删除标记
     * @param modifyTime 修改时间
     * @param modifier 修改人
     * @return 实际更新行数，未命中时返回零
     */
    int updateStorageStatus(@Param("objectId") String objectId, @Param("storageStatus") String storageStatus,
                             @Param("isDelete") Integer isDelete, @Param("modifyTime") String modifyTime,
                             @Param("modifier") String modifier);

    /**
     * 根据文件对象ID列表批量查询
     *
     * @param objectIds 文件对象ID列表
     * @return 文件对象视图对象列表
     */
    List<FileObjectVO> selectByObjectIds(@Param("objectIds") List<String> objectIds);
    /**
     * 锁定机构内的物理对象，串行处理引用变更和过期清理。
     *
     * @param orgId 文件所属机构标识
     * @param objectId 底层存储对象标识
     * @return 未删除的对象，不存在或不属于该机构时返回空值
     */
    FileObjectVO lockObject(@Param("orgId") String orgId, @Param("objectId") String objectId);
}
