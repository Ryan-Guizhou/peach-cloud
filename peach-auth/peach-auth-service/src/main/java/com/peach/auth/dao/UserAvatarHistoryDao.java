package com.peach.auth.dao;

import com.peach.auth.entity.UserAvatarHistoryDO;
import com.peach.auth.vo.AvatarHistoryVO;
import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户头像历史的数据读写，保留可回溯的头像更换记录。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
@MybatisDao
public interface UserAvatarHistoryDao extends PeachDao<UserAvatarHistoryDO, UserAvatarHistoryDO> {

    /**
     * 获取用户仍可选用的历史头像。
     *
     * @param userId 用户标识
     * @return 可用历史头像
     */
    List<AvatarHistoryVO> selectActiveByUserId(@Param("userId") String userId);

    /**
     * 调整头像排序和当前选中标记。
     *
     * @param avatarHistoryId 头像历史标识
     * @param userId 用户标识
     * @param sortNo 排序序号
     * @param isCurrent 当前选中标记
     * @param modifyTime 修改时间
     * @param modifierId 修改人标识
     * @return 受影响的记录数
     */
    int updateOrder(@Param("avatarHistoryId") String avatarHistoryId,

                    @Param("userId") String userId,
                    @Param("sortNo") Integer sortNo,
                    @Param("isCurrent") Integer isCurrent,
                    @Param("modifyTime") String modifyTime,
                    @Param("modifierId") String modifierId);

    /**
     * 将指定的历史头像标记为已删除。
     *
     * @param avatarHistoryIds 头像历史标识集合
     * @param userId 用户标识
     * @param modifyTime 修改时间
     * @param modifierId 修改人标识
     * @return 标为已删除的记录数
     */
    int markDeleted(@Param("avatarHistoryIds") List<String> avatarHistoryIds,

                    @Param("userId") String userId,
                    @Param("modifyTime") String modifyTime,
                    @Param("modifierId") String modifierId);
}
