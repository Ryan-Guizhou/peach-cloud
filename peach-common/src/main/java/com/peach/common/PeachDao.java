package com.peach.common;

import java.util.List;

/**
 * 通用数据访问接口，约定插入、更新、删除和查询方法。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 16:21
 */
public interface PeachDao<T,E> {

    /**
     * 按列表批量更新。
     *
     * @param list 待更新的数据
     */
    void batchUpdate(List<T> list);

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
     * 按实体中的条件删除。
     *
     * @param t 删除条件
     */
    void del(T t);

    /**
     * 按主键删除一条数据。
     *
     * @param id 主键
     */
    void delById(String id);

    /**
     * 根据ID批量删除
     *
     * @param ids
     */
    void delByIds(List<String> ids);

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
}
