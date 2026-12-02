package com.peach.auth.service.impl;

import com.peach.satoken.support.ButtonPermissionService;

import com.peach.common.util.StringUtil;

import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.auth.dao.LoginLogDao;
import com.peach.auth.entity.LoginLogDO;
import com.peach.auth.qo.LoginLogQO;
import com.peach.auth.service.support.LoginAuditContext;
import com.peach.auth.service.support.LogRetentionPolicy;
import com.peach.common.exception.BusinessException;
import com.peach.common.util.DateUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.Objects;

/**
 * 登录日志只读查询；客户端不能指定其他租户或绕过平台权限，保留期与后台清理一致。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 20:00
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class LoginLogService {
    private final LoginLogDao dao;

    private final ButtonPermissionService permissions;

    /** 当前租户查询，或经显式平台授权查询未归属记录；单次时间跨度不得超过90天。 */
    public PageInfo<LoginLogDO> pageList(LoginLogQO query) {
        UserContext actor = authorized();
        ThrowUtil.throwIf("UNASSIGNED".equals(query.getScope()) && (!"PLATFORM".equals(actor.getAuthDomain()) || !permissions.has("loginLog:platform")),
                () -> new BusinessException("No platform audit permission for unassigned login events"));
        ThrowUtil.throwIf(!"TENANT".equals(query.getScope()) && !"UNASSIGNED".equals(query.getScope()),
                () -> new BusinessException("Invalid log query scope"));

        query.setTenantId(actor.getTenantId());
        query.setAccountHash(query.getAccount() == null || query.getAccount().isBlank()
                ? null
                : LoginAuditContext.hashAccount(query.getAccount()));
        LocalDateTime now = LocalDateTime.now();
        String startTime = query.getStartTime() == null || query.getStartTime().isBlank()
                ? StringUtil.dateToStrLong(now.minusDays(7))
                : validatedTime(query.getStartTime());
        String endTime = query.getEndTime() == null || query.getEndTime().isBlank()
                ? StringUtil.dateToStrLong(now.plusSeconds(1))
                : validatedTime(query.getEndTime());
        String earliest = LogRetentionPolicy.cutoff(StringUtil.dateToStrLong(now));
        if (startTime.compareTo(earliest) < 0) {
            startTime = earliest;
        }
        ThrowUtil.throwIf(startTime.compareTo(endTime) >= 0
                        || Duration.between(DateUtil.parseLocalDateTime(startTime),
                        DateUtil.parseLocalDateTime(endTime)).compareTo(Duration.ofDays(90)) > 0,
                () -> new BusinessException("Select a valid time range of at most 90 days"));

        query.setStartTime(startTime);
        query.setEndTime(endTime);
        return PageMethod.startPage(query.getPageNum(), query.getPageSize())
                .doSelectPageInfo(() -> dao.selectByQO(query));
    }

    /** 按主键查询后再次检查租户归属；平台未归属权限不能读取其他租户日志。 */
    public LoginLogDO selectById(String id) {
        UserContext actor = authorized();
        LoginLogDO row = dao.selectById(id);
        ThrowUtil.throwIf(row == null
                        || row.getOccurredAt() == null
                        || row.getOccurredAt().compareTo(LogRetentionPolicy.cutoff(DateUtil.nowTime())) < 0,
                () -> new BusinessException("Log does not exist or is past retention"));
        boolean allowed = row.getTenantId() == null
                ? "PLATFORM".equals(actor.getAuthDomain()) && permissions.has("loginLog:platform")
                : Objects.equals(actor.getTenantId(), row.getTenantId());
        ThrowUtil.throwIf(!allowed,
                () -> new BusinessException("Log does not exist or is not accessible"));
        return row;
    }

    /** 校验固定宽度及真实日期，防止非规范时间绕过字符串排序和查询跨度限制。 */
    private String validatedTime(String value) {
        try {
            if (value.length() == 19 && value.equals(DateUtil.formatTime(value))) {
                return value;
            }
        } catch (IllegalArgumentException exception) {
            throw new BusinessException("Time must use yyyy-MM-dd HH:mm:ss and be a valid date");
        }
        throw new BusinessException("Time must use yyyy-MM-dd HH:mm:ss and be a valid date");
    }

    private UserContext authorized() {
        UserContext actor = SecurityContextHolder.get();
        ThrowUtil.throwIf(actor == null
                        || actor.getUserId() == null
                        || !permissions.has("loginLog:view"),
                () -> new BusinessException("No permission to view login logs"));
        return actor;
    }
}
