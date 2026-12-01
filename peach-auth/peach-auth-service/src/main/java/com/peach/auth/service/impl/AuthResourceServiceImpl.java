package com.peach.auth.service.impl;

import com.github.pagehelper.page.PageMethod;

import lombok.RequiredArgsConstructor;
import com.peach.auth.dao.RoleWorkspaceDao;
import com.peach.auth.service.support.AdminScope;
import com.peach.common.exception.BusinessException;
import com.peach.common.util.ThrowUtil;

import com.github.pagehelper.PageInfo;
import com.peach.auth.dao.AuthResourceDao;
import com.peach.auth.dto.RoleResourceAuthDTO;
import com.peach.auth.entity.AuthResourceDO;
import com.peach.auth.qo.AuthResourceQO;
import com.peach.auth.service.IAuthResourceService;
import com.peach.auth.vo.AuthResourceVO;
import com.peach.common.constant.PubCommonConst;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 认证资源服务实现类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 18:27
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class AuthResourceServiceImpl implements IAuthResourceService {

    private final AuthResourceDao authResourceDao;

    private final RoleWorkspaceDao workspaceDao;

    @Override
    public PageInfo<AuthResourceVO> pageList(AuthResourceQO authResourceQO) {
        return PageMethod.startPage(authResourceQO.getPageNum(), authResourceQO.getPageSize())
                .doSelectPageInfo(() -> authResourceDao.select(buildQuery(authResourceQO)));
    }

    @Override
    public void saveRoleResources(RoleResourceAuthDTO roleResourceAuthDTO) {
        AdminScope.actor();
        throw new BusinessException("Use the atomic role workspace to maintain grants and members");
    }

    private AuthResourceDO buildQuery(AuthResourceQO authResourceQO) {
        var actor = AdminScope.actor();
        ThrowUtil.throwIf(workspaceDao.hasPermission(actor, "role:view") == 0
                        && workspaceDao.hasPermission(actor, "authorization:update") == 0,
                () -> new BusinessException("No permission to view role grants"));
        AuthResourceDO authResourceDO = new AuthResourceDO();
        authResourceDO.setTenantId(actor.getTenantId());
        authResourceDO.setOrgId(actor.getOrgId());
        authResourceDO.setIsDelete(PubCommonConst.LOGIC_FLASE);
        if (authResourceQO == null) {
            return authResourceDO;
        }
        authResourceDO.setPartyCode(authResourceQO.getPartyCode());
        authResourceDO.setFuncCode(authResourceQO.getFuncCode());
        authResourceDO.setOpType(authResourceQO.getOpType());
        authResourceDO.setResourceCode(authResourceQO.getResourceCode());
        authResourceDO.setIsDelete(PubCommonConst.LOGIC_FLASE);
        return authResourceDO;
    }

}
