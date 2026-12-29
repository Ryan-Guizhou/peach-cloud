package com.peach.log.dao;

import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 认证与操作日志的数据访问契约，仅允许按保留期限清理日志。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/29 13:42
 */
public interface RetainedLogDao<T, E> {

    /**
     * 插入一条数据。
     *
     * @param t 待插入的实体
     */
    void insert(T t);

    /**
     * 按列表批量插入。
     *
     * @param list 待插入的数据
     */
    void batchInsert(List<T> list);

    /**
     * 按实体中的条件更新。
     *
     * @param t 更新内容
     */
    void update(T t);

    /**
     * 按主键更新一条数据。
     *
     * @param t 带主键的更新内容
     */
    void updateById(T t);

    /**
     * 按条件统计数量。
     *
     * @param t 统计条件
     * @return 匹配数量
     */
    int count(T t);

    /**
     * 按主键查询一条数据。
     *
     * @param id 主键
     * @return 查询结果，不存在时由实现决定
     */
    E selectById(String id);

    /**
     * 按主键集合查询。
     *
     * @param ids 主键集合
     * @return 查询结果
     */
    List<E> selectByIds(List<String> ids);

    /**
     * 按条件查询列表。
     *
     * @param t 查询条件
     * @return 查询结果
     */
    List<E> select(T t);

    /**
     * 后台保留期清理，删除所有严格早于截止时间的日志。
     *
     * @param cutoff 由内部任务计算的固定截止时间
     * @return 删除数量
     */
    int deleteExpired(@Param("cutoff") String cutoff);
}
