package com.peach.auth.service.impl;

import com.peach.common.constant.ValidationMessageKey;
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
import com.peach.auth.service.support.AdminScope;
import com.peach.satoken.context.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.Objects;

/**
 * 登录日志只读查询；客户端不能指定其他机构或绕过平台权限，保留期与后台清理一致。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 20:00
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Validated
public class LoginLogService {
    private final LoginLogDao dao;

    /**
     * 当前机构查询，或经显式平台授权查询未归属记录；单次时间跨度不得超过90天。
     */
    public PageInfo<LoginLogDO> pageList(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid LoginLogQO query) {
        UserContext actor = AdminScope.actor();
        ThrowUtil.throwIf("UNASSIGNED".equals(query.getScope()) && dao.hasPermission(actor, "loginLog:platform") == 0,
                () -> new BusinessException("No platform audit permission for unassigned login events"));
        ThrowUtil.throwIf(!"ORG".equals(query.getScope()) && !"UNASSIGNED".equals(query.getScope()),
                () -> new BusinessException("Invalid log query scope"));

        query.setOrgId(actor.getOrgId());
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

    /**
     * 按主键查询后再次检查机构归属；平台未归属权限不能读取其他机构日志。
     */
    public LoginLogDO selectById(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
            @Size(max = 32, message = ValidationMessageKey.FIELD_LENGTH) String id) {
        UserContext actor = AdminScope.actor();
        LoginLogDO row = dao.selectById(id);
        ThrowUtil.throwIf(row == null
                        || row.getOccurredAt() == null
                        || row.getOccurredAt().compareTo(LogRetentionPolicy.cutoff(DateUtil.nowTime())) < 0,
                () -> new BusinessException("Log does not exist or is past retention"));
        boolean allowed = row.getOrgId() == null
                ? dao.hasPermission(actor, "loginLog:platform") > 0
                : Objects.equals(actor.getOrgId(), row.getOrgId());
        ThrowUtil.throwIf(!allowed,
                () -> new BusinessException("Log does not exist or is not accessible"));
        return row;
    }

    /**
     * 校验固定宽度及真实日期，防止非规范时间绕过字符串排序和查询跨度限制。
     */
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

}
