
package com.peach.auth.service.impl;

import com.github.pagehelper.page.PageMethod;
import com.peach.code.CodeGenerator;
import com.peach.common.util.ThrowUtil;
import lombok.RequiredArgsConstructor;

import com.github.pagehelper.PageInfo;
import com.peach.auth.dao.RoleDao;
import com.peach.auth.dto.RoleDTO;
import com.peach.auth.entity.RoleDO;
import com.peach.auth.qo.RoleQO;
import com.peach.auth.service.IRoleService;
import com.peach.auth.vo.RoleVO;
import com.peach.common.constant.PubCommonConst;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.StringUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import com.peach.auth.dao.RoleWorkspaceDao;
import com.peach.auth.service.support.AdminScope;
import com.peach.auth.service.support.AuthorizationChangeService;
import com.peach.common.exception.BusinessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

/**
 * 角色服务实现类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 18:30
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements IRoleService {

    private final RoleDao roleDao;
    private final CodeGenerator codeGenerator;
    private final RoleWorkspaceDao workspaceDao;
    private final AuthorizationChangeService changes;

    @Override
    public PageInfo<RoleVO> pageList(RoleQO roleQO) {
        ThrowUtil.throwIf(workspaceDao.hasPermission(AdminScope.actor(), "role:view") == 0,
                () -> new BusinessException("Role viewing permission is missing"));
        roleQO.setTenantId(AdminScope.actor().getTenantId());
        roleQO.setOrgId(workspaceDao.hasTenantAdmin(AdminScope.actor()) > 0 ? null : AdminScope.actor().getOrgId());
        return PageMethod.startPage(roleQO.getPageNum(), roleQO.getPageSize())
                .doSelectPageInfo(() -> roleDao.selectByQO(roleQO));
    }

    @Override
    public RoleVO selectById(String id) {
        RoleVO role = roleDao.selectById(id);
        boolean inaccessible = role == null
                || PubCommonConst.LOGIC_TRUE.equals(role.getIsDelete())
                || !Objects.equals(role.getTenantId(), AdminScope.actor().getTenantId())
                || (workspaceDao.hasTenantAdmin(AdminScope.actor()) == 0
                && !Objects.equals(role.getOrgId(), AdminScope.actor().getOrgId()));
        ThrowUtil.throwIf(inaccessible,
                () -> new BusinessException("Role does not exist or is not accessible"));
        return role;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void add(RoleDTO roleDTO) {
        changes.beginTenantChange(AdminScope.actor().getTenantId());
        ThrowUtil.throwIf(workspaceDao.hasPermission(AdminScope.actor(), "role:add") == 0,
                () -> new BusinessException("Role creation permission is missing"));
        RoleDO roleDO = new RoleDO();
        BeanUtils.copyProperties(roleDTO, roleDO);
        roleDO.setRoleId(UniqueIdFacade.generateUuid());
        roleDO.setTenantId(AdminScope.actor().getTenantId());
        roleDO.setOrgId(AdminScope.actor().getOrgId());
        roleDO.setRoleCode(codeGenerator.next(roleDO.getTenantId(), "ROLE"));
        roleDO.setSkipUrl("");
        String scope = StringUtil.isBlank(roleDTO.getRoleScope()) ? "TENANT" : roleDTO.getRoleScope();
        ThrowUtil.throwIf(!List.of("TENANT", "ORG", "ORG_SUBTREE").contains(scope)
                        || (!"ORG".equals(scope) && workspaceDao.hasTenantAdmin(AdminScope.actor()) == 0),
                () -> new BusinessException("Role scope exceeds management authority"));
        ThrowUtil.throwIf(StringUtil.isNotBlank(roleDTO.getRoleType()) && !"CUSTOM".equals(roleDTO.getRoleType()),
                () -> new BusinessException("Built-in roles can only be created by system initialization"));
        roleDO.setRoleScope(scope);
        if ("TENANT".equals(scope)) {
            roleDO.setOrgId(workspaceDao.tenantRoot(roleDO.getTenantId()));
        }
        ThrowUtil.throwIf(StringUtil.isBlank(roleDO.getOrgId()),
                () -> new BusinessException("An explicit valid scope anchor is required"));
        roleDO.setRoleType("CUSTOM");
        roleDO.setIsDelete(roleDO.getIsDelete() == null ? PubCommonConst.LOGIC_FLASE : roleDO.getIsDelete());
        roleDO.fillCreateTime(AdminScope.actor().getUserId());

        try {
            roleDao.insert(roleDO);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("Role code already exists in the current organization");
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void delById(String id) {
        changes.beginTenantChange(AdminScope.actor().getTenantId());
        ThrowUtil.throwIf(workspaceDao.hasPermission(AdminScope.actor(), "role:delete") == 0,
                () -> new BusinessException("Role deletion permission is missing"));
        var role = workspaceDao.lockRole(id,AdminScope.actor());
        ThrowUtil.throwIf(role == null,
                () -> new BusinessException("Role does not exist or is not accessible"));
        ThrowUtil.throwIf(!"CUSTOM".equals(role.getRoleType()),
                () -> new BusinessException("Built-in and extended-scope roles cannot be deleted by ordinary maintenance"));
        ThrowUtil.throwIf(workspaceDao.countReferences(role) > 0,
                () -> new BusinessException("Role still has user, function, or resource grants"));

        roleDao.delById(id);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(RoleDTO input) {
        changes.beginTenantChange(AdminScope.actor().getTenantId());
        ThrowUtil.throwIf(workspaceDao.hasPermission(AdminScope.actor(), "role:update") == 0,
                () -> new BusinessException("Role modification permission is missing"));
        var current = workspaceDao.lockRole(input.getRoleId(),AdminScope.actor());
        ThrowUtil.throwIf(current == null,
                () -> new BusinessException("Role does not exist or is not accessible"));
        ThrowUtil.throwIf(input.getRoleCode() != null && !Objects.equals(input.getRoleCode(), current.getRoleCode()),
                () -> new BusinessException("Role code cannot be changed after creation"));
        ThrowUtil.throwIf(input.getSkipUrl() != null && !Objects.equals(input.getSkipUrl(), current.getSkipUrl()),
                () -> new BusinessException("Change the login menu through the default menu entry"));

        ThrowUtil.throwIf((input.getRoleScope() != null && !Objects.equals(input.getRoleScope(), current.getRoleScope()))
                        || (input.getRoleType() != null && !Objects.equals(input.getRoleType(), current.getRoleType())),
                () -> new BusinessException("Role type and assignment scope cannot be changed by basic role maintenance"));

        RoleDO change = new RoleDO();
        BeanUtils.copyProperties(input,change);
        change.setRoleScope(current.getRoleScope());
        change.setRoleType(current.getRoleType());
        change.setRoleCode(current.getRoleCode());
        change.setTenantId(current.getTenantId());
        change.setOrgId(current.getOrgId());
        change.setIsDelete(PubCommonConst.LOGIC_FLASE);
        change.setSkipUrl(current.getSkipUrl());
        change.fillModifyTime(AdminScope.actor().getUserId());
        roleDao.updateById(change);
    }

    @Override
    public List<RoleVO> selectByUserCode(RoleQO roleQO) {
        return roleDao.selectByUser(roleQO);
    }
}
