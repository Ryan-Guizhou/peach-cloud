package com.peach.auth.dao;

import com.peach.auth.vo.DashboardDayVO;
import com.peach.auth.vo.DashboardVO;
import com.peach.common.annoation.MybatisDao;
import com.peach.satoken.context.UserContext;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 工作台汇总查询及当前用户浏览计数。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/25 21:10
 */
@MybatisDao
public interface DashboardDao {

    /**
     * 核对当前机构成员及其角色的有效接口授权。
     *
     * @param actor 当前操作身份
     * @param resource 目标资源
     * @return 当前身份是否有权访问
     */
    boolean authorized(@Param("actor") UserContext actor, @Param("resource") String resource);

    /**
     * 按登录机构和用户原子累加浏览次数。
     *
     * @param actor 当前操作身份
     * @param time 业务时间
     */
    void recordVisit(@Param("actor") UserContext actor, @Param("time") String time);

    /**
     * 计算两期人数和浏览量，跨日访客按用户去重。
     *
     * @param orgId 机构标识
     * @param previous 上期边界
     * @param start 起始位置
     * @param end 结束位置
     * @return 两期统计数据
     */
    DashboardVO totals(@Param("orgId") String orgId, @Param("previous") String previous,
                       @Param("start") String start, @Param("end") String end);

    /**
     * 返回有浏览或新增记录的自然日。
     *
     * @param orgId 机构标识
     * @param start 起始位置
     * @param end 结束位置
     * @return 每日统计列表
     */
    List<DashboardDayVO> trend(@Param("orgId") String orgId, @Param("start") String start,
                               @Param("end") String end);
}
