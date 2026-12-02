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

    int insert(Map<String, Object> row);

    Map<String, Object> selectOwned(@Param("id") String id, @Param("userId") String userId);

    int deleteOwned(@Param("id") String id, @Param("userId") String userId, @Param("now") String now);
}
