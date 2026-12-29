package com.peach.auth.service.impl;

import com.peach.auth.dao.DashboardDao;
import com.peach.auth.service.support.AdminScope;
import com.peach.auth.vo.DashboardDayVO;
import com.peach.auth.vo.DashboardVO;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.exception.BusinessException;
import com.peach.common.util.DateUtil;
import com.peach.satoken.context.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import java.util.HashMap;

/**
 * 工作台只按登录上下文和当前有效授权选择统计范围。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/25 21:10
 */
@Slf4j
@Service
@Validated
@RequiredArgsConstructor
public class DashboardService {

    private final DashboardDao dao;

    /**
     * 仅记录本人在当前机构的一次业务页面浏览。
     */
    public void visit() {
        UserContext actor = requireAccess("POST:/api/auth/dashboard/visit");
        dao.recordVisit(actor, DateUtil.nowTime());
    }

    /**
     * 查询当前机构成员和该机构内的浏览记录。
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public DashboardVO organization(
            @Min(value = 7, message = ValidationMessageKey.FIELD_RANGE)
            @Max(value = 30, message = ValidationMessageKey.FIELD_RANGE) int days) {
        return summarize(requireAccess("GET:/api/auth/dashboard/organization").getOrgId(), days);
    }

    /**
     * 只有独立授予全局接口资源的角色才能查询全系统。
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public DashboardVO global(
            @Min(value = 7, message = ValidationMessageKey.FIELD_RANGE)
            @Max(value = 30, message = ValidationMessageKey.FIELD_RANGE) int days) {
        requireAccess("GET:/api/auth/dashboard/global");
        return summarize(null, days);
    }

    /**
     * 校验当前操作者是否有权访问工作台。
     *
     * @param resource 目标资源
     * @return 通过资源授权校验的当前用户
     * @throws BusinessException 当前用户没有该资源的访问权限
     */
    private UserContext requireAccess(String resource) {
        UserContext actor = AdminScope.actor();
        if (!dao.authorized(actor, resource)) {
            throw new BusinessException("Dashboard access denied");
        }
        return actor;
    }

    /**
     * 补齐自然日，区分采集前的未知值和采集后无访问的日期。
     */
    private DashboardVO summarize(String orgId, int days) {
        if (days != 7 && days != 30) {
            throw new BusinessException("Dashboard period must be 7 or 30 days");
        }
        LocalDate end = LocalDate.now().plusDays(1);
        LocalDate start = end.minusDays(days);
        DashboardVO summary = dao.totals(orgId, start.minusDays(days).toString(), start.toString(), end.toString());
        var rows = new HashMap<String, DashboardDayVO>();
        for (DashboardDayVO row : dao.trend(orgId, start.toString(), end.toString())) {
            rows.put(row.getDay(), row);
        }
        summary.setDays(start.datesUntil(end).map(date -> {
            String day = date.toString();
            DashboardDayVO row = rows.getOrDefault(day, new DashboardDayVO());
            row.setDay(day);
            boolean tracked = summary.getFirstDay() != null && day.compareTo(summary.getFirstDay()) >= 0;
            if (!tracked) {
                row.setViews(null);
                row.setVisitors(null);
            } else if (row.getViews() == null) {
                row.setViews(0L);
                row.setVisitors(0L);
            }
            return row;
        }).toList());
        return summary;
    }
}
