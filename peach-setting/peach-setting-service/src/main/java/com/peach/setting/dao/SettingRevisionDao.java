package com.peach.setting.dao;

import com.peach.common.annoation.MybatisDao;

/**
 * 平台配置版本的事务读写入口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:29
 */
@MybatisDao
public interface SettingRevisionDao {
    /**
     * 读取当前已提交版本，初始化记录必须由迁移创建。
     *
     * @return 当前配置版本
     */
    long selectVersion();

    /**
     * 发布前锁定版本行并读取最新版本，锁随发布事务结束释放。
     *
     * @return 已锁定的配置版本
     */
    long lockPublicationVersion();
    /**
     * 查询当前版本的持久发布状态。
     *
     * @return PENDING或PUBLISHED
     */
    String selectPublishStatus();
    /**
     * 在业务事务内推进版本并保留待发布标记。
     *
     * @return 更新的版本记录数
     */
    int increaseVersion();
    /**
     * 标记已成功发布的版本，不覆盖更新版本的状态。
     *
     * @param version 本次完成发布的版本
     */
    void markPublished(long version);
}
