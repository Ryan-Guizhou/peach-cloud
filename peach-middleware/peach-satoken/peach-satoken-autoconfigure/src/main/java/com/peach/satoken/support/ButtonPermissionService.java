package com.peach.satoken.support;

import cn.dev33.satoken.stp.StpUtil;
import com.peach.common.constant.SaTokenConstant;
import java.util.Collection;
import com.peach.satoken.context.SecurityContextHolder;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * 从当前已验证权限域读取按钮快照，缺失集合不构成授权。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
public class ButtonPermissionService {

    private final StringRedisTemplate redis;

    public ButtonPermissionService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /**
     * 根据当前可信身份及有效授权快照判断按钮权限。
     * @param permission 按钮权限编码
     * @return 是否具有指定权限
     */
    public boolean has(String permission) {
        var actor = SecurityContextHolder.get();
        if (actor == null) {
            return false;
        }
        var session = StpUtil.getTokenSession();
        String global = session.getString(SaTokenConstant.TOKEN_SESSION_GLOBAL_REVISION);
        if (global == null || !global.equals(redis.opsForValue().get(SaTokenConstant.AUTH_REVISION_PREFIX + "GLOBAL"))) {
            return false;
        }
        try {
            if (Long.parseLong(session.getString(SaTokenConstant.TOKEN_SESSION_AUTH_VALID_UNTIL)) <= System.currentTimeMillis()) {
                return false;
            }
        } catch (NumberFormatException exception) {
            return false;
        }
        Object snapshot = session.get(SaTokenConstant.TOKEN_SESSION_BUTTON_PERMISSIONS);
        return snapshot instanceof Collection<?> permissions && permissions.contains(permission);
    }
}
