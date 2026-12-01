package com.peach.auth.service.impl;

import com.peach.auth.dao.AuthPartyDao;
import com.peach.auth.dto.UserRoleAuthDTO;
import com.peach.auth.entity.AuthPartyDO;
import com.peach.auth.qo.AuthPartyQO;
import com.peach.auth.service.IAuthPartyService;
import com.peach.auth.vo.AuthPartyVO;
import com.peach.common.constant.PubCommonConst;
import lombok.RequiredArgsConstructor;
import com.peach.auth.dao.RoleWorkspaceDao;
import com.peach.auth.service.support.AdminScope;
import com.peach.common.exception.BusinessException;
import com.peach.common.util.ThrowUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 用户角色绑定服务实现。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/27 11:10
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class AuthPartyServiceImpl implements IAuthPartyService {

    private final AuthPartyDao authPartyDao;

    private final RoleWorkspaceDao workspaceDao;

    @Override
    public List<AuthPartyVO> listUserRoles(AuthPartyQO authPartyQO) {
        AuthPartyDO query = buildQuery(authPartyQO);
        query.setPartyType("USER");
        List<AuthPartyVO> records = authPartyDao.select(query);
        return records == null ? List.of() : records;
    }

    @Override
    public void saveUserRoles(UserRoleAuthDTO userRoleAuthDTO) {
        AdminScope.actor();
        throw new BusinessException("Use the atomic role workspace to maintain grants and members");
    }

    private AuthPartyDO buildQuery(AuthPartyQO authPartyQO) {
        var actor = AdminScope.actor();
        ThrowUtil.throwIf(workspaceDao.hasPermission(actor, "role:view") == 0
                        && workspaceDao.hasPermission(actor, "authorization:update") == 0,
                () -> new BusinessException("No permission to view role grants"));
        AuthPartyDO authPartyDO = new AuthPartyDO();
        authPartyDO.setTenantId(actor.getTenantId());
        authPartyDO.setOrgId(actor.getOrgId());
        authPartyDO.setIsDelete(PubCommonConst.LOGIC_FLASE);
        if (authPartyQO == null) {
            return authPartyDO;
        }
        authPartyDO.setPartyCode(authPartyQO.getPartyCode());
        authPartyDO.setPartyType(authPartyQO.getPartyType());
        authPartyDO.setRoleCode(authPartyQO.getRoleCode());
        authPartyDO.setIsDelete(PubCommonConst.LOGIC_FLASE);
        return authPartyDO;
    }

}
