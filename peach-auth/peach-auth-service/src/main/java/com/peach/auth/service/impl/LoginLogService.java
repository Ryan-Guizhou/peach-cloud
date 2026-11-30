package com.peach.auth.service.impl;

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
@Service
@RequiredArgsConstructor
public class LoginLogService {
    private final LoginLogDao dao;

    /** 当前租户查询，或经显式平台授权查询未归属记录；单次时间跨度不得超过90天。 */
    public PageInfo<LoginLogDO> pageList(LoginLogQO query) {
        UserContext actor = authorized();
        if ("UNASSIGNED".equals(query.getScope()) && dao.hasPermission(actor, "loginLog:platform") == 0) {
            throw new BusinessException("无未归属登录事件的平台审计权限");
        }
        if (!"TENANT".equals(query.getScope()) && !"UNASSIGNED".equals(query.getScope())) throw new BusinessException("无效的日志查询范围");
        query.setTenantId(actor.getTenantId());
        query.setAccountHash(query.getAccount() == null || query.getAccount().isBlank() ? null : LoginAuditContext.hashAccount(query.getAccount()));
        LocalDateTime now = LocalDateTime.now();
        String startTime = query.getStartTime() == null || query.getStartTime().isBlank()
                ? StringUtil.dateToStrLong(now.minusDays(7)) : validatedTime(query.getStartTime());
        String endTime = query.getEndTime() == null || query.getEndTime().isBlank()
                ? StringUtil.dateToStrLong(now.plusSeconds(1)) : validatedTime(query.getEndTime());
        String earliest = LogRetentionPolicy.cutoff(StringUtil.dateToStrLong(now));
        if (startTime.compareTo(earliest) < 0) startTime = earliest;
        if (startTime.compareTo(endTime) >= 0 || Duration.between(DateUtil.parseLocalDateTime(startTime),
                DateUtil.parseLocalDateTime(endTime)).compareTo(Duration.ofDays(90)) > 0) {
            throw new BusinessException("请选择不超过90天的有效时间范围");
        }
        query.setStartTime(startTime);
        query.setEndTime(endTime);
        return PageMethod.startPage(query.getPageNum(), query.getPageSize()).doSelectPageInfo(() -> dao.selectByQO(query));
    }
    /** 按主键查询后再次检查租户归属；平台未归属权限不能读取其他租户日志。 */
    public LoginLogDO selectById(String id) {
        UserContext actor = authorized();
        LoginLogDO row = dao.selectById(id);
        if (row == null || row.getOccurredAt() == null
                || row.getOccurredAt().compareTo(LogRetentionPolicy.cutoff(DateUtil.nowTime())) < 0) {
            throw new BusinessException("日志不存在或已过保留期");
        }
        boolean allowed = row.getTenantId() == null ? dao.hasPermission(actor, "loginLog:platform") > 0 : Objects.equals(actor.getTenantId(), row.getTenantId());
        ThrowUtil.throwIf(!allowed,new BusinessException("日志不存在或不可访问"));
        return row;
    }

    /** 校验固定宽度及真实日期，防止非规范时间绕过字符串排序和查询跨度限制。 */
    private String validatedTime(String value) {
        try {
            if (value.length() == 19 && value.equals(DateUtil.formatTime(value))) {
                return value;
            }
        } catch (IllegalArgumentException exception) {
            throw new BusinessException("时间格式必须为 yyyy-MM-dd HH:mm:ss，且为有效日期");
        }
        throw new BusinessException("时间格式必须为 yyyy-MM-dd HH:mm:ss，且为有效日期");
    }
    private UserContext authorized() {
        UserContext actor = SecurityContextHolder.get();
        if (actor == null || actor.getUserId() == null || actor.getTenantId() == null || dao.hasPermission(actor, "loginLog:view") == 0) throw new BusinessException("无登录日志查看权限");
        return actor;
    }
}
