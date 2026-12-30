package com.peach.auth.service.impl;

import com.peach.auth.common.AuthPermissionConst;
import com.github.pagehelper.page.PageMethod;

import lombok.RequiredArgsConstructor;

import com.github.pagehelper.PageInfo;
import com.peach.auth.dao.OrganizationDao;
import com.peach.auth.dto.OrganizationDTO;
import com.peach.auth.entity.OrganizationDO;
import com.peach.auth.qo.OrganizationQO;
import com.peach.auth.service.IOrganizationService;
import com.peach.auth.vo.OrganizationVO;
import com.peach.common.constant.PubCommonConst;
import com.peach.common.util.StringUtil;
import com.peach.auth.service.support.AdminScope;
import com.peach.auth.service.support.AdministratorProvisioner;
import com.peach.auth.service.support.LoginPermissionCacheRefresher;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.ThrowUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

/**
 * 机构服务实现类。
 * 负责机构的分页、查询以及基础增删改，不承载跨机构权限逻辑。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/8 14:10
 */
@Slf4j
@Service
@Validated
@RequiredArgsConstructor
public class OrganizationServiceImpl implements IOrganizationService {

    private final OrganizationDao organizationDao;

    private final AdministratorProvisioner administratorProvisioner;

    private final LoginPermissionCacheRefresher permissionRefresher;

    @Override
    public PageInfo<OrganizationVO> pageList(OrganizationQO organizationQO) {
        return PageMethod.startPage(organizationQO.getPageNum(), organizationQO.getPageSize())
                .doSelectPageInfo(() -> organizationDao.selectByQO(organizationQO));
    }

    @Override
    public OrganizationVO selectById(String id) {
        OrganizationVO row = organizationDao.selectById(id);
        ThrowUtil.throwIfNull(row, () -> new BusinessException("Organization does not exist"));
        return row;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void add(OrganizationDTO organizationDTO) {
        OrganizationDO organizationDO = new OrganizationDO();
        BeanUtils.copyProperties(organizationDTO, organizationDO);
        organizationDO.setOrgId(UniqueIdFacade.generateUuid());
        organizationDO.fillCreateTime(AdminScope.actor().getUserId());
        organizationDO.setIsDelete(PubCommonConst.LOGIC_FLASE);
        if (StringUtil.isBlank(organizationDO.getStatus())) {
            organizationDO.setStatus(AuthPermissionConst.ENABLED);
        }
        if (organizationDO.getSortNum() == null) {
            organizationDO.setSortNum(0);
        }
        try {
            organizationDao.insert(organizationDO);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("Organization code already exists");
        }
        administratorProvisioner.provisionOrganization(organizationDO.getOrgId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void delById(String id) {
        OrganizationVO row = organizationDao.lockById(id);
        ThrowUtil.throwIfNull(row, () -> new BusinessException("Organization does not exist"));
        ThrowUtil.throwIf("DEFAULT".equals(row.getOrgCode()) || id.equals(AdminScope.actor().getOrgId()),
                () -> new BusinessException("Cannot delete the default or current organization"));
        permissionRefresher.refreshOrganizationAfterCommit(id);
        organizationDao.retireUserOrganizations(id);
        organizationDao.retireRoleMembers(id);
        organizationDao.retireFunctionGrants(id);
        organizationDao.retireResourceGrants(id);
        organizationDao.retireRoles(id);
        organizationDao.delById(id);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(OrganizationDTO organizationDTO) {
        OrganizationVO existing = organizationDao.lockById(organizationDTO.getOrgId());
        ThrowUtil.throwIfNull(existing, () -> new BusinessException("Organization does not exist"));
        ThrowUtil.throwIf(organizationDTO.getOrgCode() != null
                        && !organizationDTO.getOrgCode().equals(existing.getOrgCode()),
                () -> new BusinessException("Organization code cannot be changed after creation"));
        ThrowUtil.throwIf(("DEFAULT".equals(existing.getOrgCode())
                        || existing.getOrgId().equals(AdminScope.actor().getOrgId()))
                        && organizationDTO.getStatus() != null
                        && !AuthPermissionConst.isEnabled(organizationDTO.getStatus()),
                () -> new BusinessException("Cannot disable the default or current organization"));
        OrganizationDO organizationDO = new OrganizationDO();
        BeanUtils.copyProperties(organizationDTO, organizationDO);
        organizationDO.setOrgCode(existing.getOrgCode());
        organizationDO.setIsDelete(existing.getIsDelete());
        organizationDO.fillModifyTime(AdminScope.actor().getUserId());
        permissionRefresher.refreshOrganizationAfterCommit(existing.getOrgId());
        organizationDao.updateById(organizationDO);
    }
}
