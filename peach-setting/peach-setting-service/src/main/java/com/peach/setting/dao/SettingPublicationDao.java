package com.peach.setting.dao;

import com.peach.common.annoation.MybatisDao;

/**
 * 在业务事务内登记发布意图，发布者串行构建当前配置。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 12:00
 */
@MybatisDao
public interface SettingPublicationDao {
    String lockStatus();

    void pending(String target);

    void published();
}
