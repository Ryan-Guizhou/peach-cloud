package com.peach.auth.dao;

import com.peach.auth.vo.DashboardDayVO;
import com.peach.auth.vo.DashboardVO;
import com.peach.common.annoation.MybatisDao;
import com.peach.satoken.context.UserContext;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 工作台汇总查询及当前用户浏览计数。
 * @Author Peach
 * @Version 1.0.0
 * @CreateTime 2026/12/25 21:10
 */
@MybatisDao
public interface DashboardDao {

    /** 核对当前机构成员及其角色的有效接口授权。 */
    boolean authorized(@Param("actor") UserContext actor, @Param("resource") String resource);

    /** 按登录机构和用户原子累加浏览次数。 */
    void recordVisit(@Param("actor") UserContext actor, @Param("time") String time);

    /** 计算两期人数和浏览量，跨日访客按用户去重。 */
    DashboardVO totals(@Param("orgId") String orgId, @Param("previous") String previous,
                       @Param("start") String start, @Param("end") String end);

    /** 返回有浏览或新增记录的自然日。 */
    List<DashboardDayVO> trend(@Param("orgId") String orgId, @Param("start") String start,
                               @Param("end") String end);
}
