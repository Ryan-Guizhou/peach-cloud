package com.peach.setting.service.impl;

import com.peach.setting.common.constant.SettingConst;
import com.alibaba.fastjson.JSON;
import com.peach.common.security.IpWhitelistPolicy;
import com.peach.common.util.language.PublishedJsonCache;
import com.peach.redis.tool.RedisDao;
import com.peach.setting.dao.QuickCodeDao;
import com.peach.setting.entity.QuickCodeDO;
import com.peach.setting.service.support.PlatformSettings;
import com.peach.setting.service.support.SettingCatalog;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 白名单管理权限下的专用启停入口，不开放其他业务参数。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:54
 */
@Service
@RequiredArgsConstructor
public class IpWhitelistPolicyService {

    private final QuickCodeDao dao;

    private final RedisDao redis;

    private final SettingCatalog cache;

    private final PublishedJsonCache<IpWhitelistPolicy> policies = new PublishedJsonCache<>();

    /**
     * 读取实际已发布开关，不把数据库待发布值显示为已生效。
     *
     * @return 当前网关使用的开关
     */
    public boolean enabled() {
        PlatformSettings.requireActor();
        String json = (String) redis.vGet(IpWhitelistPolicy.REDIS_KEY);
        if (json == null) {
            throw new IllegalStateException("IP policy has not been published");
        }
        var policy = policies.resolve(json, value -> JSON.parseObject(value, IpWhitelistPolicy.class));
        if (policy == null || policy.getEnabled() == null) {
            throw new IllegalStateException("Published IP policy is invalid");
        }
        return policy.getEnabled();
    }
    /**
     * 专用资源权限下只更新白名单开关，提交后发布当前策略，故障保留待发布状态。
     *
     * @param enabled 目标开关
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void configure(boolean enabled) {
        PlatformSettings.requireActor();
        var current = dao.selectByCode(SettingConst.IP_WHITELIST_ENABLED_CODE);
        if (current != null) {
            current = dao.lockById(current.getId());
        }
        if (current == null || !SettingConst.IP_WHITELIST_ENABLED_CODE.equals(current.getCode())
                || !"BOOLEAN".equals(current.getValueType()) || !Integer.valueOf(1).equals(current.getStatus())) {
            throw new IllegalStateException("IP policy parameter has not been initialized");
        }
        QuickCodeDO change = new QuickCodeDO();
        change.setId(current.getId());
        change.setValue(Boolean.toString(enabled));
        change.setPublicFlag(0);
        change.fillModifyTime();
        dao.updateById(change);
        cache.policyChanged();
    }
}
