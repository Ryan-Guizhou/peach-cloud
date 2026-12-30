package com.peach.auth.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.auth.dao.AuthResourceDao;
import com.peach.auth.dto.RoleResourceAuthDTO;
import com.peach.auth.entity.AuthResourceDO;
import com.peach.auth.qo.AuthResourceQO;
import com.peach.auth.vo.AuthResourceVO;
import com.peach.auth.service.IAuthResourceService;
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
@Validated
@RequiredArgsConstructor
public class AuthResourceServiceImpl implements IAuthResourceService {

    private final AuthResourceDao authResourceDao;
    private final RoleWorkspaceService workspace;

    @Override
    public PageInfo<AuthResourceVO> pageList(AuthResourceQO authResourceQO) {
        return PageMethod.startPage(authResourceQO.getPageNum(), authResourceQO.getPageSize())
                .doSelectPageInfo(() -> authResourceDao.select(buildQuery(authResourceQO)));
    }

    @Override
    public void saveRoleResources(RoleResourceAuthDTO input) {
        workspace.saveLegacyResources(input);
    }

    /**
     * 构造当前机构内未删除的授权查询，忽略请求机构覆盖。
     *
     * @param authResourceQO 可选筛选条件
     * @return 限定机构的查询条件
     */
    private AuthResourceDO buildQuery(AuthResourceQO authResourceQO) {
        AuthResourceDO authResourceDO = new AuthResourceDO();
        authResourceDO.setOrgId(AdminScope.actor().getOrgId());
        authResourceDO.setIsDelete(PubCommonConst.LOGIC_FLASE);
        if (ObjectUtil.isNull(authResourceQO)) {
            return authResourceDO;
        }
        authResourceDO.setPartyCode(authResourceQO.getPartyCode());
        authResourceDO.setFuncCode(authResourceQO.getFuncCode());
        authResourceDO.setOpType(authResourceQO.getOpType());
        authResourceDO.setResourceCode(authResourceQO.getResourceCode());
        return authResourceDO;
    }

}
