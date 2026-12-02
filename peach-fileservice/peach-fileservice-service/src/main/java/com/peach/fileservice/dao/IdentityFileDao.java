package com.peach.fileservice.dao;

import com.peach.common.annoation.MybatisDao;
import org.apache.ibatis.annotations.Param;
import java.util.Map;

/**
 * 本人全局头像归属及受控补偿查询。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@MybatisDao
public interface IdentityFileDao {

    /**
     * 新增由全局账号持有的头像文件记录。
     * @param row 已校验的全局头像文件持久化字段
     * @return 实际受影响的记录行数
     */
    int insert(Map<String, Object> row);

    /**
     * 按文件标识及账号所有权查询未删除的全局头像记录。
     * @param id 全局头像文件业务标识
     * @param userId 目标账号业务ID
     * @return 匹配账号所有权的文件记录，不存在时为空
     */
    Map<String, Object> selectOwned(@Param("id") String id, @Param("userId") String userId);

    /**
     * 按文件标识及账号所有权逻辑删除头像记录。
     * @param id 全局头像文件业务标识
     * @param userId 目标账号业务ID
     * @param now 当前业务时间
     * @return 实际受影响的记录行数
     */
    int deleteOwned(@Param("id") String id, @Param("userId") String userId, @Param("now") String now);
}
