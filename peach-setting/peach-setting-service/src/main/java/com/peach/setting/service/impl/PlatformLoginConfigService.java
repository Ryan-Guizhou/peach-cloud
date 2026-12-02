package com.peach.setting.service.impl;

import com.peach.common.exception.BusinessException;
import com.peach.common.util.ThrowUtil;
import com.peach.satoken.internal.TrustedServiceContext;
import com.peach.setting.dao.ValueSetItemDao;
import com.peach.setting.vo.ValueSetItemVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * 平台登录页的固定展示配置，服务身份不得变为任意值集读取权。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 21:30
 */
@Indexed
@Service
@RequiredArgsConstructor
public class PlatformLoginConfigService {
    private final ValueSetItemDao valueSetItemDao;

    /** 只有固定登录配置编码和白名单项可在认证前返回。 */
    public List<ValueSetItemVO> get(String code) {
        TrustedServiceContext.requireAction("platform.loginConfig", "PLATFORM");
        ThrowUtil.throwIf(!"AUTH_LOGIN_CONFIG".equals(code),
                () -> new BusinessException("Only registered public login configuration is available"));
        return valueSetItemDao.selectPlatformLoginConfig();
    }
}
