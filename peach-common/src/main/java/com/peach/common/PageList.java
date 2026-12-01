package com.peach.common;

import java.io.Serial;

import java.io.Serializable;
import java.util.List;

/**
 * 带页码、页大小和总条数的列表结果。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/4/5 10:52
 */
public class PageList<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 7257416866491739172L;

    private Integer pageIndex = 1;

    private Integer pageSize = 20;

    private Integer total = 0;

    public PageList<T> setPageIndex(Integer pageIndex) {
        this.pageIndex = pageIndex;
        return this;
    }

    public PageList<T> setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
        return this;
    }

    public PageList<T> setTotal(Integer total) {
        this.total = total;
        return this;
    }

    /**
     * 按页码和页大小截取列表，并补上总条数。
     *
     * @param list 待分页的数据
     * @return 处理结果
     */
    public List<T> getPageList(List<T> list){
        if (list == null){
            return list;
        }
        List<T> newList= null;
        total = list.size();
        newList = list.subList(pageSize * (pageIndex-1), ((pageSize * pageIndex) > total ? total : (pageSize * pageIndex)));
        return newList;
    }
}
