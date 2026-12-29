package com.peach.auth.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.auth.dao.AuthFunctionDao;
import com.peach.auth.dto.RoleFunctionAuthDTO;
import com.peach.auth.entity.AuthFunctionDO;
import com.peach.auth.qo.AuthFunctionQO;
import com.peach.auth.vo.AuthFunctionVO;
import com.peach.auth.service.IAuthFunctionService;
import com.peach.auth.service.support.AdminScope;
import com.peach.common.constant.PubCommonConst;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

/**
 * 兼容旧授权入口，写入统一复用角色工作区。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 18:27
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Validated
public class AuthFunctionServiceImpl implements IAuthFunctionService {

    private final AuthFunctionDao authFunctionDao;
    private final RoleWorkspaceService workspace;

    @Override
    public PageInfo<AuthFunctionVO> pageList(AuthFunctionQO authFunctionQO) {
        return PageMethod.startPage(authFunctionQO.getPageNum(), authFunctionQO.getPageSize())
                .doSelectPageInfo(() -> authFunctionDao.select(buildQuery(authFunctionQO)));
    }

    @Override
    public void saveRoleFunctions(RoleFunctionAuthDTO input) {
        workspace.saveLegacyFunctions(input);
    }

    /**
     * 构造当前机构内未删除的授权查询，忽略请求机构覆盖。
     *
     * @param authFunctionQO 可选筛选条件
     * @return 限定机构的查询条件
     */
    private AuthFunctionDO buildQuery(AuthFunctionQO authFunctionQO) {
        AuthFunctionDO authFunctionDO = new AuthFunctionDO();
        authFunctionDO.setOrgId(AdminScope.actor().getOrgId());
        authFunctionDO.setIsDelete(PubCommonConst.LOGIC_FLASE);
        if (ObjectUtil.isNull(authFunctionQO)) {
            return authFunctionDO;
        }
        authFunctionDO.setPartyCode(authFunctionQO.getPartyCode());
        authFunctionDO.setPartyType(authFunctionQO.getPartyType());
        authFunctionDO.setFuncCode(authFunctionQO.getFuncCode());
        authFunctionDO.setState(authFunctionQO.getState());
        return authFunctionDO;
    }

}
