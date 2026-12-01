package com.peach.auth.service.impl;

import com.github.pagehelper.page.PageMethod;

import lombok.RequiredArgsConstructor;

import com.github.pagehelper.PageInfo;
import com.peach.auth.dto.ResourceDTO;
import com.peach.auth.dao.ResourceDao;
import com.peach.auth.entity.ResourceDO;
import com.peach.auth.qo.ResourceQO;
import com.peach.auth.service.IResouceService;
import com.peach.auth.vo.ResourceVO;
import com.peach.common.constant.PubCommonConst;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.StringUtil;
import com.peach.common.util.ThrowUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;

import java.util.Objects;
import com.peach.auth.dao.FunctionDao;
import com.peach.auth.entity.FunctionDO;
import com.peach.auth.service.support.DefinitionScope;
import com.peach.common.exception.BusinessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * ResouceServce实现类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 18:35
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class ResouceServceImpl implements IResouceService {

    private final ResourceDao resourceDao;
    private final FunctionDao functionDao;

    @Override
    public PageInfo<ResourceVO> pageList(ResourceQO resourceQO) {
        resourceQO.setTenantId(DefinitionScope.tenantId());
        return PageMethod.startPage(resourceQO.getPageNum(), resourceQO.getPageSize())
                .doSelectPageInfo(() -> resourceDao.selectByQO(resourceQO));
    }

    @Override
    public ResourceVO selectById(String id) {
        ResourceVO row = resourceDao.selectById(id);
        ThrowUtil.throwIf(row == null || Integer.valueOf(1).equals(row.getIsDelete()),
                () -> new BusinessException("Resource does not exist"));
        DefinitionScope.requireTenant(row.getTenantId());
        return row;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void add(ResourceDTO resourceDTO) {
        ResourceDO resourceDO = new ResourceDO();
        BeanUtils.copyProperties(resourceDTO, resourceDO);
        if (StringUtil.isBlank(resourceDO.getResourceId())) {
            resourceDO.setResourceId(UniqueIdFacade.generateUuid());
        }
        resourceDO.setTenantId(DefinitionScope.tenantId());
        resourceDO.fillCreateTime(null);
        resourceDO.setIsDelete(PubCommonConst.LOGIC_FLASE);
        lockFunction(resourceDO);

        try {
            resourceDao.insert(resourceDO);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("Resource code or id already exists under the current function");
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void delById(String id) {
        ResourceVO row = selectById(id);
        lockFunction(row);
        ThrowUtil.throwIf(resourceDao.countReferences(row) > 0,
                () -> new BusinessException("Resource still has grants, remove them first"));

        resourceDao.delById(id);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(ResourceDTO resourceDTO) {
        ResourceVO existing = selectById(resourceDTO.getResourceId());
        lockFunction(existing);
        ResourceDO change = new ResourceDO();
        BeanUtils.copyProperties(resourceDTO, change);
        ThrowUtil.throwIf(change.getFuncCode() != null && !Objects.equals(change.getFuncCode(), existing.getFuncCode()),
                () -> new BusinessException("Resource function cannot be changed"));
        ThrowUtil.throwIf(resourceDao.countReferences(existing) > 0
                        && ((change.getResourceCode() != null && !Objects.equals(change.getResourceCode(), existing.getResourceCode()))
                        || (change.getResourceType() != null && !Objects.equals(change.getResourceType(), existing.getResourceType()))),
                () -> new BusinessException("Code and type of a granted resource cannot be changed until grants are removed"));

        change.setIsDelete(existing.getIsDelete());
        change.setTenantId(existing.getTenantId());
        change.fillModifyTime(null);

        try {
            resourceDao.updateById(change);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("Resource code already exists under the current function");
        }
    }

    private void lockFunction(ResourceDO row) {
        ThrowUtil.throwIf(StringUtil.isBlank(row.getFuncCode()),
                () -> new BusinessException("Function code must not be blank"));
        FunctionDO query = new FunctionDO();
        query.setTenantId(row.getTenantId());
        query.setFuncCode(row.getFuncCode());
        ThrowUtil.throwIfNull(functionDao.lockByCode(query),
                () -> new BusinessException("Owning function does not exist or is not accessible"));
    }
}
