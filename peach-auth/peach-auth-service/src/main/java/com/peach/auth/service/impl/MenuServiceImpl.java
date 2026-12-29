package com.peach.auth.service.impl;

import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.auth.service.support.NavigationVersion;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import com.peach.auth.dao.FunctionDao;
import com.peach.auth.dao.MenuDao;
import com.peach.auth.dto.MenuDTO;
import com.peach.auth.entity.FunctionDO;
import com.peach.auth.entity.MenuDO;
import com.peach.auth.qo.MenuQO;
import com.peach.auth.service.IMenuService;
import com.peach.auth.service.support.AdminScope;
import com.peach.auth.vo.MenuVO;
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
import org.springframework.validation.annotation.Validated;

import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;

/**
 * 菜单服务实现类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 18:30
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Validated
public class MenuServiceImpl implements IMenuService {

    private final MenuDao menuDao;
    private final FunctionDao functionDao;
    private final CodeGenerator codeGenerator;
    private final NavigationVersion navigationVersion;

    @Override
    public PageInfo<MenuVO> pageList(MenuQO menuQO) {
        menuQO.setIsDelete(0);
        return PageMethod.startPage(menuQO.getPageNum(), menuQO.getPageSize())
                .doSelectPageInfo(() -> menuDao.selectByQO(menuQO));
    }

    @Override
    public MenuVO selectById(String id) {
        MenuVO row = menuDao.selectById(id);
        ThrowUtil.throwIf(row == null || Integer.valueOf(1).equals(row.getIsDelete()),
                () -> new BusinessException("Menu does not exist or is not accessible"));
        return row;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void add(MenuDTO menuDTO) {
        MenuDO menuDO = new MenuDO();
        BeanUtils.copyProperties(menuDTO, menuDO);
        menuDO.setMenuId(UniqueIdFacade.generateUuid());
        menuDO.setIsDelete(PubCommonConst.LOGIC_FLASE);
        menuDO.setIsLeaf(Optional.ofNullable(menuDO.getIsLeaf()).orElse(PubCommonConst.LOGIC_TRUE));
        menuDO.setIsDisable(Optional.ofNullable(menuDO.getIsDisable()).orElse(PubCommonConst.LOGIC_FLASE));
        menuDO.setIsShow(Optional.ofNullable(menuDO.getIsShow()).orElse(PubCommonConst.LOGIC_TRUE));
        menuDO.setMenuCode(codeGenerator.next("MENU"));
        menuDO.fillCreateTime(AdminScope.actor().getUserId());
        validateRelations(menuDO);

        try {
            menuDao.insert(menuDO);
            navigationVersion.changed();
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("Menu code or id already exists");
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void delById(String id) {
        selectById(id);
        menuDao.delById(id);
        navigationVersion.changed();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(MenuDTO menuDTO) {
        MenuVO existing = selectById(menuDTO.getMenuId());
        ThrowUtil.throwIf(menuDTO.getMenuCode() != null && !Objects.equals(menuDTO.getMenuCode(), existing.getMenuCode()),
                () -> new BusinessException("Menu code cannot be changed after creation"));

        MenuDO row = new MenuDO();
        BeanUtils.copyProperties(menuDTO, row);
        row.setMenuCode(existing.getMenuCode());
        row.setIsDelete(existing.getIsDelete());
        row.setFuncCode(StringUtil.nvl(row.getFuncCode(), existing.getFuncCode()));
        row.setParentMenuId(StringUtil.nvl(row.getParentMenuId(), existing.getParentMenuId()));
        row.fillModifyTime(AdminScope.actor().getUserId());
        validateRelations(row);

        try {
            menuDao.updateById(row);
            navigationVersion.changed();
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("Menu code or id already exists");
        }
    }

    /**
     * 检查菜单关联的父节点与功能是否有效。
     *
     * @param row 业务记录
     */
    private void validateRelations(MenuDO row) {
        HashSet<String> visited = new HashSet<>();
        visited.add(row.getMenuId());
        String parent = row.getParentMenuId();
        while (StringUtil.isNotBlank(parent)) {
            ThrowUtil.throwIf(!visited.add(parent),
                    () -> new BusinessException("Parent menu cannot point to itself or a descendant"));
            parent = selectById(parent).getParentMenuId();
        }

        if (StringUtil.isNotBlank(row.getFuncCode())) {
            FunctionDO query = new FunctionDO();
            query.setFuncCode(row.getFuncCode());
            query.setIsDelete(0);
            ThrowUtil.throwIf(functionDao.count(query) == 0,
                    () -> new BusinessException("Referenced function does not exist"));
        }
    }
}
