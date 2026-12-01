package com.peach.auth.service.impl;

import com.github.pagehelper.page.PageMethod;

import lombok.RequiredArgsConstructor;
import com.peach.auth.dao.RoleWorkspaceDao;
import com.peach.auth.service.support.AdminScope;
import com.peach.common.exception.BusinessException;
import com.peach.common.util.ThrowUtil;

import com.github.pagehelper.PageInfo;
import com.peach.auth.dao.AuthFunctionDao;
import com.peach.auth.dto.RoleFunctionAuthDTO;
import com.peach.auth.entity.AuthFunctionDO;
import com.peach.auth.qo.AuthFunctionQO;
import com.peach.auth.service.IAuthFunctionService;
import com.peach.auth.vo.AuthFunctionVO;
import com.peach.common.constant.PubCommonConst;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;


import java.util.List;

/**
 * 认证功能服务实现类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 18:27
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class AuthFunctionServiceImpl implements IAuthFunctionService {

    private final AuthFunctionDao authFunctionDao;

    private final RoleWorkspaceDao workspaceDao;

    @Override
    public PageInfo<AuthFunctionVO> pageList(AuthFunctionQO authFunctionQO) {
        return PageMethod.startPage(authFunctionQO.getPageNum(), authFunctionQO.getPageSize())
                .doSelectPageInfo(() -> authFunctionDao.select(buildQuery(authFunctionQO)));
    }

    @Override
    public void saveRoleFunctions(RoleFunctionAuthDTO roleFunctionAuthDTO) {
        AdminScope.actor();
        throw new BusinessException("Use the atomic role workspace to maintain grants and members");
    }

    private AuthFunctionDO buildQuery(AuthFunctionQO authFunctionQO) {
        var actor = AdminScope.actor();
        ThrowUtil.throwIf(workspaceDao.hasPermission(actor, "role:view") == 0
                        && workspaceDao.hasPermission(actor, "authorization:update") == 0,
                () -> new BusinessException("No permission to view role grants"));
        AuthFunctionDO authFunctionDO = new AuthFunctionDO();
        authFunctionDO.setTenantId(actor.getTenantId());
        authFunctionDO.setOrgId(actor.getOrgId());
        authFunctionDO.setIsDelete(PubCommonConst.LOGIC_FLASE);
        if (authFunctionQO == null) {
            return authFunctionDO;
        }
        authFunctionDO.setPartyCode(authFunctionQO.getPartyCode());
        authFunctionDO.setPartyType(authFunctionQO.getPartyType());
        authFunctionDO.setFuncCode(authFunctionQO.getFuncCode());
        authFunctionDO.setState(authFunctionQO.getState());
        authFunctionDO.setIsDelete(PubCommonConst.LOGIC_FLASE);
        return authFunctionDO;
    }

}
