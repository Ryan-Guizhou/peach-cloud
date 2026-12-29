package com.peach.auth.service.impl;

import com.peach.auth.service.support.AdminScope;
import cn.hutool.core.util.ObjectUtil;
import com.peach.auth.dao.AuthPartyDao;
import com.peach.auth.dto.UserRoleAuthDTO;
import com.peach.auth.entity.AuthPartyDO;
import com.peach.auth.qo.AuthPartyQO;
import com.peach.auth.service.IAuthPartyService;
import com.peach.auth.vo.AuthPartyVO;
import com.peach.common.constant.PubCommonConst;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;

/**
 * 用户角色绑定服务实现。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/27 11:10
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Validated
public class AuthPartyServiceImpl implements IAuthPartyService {

    private final AuthPartyDao authPartyDao;

    private final RoleWorkspaceService workspace;

    @Override
    public List<AuthPartyVO> listUserRoles(AuthPartyQO authPartyQO) {
        AuthPartyDO query = buildQuery(authPartyQO);
        query.setPartyType("USER");
        List<AuthPartyVO> records = authPartyDao.select(query);
        return records == null ? List.of() : records;
    }

    @Override
    public void saveUserRoles(UserRoleAuthDTO input) {
        workspace.saveUserRoles(input);
    }

    /**
     * 构造当前机构内未删除的授权查询，忽略请求机构覆盖。
     *
     * @param authPartyQO 可选筛选条件
     * @return 限定机构的查询条件
     */
    private AuthPartyDO buildQuery(AuthPartyQO authPartyQO) {
        AuthPartyDO authPartyDO = new AuthPartyDO();
        authPartyDO.setOrgId(AdminScope.actor().getOrgId());
        authPartyDO.setIsDelete(PubCommonConst.LOGIC_FLASE);
        if (ObjectUtil.isNull(authPartyQO)) {
            return authPartyDO;
        }
        authPartyDO.setPartyCode(authPartyQO.getPartyCode());
        authPartyDO.setPartyType(authPartyQO.getPartyType());
        authPartyDO.setRoleCode(authPartyQO.getRoleCode());
        return authPartyDO;
    }

}
