package com.peach.auth.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.auth.dao.AuthLogDao;
import com.peach.auth.entity.AuthLogDO;
import com.peach.auth.qo.AuthLogQO;
import com.peach.auth.service.IAuthLogService;
import com.peach.auth.service.support.AdminScope;
import com.peach.auth.vo.AuthLogVO;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.common.util.StringUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

/**
 * 认证日志服务实现类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 18:27
 */
@Slf4j
@Service
@Validated
@RequiredArgsConstructor
public class AuthLogServiceImpl implements IAuthLogService {

    private final AuthLogDao authLogDao;

    @Override
    public PageInfo<AuthLogVO> pageList(AuthLogQO authLogQO) {
        return PageMethod.startPage(authLogQO.getPageNum(), authLogQO.getPageSize())
                .doSelectPageInfo(() -> authLogDao.select(buildQuery(authLogQO)));
    }

    @Override
    public void saveLog(AuthLogDO authLogDO) {
        if (ObjectUtil.isNull(authLogDO)) {
            log.error("authLogDO is null");
            return;
        }
        if (StringUtil.isBlank(authLogDO.getLogId())) {
            authLogDO.setLogId(UniqueIdFacade.nextId());
        }
        if (StringUtil.isBlank(authLogDO.getOperatTime())) {
            authLogDO.setOperatTime(DateUtil.nowTime());
        }
        authLogDao.insert(authLogDO);
    }

    /**
     * 构造授权审计的查询条件。
     *
     * @param authLogQO 授权日志条件
     * @return 审计查询对象
     */
    private AuthLogDO buildQuery(AuthLogQO authLogQO) {
        AuthLogDO authLogDO = new AuthLogDO();
        authLogDO.setOrgId(AdminScope.actor().getOrgId());
        if (ObjectUtil.isNull(authLogQO)) {
            return authLogDO;
        }
        authLogDO.setOrgId(AdminScope.actor().getOrgId());
        authLogDO.setOperatorUserId(authLogQO.getOperatorUserId());
        authLogDO.setUserId(authLogQO.getUserId());
        authLogDO.setOperatorCode(authLogQO.getOperatorCode());
        authLogDO.setUserCode(authLogQO.getUserCode());
        return authLogDO;
    }
}
