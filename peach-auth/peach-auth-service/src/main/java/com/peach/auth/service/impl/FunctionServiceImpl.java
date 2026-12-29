package com.peach.auth.service.impl;

import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.auth.dao.FunctionDao;
import com.peach.auth.dto.FunctionDTO;
import com.peach.auth.entity.FunctionDO;
import com.peach.auth.qo.FunctionQO;
import com.peach.auth.service.IFunctionService;
import com.peach.auth.service.support.AdminScope;
import com.peach.auth.service.support.AdministratorProvisioner;
import com.peach.auth.vo.FunctionVO;
import com.peach.code.CodeGenerator;
import com.peach.common.constant.PubCommonConst;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.StringUtil;
import com.peach.common.util.ThrowUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 功能服务实现类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 18:30
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Validated
public class FunctionServiceImpl implements IFunctionService {

    private final FunctionDao functionDao;

    private final CodeGenerator codeGenerator;

    private final AdministratorProvisioner administratorProvisioner;

    @Override
    public List<FunctionVO> definitionTree() {
        return functionDao.selectByQO(new FunctionQO());
    }

    @Override
    public PageInfo<FunctionVO> pageList(FunctionQO functionQO) {
        return PageMethod.startPage(functionQO.getPageNum(), functionQO.getPageSize())
                .doSelectPageInfo(() -> functionDao.selectByQO(functionQO));
    }

    @Override
    public FunctionVO selectById(String id) {
        FunctionVO row = functionDao.selectById(id);
        ThrowUtil.throwIf(row == null || Integer.valueOf(1).equals(row.getIsDelete()),
                () -> new BusinessException("Function does not exist"));
        return row;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void add(FunctionDTO functionDTO) {
        FunctionDO functionDO = new FunctionDO();
        BeanUtils.copyProperties(functionDTO, functionDO);
        functionDO.setFuncId(UniqueIdFacade.generateUuid());
        functionDO.setFuncCode(null);
        validateParent(functionDO);
        functionDO.setFuncCode(codeGenerator.next("FUNCTION"));
        functionDO.fillCreateTime(AdminScope.actor().getUserId());
        functionDO.setIsDelete(PubCommonConst.LOGIC_FLASE);

        if (functionDO.getIsMenu() == null) {
            functionDO.setIsMenu(0);
        }
        if (functionDO.getIsAuthorize() == null) {
            functionDO.setIsAuthorize(1);
        }
        if (functionDO.getIsDisable() == null) {
            functionDO.setIsDisable(0);
        }

        try {
            functionDao.insert(functionDO);
            administratorProvisioner.synchronizeDefinitions();
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("Function code or id already exists");
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void delById(String id) {
        FunctionVO row = selectById(id);
        ThrowUtil.throwIfNull(functionDao.lockByCode(row),
                () -> new BusinessException("Function has been deleted, refresh and retry"));
        ThrowUtil.throwIf(functionDao.countReferences(row) > 0,
                () -> new BusinessException("Function still has children, resources, menus, routes, or grants"));

        functionDao.delById(id);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(FunctionDTO functionDTO) {
        FunctionVO existing = selectById(functionDTO.getFuncId());
        ThrowUtil.throwIf(functionDTO.getFuncCode() != null
                        && !Objects.equals(existing.getFuncCode(), functionDTO.getFuncCode()),
                () -> new BusinessException("Function code cannot be changed after creation"));
        ThrowUtil.throwIfNull(functionDao.lockByCode(existing),
                () -> new BusinessException("Function has been deleted, refresh and retry"));
        FunctionDO change = new FunctionDO();
        BeanUtils.copyProperties(functionDTO, change);
        change.setIsDelete(existing.getIsDelete());
        change.setFuncCode(existing.getFuncCode());
        if (change.getParentFuncCode() == null) {
            change.setParentFuncCode(existing.getParentFuncCode());
        }
        validateParent(change);
        change.fillModifyTime(AdminScope.actor().getUserId());
        functionDao.updateById(change);
        administratorProvisioner.synchronizeDefinitions();
    }

    /**
     * 校验父功能存在且不会形成循环层级。
     *
     * @param row 业务记录
     */
    private void validateParent(FunctionDO row) {
        String parent = row.getParentFuncCode();
        Set<String> visited = new HashSet<>();
        visited.add(row.getFuncCode());
        while (StringUtil.isNotBlank(parent)) {
            ThrowUtil.throwIf(!visited.add(parent),
                    () -> new BusinessException("Parent function cannot point to itself or a descendant; fix existing cycles first"));
            FunctionDO query = new FunctionDO();
            query.setFuncCode(parent);
            FunctionVO ancestor = functionDao.lockByCode(query);
            ThrowUtil.throwIfNull(ancestor,
                    () -> new BusinessException("Parent function does not exist"));
            parent = ancestor.getParentFuncCode();
        }
    }
}
