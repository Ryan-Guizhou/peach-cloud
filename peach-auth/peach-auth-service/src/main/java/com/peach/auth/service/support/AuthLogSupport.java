package com.peach.auth.service.support;

import cn.dev33.satoken.stp.StpUtil;
import com.peach.auth.dao.RoleDao;
import com.peach.auth.dao.UserDao;
import com.peach.auth.entity.AuthLogDO;
import com.peach.auth.entity.RoleDO;
import com.peach.auth.entity.UserDO;
import com.peach.auth.service.IAuthLogService;
import com.peach.common.util.StringUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 授权日志写入辅助，补全操作人与被授权对象必填字段。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/30 18:00
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthLogSupport {

    /**
     * 审计日志里缺失操作者信息时的占位值。
     */
    private static final String UNKNOWN = "UNKNOWN";

    private final UserDao userDao;

    private final RoleDao roleDao;

    private final IAuthLogService authLogService;

    /**
     * 记录角色的授权变更。
     *
     * @param orgId 机构标识
     * @param roleCode 角色编码
     * @param authDescribe 授权变更说明
     */
    public void recordRoleGrant(String orgId, String roleCode, String authDescribe) {
        AuthLogDO authLogDO = baseLog(orgId);
        fillOperator(authLogDO);
        fillRoleTarget(authLogDO, orgId, roleCode);
        authLogDO.setAuthDescribe(authDescribe);
        authLogService.saveLog(authLogDO);
    }

    /**
     * 记录用户角色绑定变更。
     *
     * @param orgId 机构标识
     * @param userCode 用户编码
     * @param authDescribe 授权变更说明
     */
    public void recordUserRoleGrant(String orgId, String userCode, String authDescribe) {
        AuthLogDO authLogDO = baseLog(orgId);
        fillOperator(authLogDO);
        fillUserTarget(authLogDO, userCode);
        authLogDO.setAuthDescribe(authDescribe);
        authLogService.saveLog(authLogDO);
    }

    /**
     * 构造授权日志的公共字段。
     *
     * @param orgId 机构标识
     * @return 授权审计基础记录
     */
    private AuthLogDO baseLog(String orgId) {
        AuthLogDO authLogDO = new AuthLogDO();
        authLogDO.setOrgId(orgId);
        return authLogDO;
    }

    /**
     * 填充授权日志的操作者信息。
     *
     * @param authLogDO 授权日志记录
     */
    private void fillOperator(AuthLogDO authLogDO) {
        OperatorSnapshot operator = resolveOperator();
        authLogDO.setOperatorUserId(operator.userId());
        authLogDO.setOperatorCode(operator.userCode());
        authLogDO.setOperatorName(operator.userName());
    }

    /**
     * 将角色信息写入授权目标字段。
     *
     * @param authLogDO 授权日志记录
     * @param orgId 机构标识
     * @param roleCode 角色编码
     */
    private void fillRoleTarget(AuthLogDO authLogDO, String orgId, String roleCode) {
        String safeRoleCode = StringUtil.isBlank(roleCode) ? UNKNOWN : StringUtil.trim(roleCode);
        authLogDO.setUserId(safeRoleCode);
        authLogDO.setUserCode(safeRoleCode);
        RoleDO query = new RoleDO();
        query.setOrgId(orgId);
        query.setRoleCode(safeRoleCode);
        var roles = roleDao.select(query);
        if (roles != null && !roles.isEmpty() && StringUtil.isNotBlank(roles.get(0).getRoleName())) {
            authLogDO.setUserName(roles.get(0).getRoleName());
        } else {
            authLogDO.setUserName(safeRoleCode);
        }
    }

    /**
     * 将用户信息写入授权目标字段。
     *
     * @param authLogDO 授权日志记录
     * @param userCode 用户编码
     */
    private void fillUserTarget(AuthLogDO authLogDO, String userCode) {
        String safeUserCode = StringUtil.isBlank(userCode) ? UNKNOWN : StringUtil.trim(userCode);
        UserDO query = new UserDO();
        query.setUserCode(safeUserCode);
        var users = userDao.select(query);
        if (users != null && !users.isEmpty()) {
            UserDO user = users.get(0);
            authLogDO.setUserId(StringUtil.isBlank(user.getUserId()) ? safeUserCode : user.getUserId());
            authLogDO.setUserCode(StringUtil.isBlank(user.getUserCode()) ? safeUserCode : user.getUserCode());
            authLogDO.setUserName(StringUtil.isBlank(user.getUserName()) ? safeUserCode : user.getUserName());
            return;
        }
        authLogDO.setUserId(safeUserCode);
        authLogDO.setUserCode(safeUserCode);
        authLogDO.setUserName(safeUserCode);
    }

    /**
     * 获取授权发生时的操作者快照。
     *
     * @return 操作者快照
     */
    private OperatorSnapshot resolveOperator() {
        try {
            String userId = StpUtil.getLoginIdAsString();
            if (StringUtil.isBlank(userId)) {
                return OperatorSnapshot.unknown();
            }
            UserDO user = userDao.selectById(userId);
            if (user == null) {
                return new OperatorSnapshot(userId, userId, userId);
            }
            return new OperatorSnapshot(
                    user.getUserId(),
                    StringUtil.isBlank(user.getUserCode()) ? user.getUserId() : user.getUserCode(),
                    StringUtil.isBlank(user.getUserName()) ? user.getUserCode() : user.getUserName());
        } catch (RuntimeException exception) {
            return OperatorSnapshot.unknown();
        }
    }

    /**
     * 固化当前操作者信息，供后续审计记录使用。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/9/9 19:00
     */
    private record OperatorSnapshot(String userId, String userCode, String userName) {

        static OperatorSnapshot unknown() {
            return new OperatorSnapshot(UNKNOWN, UNKNOWN, UNKNOWN);
        }
    }
}
