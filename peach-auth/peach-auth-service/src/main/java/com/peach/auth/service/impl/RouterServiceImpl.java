package com.peach.auth.service.impl;

import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.auth.service.support.NavigationVersion;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import com.peach.auth.dao.FunctionDao;
import com.peach.auth.dao.RouterDao;
import com.peach.auth.dto.RouterDTO;
import com.peach.auth.entity.FunctionDO;
import com.peach.auth.entity.RouterDO;
import com.peach.auth.qo.RouterQO;
import com.peach.auth.service.IRouterService;
import com.peach.auth.service.support.AdminScope;
import com.peach.auth.vo.RouterVO;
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


/**
 * 路由查询和维护，按主键更新并验证功能归属。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 21:00
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Validated
public class RouterServiceImpl implements IRouterService {

    private final RouterDao routerDao;
    private final FunctionDao functionDao;
    private final CodeGenerator codeGenerator;
    private final NavigationVersion navigationVersion;

    @Override
    public PageInfo<RouterVO> pageList(RouterQO query) {
        return PageMethod.startPage(query.getPageNum(), query.getPageSize())
                .doSelectPageInfo(() -> routerDao.selectByQO(query));
    }

    @Override
    public RouterVO selectById(String id) {
        RouterVO row = routerDao.selectById(id);
        ThrowUtil.throwIf(row == null,
                () -> new BusinessException("Route does not exist or is not accessible"));
        return row;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void add(RouterDTO input) {
        RouterDO row = new RouterDO();
        BeanUtils.copyProperties(input, row);
        row.setRouterId(UniqueIdFacade.generateUuid());
        row.setIsAuth(row.getIsAuth() == null ? PubCommonConst.LOGIC_TRUE : row.getIsAuth());
        row.setIsCache(row.getIsCache() == null ? PubCommonConst.LOGIC_FLASE : row.getIsCache());
        row.setRouterLevel(row.getRouterLevel() == null ? 2 : row.getRouterLevel());
        row.setIsDelete(PubCommonConst.LOGIC_FLASE);
        row.setRouterCode(codeGenerator.next("ROUTER"));
        row.fillCreateTime(AdminScope.actor().getUserId());
        validateFunction(row);

        try {
            routerDao.insert(row);
            navigationVersion.changed();
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("Route code or URL already exists");
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(RouterDTO input) {
        RouterVO row = selectById(input.getRouterId());
        ThrowUtil.throwIf(input.getRouterCode() != null && !input.getRouterCode().equals(row.getRouterCode()),
                () -> new BusinessException("Route code cannot be changed after creation"));

        BeanUtils.copyProperties(input, row, "isAuth", "isCache", "routerCode", "funcCode");
        StringUtil.overrideIfNotNull(input.getFuncCode(), row::setFuncCode);
        StringUtil.overrideIfNotNull(input.getIsAuth(), row::setIsAuth);
        StringUtil.overrideIfNotNull(input.getIsCache(), row::setIsCache);
        validateFunction(row);
        row.fillModifyTime(AdminScope.actor().getUserId());
        row.setIsAuth(input.getIsAuth());
        row.setIsCache(input.getIsCache());

        try {
            routerDao.updateById(row);
            navigationVersion.changed();
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("Route code or URL already exists");
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void delById(String id) {
        selectById(id);
        routerDao.delById(id);
        navigationVersion.changed();
    }

    @Override
    public boolean uniqueRouterCode(RouterDTO input) {
        RouterDO query = new RouterDO();
        query.setRouterId(input.getRouterId());
        query.setRouterCode(input.getRouterCode());
        return routerDao.countByRouterCode(query) > 0;
    }

    /**
     * 检查路由引用的功能定义。
     *
     * @param row 业务记录
     */
    private void validateFunction(RouterDO row) {
        if (row.getFuncCode() == null || row.getFuncCode().isBlank()) {
            ThrowUtil.throwIf(Integer.valueOf(1).equals(row.getIsAuth()),
                    () -> new BusinessException("An authorized route must reference a function"));
            return;
        }

        FunctionDO query = new FunctionDO();
        query.setFuncCode(row.getFuncCode());
        query.setIsDelete(0);
        ThrowUtil.throwIf(functionDao.count(query) == 0,
                () -> new BusinessException("Referenced function does not exist"));
    }
}
