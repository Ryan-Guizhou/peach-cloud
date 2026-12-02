package com.peach.auth.service.impl;

import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.auth.dao.MenuDao;
import com.peach.auth.dao.PlatformCatalogDao;
import com.peach.auth.dao.RouterDao;
import com.peach.auth.dto.PlatformMenuDTO;
import com.peach.auth.dto.PlatformRouterDTO;
import com.peach.auth.entity.MenuDO;
import com.peach.auth.entity.RouterDO;
import com.peach.auth.qo.PlatformCatalogQO;
import com.peach.auth.vo.FunctionVO;
import com.peach.auth.vo.MenuVO;
import com.peach.auth.vo.RouterVO;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.StringUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.satoken.context.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * 平台维护租户及共享功能的全局导航；导航不创建角色授权或改变API权限。受保护的平台入口独立维护。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 18:51
 */
@Indexed
@Service
@RequiredArgsConstructor
public class PlatformNavigationService {

    private final PlatformMemberService platformMemberService;
    private final PlatformCatalogDao catalogDao;
    private final MenuDao menuDao;
    private final RouterDao routerDao;

    /**
     * 分页查询全局菜单，不读取历史租户私有定义。
     * @param query 全局目录条件
     * @return 菜单分页
     */
    public PageInfo<MenuVO> menuPage(PlatformCatalogQO query) {
        platformMemberService.requirePermission("platformCatalog:view", null);
        checkPage(query);
        return PageMethod.startPage(query.getPageNum(), query.getPageSize())
                .doSelectPageInfo(() -> menuDao.selectGlobalPage(query));
    }

    /**
     * 分页查询全局路由。
     * @param query 全局目录条件
     * @return 路由分页
     */
    public PageInfo<RouterVO> routerPage(PlatformCatalogQO query) {
        platformMemberService.requirePermission("platformCatalog:view", null);
        checkPage(query);
        return PageMethod.startPage(query.getPageNum(), query.getPageSize())
                .doSelectPageInfo(() -> routerDao.selectGlobalPage(query));
    }

    /**
     * 读取单条全局菜单；不存在或不属于全局目录时拒绝。
     * @param id 菜单ID
     * @return 菜单定义
     */
    public MenuVO selectMenu(String id) {
        platformMemberService.requirePermission("platformCatalog:view", null);
        MenuVO row = menuDao.selectGlobalById(id);
        ThrowUtil.throwIfNull(row, () -> new BusinessException("Global menu does not exist"));
        return row;
    }

    /**
     * 读取单条全局路由；不允许读取租户私有记录。
     * @param id 路由ID
     * @return 路由定义
     */
    public RouterVO selectRouter(String id) {
        platformMemberService.requirePermission("platformCatalog:view", null);
        RouterVO row = routerDao.selectGlobalById(id);
        ThrowUtil.throwIfNull(row, () -> new BusinessException("Global route does not exist"));
        return row;
    }

    /**
     * 新增菜单；叶子必须引用同一全局功能下已启用且需要授权的路由。
     * @param input 菜单定义
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void addMenu(PlatformMenuDTO input) {
        UserContext actor = platformMemberService.requireSuperAdminForWrite();
        ThrowUtil.throwIf(StringUtil.isNotBlank(input.getMenuId()) || input.getVersion() != null,
                () -> new BusinessException("Creation must not specify an existing definition"));
        FunctionVO function = requireFunction(input.getFuncId(), true);
        MenuDO row = new MenuDO();
        BeanUtils.copyProperties(input, row);
        row.setMenuId(UniqueIdFacade.generateUuid());
        row.setFuncCode(function.getFuncCode());
        row.setIsDelete(0);
        row.setSfBlank(0);
        row.setParentMenuId(StringUtil.isBlank(row.getParentMenuId()) ? null : row.getParentMenuId());
        row.setMenuUrl(StringUtil.isBlank(row.getMenuUrl()) ? null : row.getMenuUrl());
        validateMenu(row);
        row.fillCreateTime(actor.getUserId());

        try {
            requireChanged(menuDao.insertGlobal(row));
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("Global menu code already exists");
        }
    }

    /**
     * 修改菜单展示信息和父目录；稳定功能、编码、叶子类型及绑定地址不可改写。
     * @param input 含原版本的菜单定义
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void updateMenu(PlatformMenuDTO input) {
        UserContext actor = platformMemberService.requireSuperAdminForWrite();
        MenuVO row = lockMenu(input.getMenuId(), input.getVersion());
        ThrowUtil.throwIf(!Objects.equals(row.getMenuCode(), input.getMenuCode())
                        || !Objects.equals(row.getFuncId(), input.getFuncId())
                        || !Objects.equals(row.getIsLeaf(), input.getIsLeaf())
                        || !Objects.equals(Objects.toString(row.getMenuUrl(), ""), Objects.toString(input.getMenuUrl(), "")),
                () -> new BusinessException("Menu identity and route binding are immutable"));
        requireFunction(row.getFuncId(), Integer.valueOf(0).equals(input.getIsDisable()));
        row.setMenuName(input.getMenuName());
        row.setParentMenuId(StringUtil.isBlank(input.getParentMenuId()) ? null : input.getParentMenuId());
        row.setSortNo(input.getSortNo());
        row.setIsShow(input.getIsShow());
        row.setIsDisable(input.getIsDisable());
        row.setMenuIcon(input.getMenuIcon());
        validateMenu(row);

        if (Integer.valueOf(1).equals(row.getIsDisable()) || Integer.valueOf(0).equals(row.getIsShow())) {
            requireNoChildren(row.getMenuId());
        }

        row.fillModifyTime(actor.getUserId());
        requireChanged(menuDao.updateGlobal(row));
    }

    /**
     * 逻辑删除无子菜单的全局定义，不删除功能或租户授权。
     * @param id 菜单ID
     * @param version 原版本
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void deleteMenu(String id, Long version) {
        UserContext actor = platformMemberService.requireSuperAdminForWrite();
        MenuVO row = lockMenu(id, version);
        requireNoChildren(id);
        row.setIsDelete(1);
        row.fillModifyTime(actor.getUserId());
        requireChanged(menuDao.updateGlobal(row));
    }

    /**
     * 新增绑定全局功能的受授权路由，不接受公共路由或平台保留入口。
     * @param input 路由定义
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void addRouter(PlatformRouterDTO input) {
        UserContext actor = platformMemberService.requireSuperAdminForWrite();
        ThrowUtil.throwIf(StringUtil.isNotBlank(input.getRouterId()) || input.getVersion() != null,
                () -> new BusinessException("Creation must not specify an existing definition"));
        FunctionVO function = requireFunction(input.getFuncId(), true);
        validateRoute(input.getRouterUrl(), input.getFilePath());
        RouterDO row = new RouterDO();
        BeanUtils.copyProperties(input, row);
        row.setRouterId(UniqueIdFacade.generateUuid());
        row.setFuncCode(function.getFuncCode());
        row.setIsAuth(1);
        row.setIsDelete(0);
        row.fillCreateTime(actor.getUserId());

        try {
            requireChanged(routerDao.insertGlobal(row));
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("Global route code or URL already exists");
        }
    }

    /**
     * 修改路由展示名称、缓存或启用状态；身份和组件绑定不可改写。
     * @param input 含原版本的路由定义
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void updateRouter(PlatformRouterDTO input) {
        UserContext actor = platformMemberService.requireSuperAdminForWrite();
        RouterVO row = lockRouter(input.getRouterId(), input.getVersion());
        ThrowUtil.throwIf(!Objects.equals(row.getRouterCode(), input.getRouterCode())
                        || !Objects.equals(row.getFuncId(), input.getFuncId())
                        || !Objects.equals(row.getRouterUrl(), input.getRouterUrl())
                        || !Objects.equals(row.getFilePath(), input.getFilePath())
                        || !Objects.equals(row.getModuleCode(), input.getModuleCode())
                        || !Objects.equals(row.getRouterLevel(), input.getRouterLevel()),
                () -> new BusinessException("Route identity and component binding are immutable"));
        requireFunction(row.getFuncId(), Integer.valueOf(0).equals(input.getIsDisable()));
        validateRoute(row.getRouterUrl(), row.getFilePath());
        ThrowUtil.throwIf(!Integer.valueOf(1).equals(row.getIsAuth()),
                () -> new BusinessException("Only authorized navigation routes can be maintained"));

        if (Integer.valueOf(1).equals(input.getIsDisable())) {
            requireNoMenuReferences(row);
        }

        row.setRouterName(input.getRouterName());
        row.setIsCache(input.getIsCache());
        row.setIsDisable(input.getIsDisable());
        row.fillModifyTime(actor.getUserId());
        requireChanged(routerDao.updateGlobal(row));
    }

    /**
     * 逻辑删除路由前确认所有关联菜单已解除。
     * @param id 路由ID
     * @param version 原版本
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void deleteRouter(String id, Long version) {
        UserContext actor = platformMemberService.requireSuperAdminForWrite();
        RouterVO row = lockRouter(id, version);
        requireNoMenuReferences(row);
        row.setIsDelete(1);
        row.fillModifyTime(actor.getUserId());
        requireChanged(routerDao.updateGlobal(row));
    }

    /**
     * 校验菜单目录关系、功能范围和路由绑定。
     * @param row 全局菜单
     */
    private void validateMenu(MenuDO row) {
        ThrowUtil.throwIf(!Set.of(0, 1).contains(row.getIsLeaf()),
                () -> new BusinessException("Invalid menu kind"));

        if (Integer.valueOf(1).equals(row.getIsLeaf())) {
            ThrowUtil.throwIf(StringUtil.isBlank(row.getMenuUrl()),
                    () -> new BusinessException("Leaf menu requires a route"));
            RouterVO route = routerDao.lockGlobalByUrl(row.getMenuUrl());
            ThrowUtil.throwIf(route == null || !Objects.equals(route.getFuncId(), row.getFuncId())
                            || !Objects.equals(route.getFuncCode(), row.getFuncCode())
                            || !Integer.valueOf(1).equals(route.getIsAuth())
                            || !Integer.valueOf(0).equals(route.getIsDisable()),
                    () -> new BusinessException("Menu requires an enabled authorized route for the same function"));
        } else {
            ThrowUtil.throwIf(StringUtil.isNotBlank(row.getMenuUrl()),
                    () -> new BusinessException("Catalog menu cannot bind a route"));
        }

        Set<String> visited = new HashSet<>();
        visited.add(row.getMenuId());
        String parent = row.getParentMenuId();

        while (StringUtil.isNotBlank(parent)) {
            ThrowUtil.throwIf(!visited.add(parent),
                    () -> new BusinessException("Menu hierarchy contains a cycle"));
            MenuVO ancestor = menuDao.lockGlobalById(parent);
            ThrowUtil.throwIf(ancestor == null || !Integer.valueOf(0).equals(ancestor.getIsLeaf())
                            || !Integer.valueOf(0).equals(ancestor.getIsDisable())
                            || !Integer.valueOf(1).equals(ancestor.getIsShow()),
                    () -> new BusinessException("Parent must be an enabled global catalog menu"));
            requireFunctionAncestor(row.getFuncId(), ancestor.getFuncId());
            parent = ancestor.getParentMenuId();
        }
    }

    /**
     * 父菜单只能属于当前功能或其全局父功能，不能借菜单层级跨授权路径。
     * @param funcId 当前功能ID
     * @param parentFuncId 父目录功能ID
     */
    private void requireFunctionAncestor(String funcId, String parentFuncId) {
        Set<String> visited = new HashSet<>();

        while (StringUtil.isNotBlank(funcId) && visited.add(funcId)) {
            FunctionVO function = requireFunction(funcId, true);
            if (Objects.equals(funcId, parentFuncId)) {
                return;
            }

            funcId = function.getParentFuncId();
        }

        throw new BusinessException("Parent menu function is outside the function hierarchy");
    }

    /**
     * 仅接受安全的本地页面地址与组件目录；平台固定治理页不属于租户导航。
     * @param url 页面地址
     * @param component 前端组件目录
     */
    private void validateRoute(String url, String component) {
        ThrowUtil.throwIf(url == null || !url.matches("/[A-Za-z0-9_-]+(/[A-Za-z0-9_-]+)*")
                        || Set.of("/tenant", "/workspace", "/profile", "/login", "/403", "/404").contains(url)
                        || url.startsWith("/platform-") || url.startsWith("/auth/")
                        || component == null || !component.matches("[A-Za-z0-9_-]+(/[A-Za-z0-9_-]+)+")
                        || component.startsWith("auth/") || component.startsWith("error/")
                        || Set.of("system/tenant", "system/platform-member", "system/platform-catalog",
                        "workspace/overview", "user/profile").contains(component),
                () -> new BusinessException("Route points to a reserved or invalid navigation page"));
    }

    /**
     * 核对稳定全局功能和权限范围；不把平台专属定义作为租户导航。
     * @param id 功能ID
     * @param enabled 是否必须启用
     * @return 全局功能
     */
    private FunctionVO requireFunction(String id, boolean enabled) {
        ThrowUtil.throwIf(StringUtil.isBlank(id), () -> new BusinessException("Function ID is required"));
        FunctionVO row = catalogDao.lockFunction(id);
        ThrowUtil.throwIf(row == null || !Set.of("PLATFORM", "TENANT", "SHARED").contains(Objects.toString(row.getFuncScope(), ""))
                        || (enabled && !Integer.valueOf(0).equals(row.getIsDisable())),
                () -> new BusinessException("An enabled global function is required"));
        return row;
    }

    /**
     * 锁定并检查菜单定义版本。
     * @param id 菜单ID
     * @param version 原版本
     * @return 已锁定菜单
     */
    private MenuVO lockMenu(String id, Long version) {
        MenuVO row = menuDao.lockGlobalById(id);
        ThrowUtil.throwIf(row == null || version == null || !Objects.equals(row.getVersion(), version),
                () -> new BusinessException("Global menu changed, refresh and retry"));
        return row;
    }

    /**
     * 锁定并检查路由定义版本。
     * @param id 路由ID
     * @param version 原版本
     * @return 已锁定路由
     */
    private RouterVO lockRouter(String id, Long version) {
        RouterVO row = routerDao.lockGlobalById(id);
        ThrowUtil.throwIf(row == null || version == null || !Objects.equals(row.getVersion(), version),
                () -> new BusinessException("Global route changed, refresh and retry"));
        return row;
    }

    private void requireNoChildren(String id) {
        ThrowUtil.throwIf(menuDao.countGlobalChildren(id) > 0,
                () -> new BusinessException("Move or remove child menus first"));
    }

    private void requireNoMenuReferences(RouterVO row) {
        ThrowUtil.throwIf(menuDao.countGlobalRouteReferences(row.getFuncId(), row.getRouterUrl()) > 0,
                () -> new BusinessException("Remove dependent menus before disabling or deleting the route"));
    }

    private void requireChanged(int changed) {
        ThrowUtil.throwIf(changed != 1, () -> new BusinessException("Navigation definition changed, refresh and retry"));
    }

    /**
     * 限制导航目录查询分页参数，拒绝非正页码及超过100条的分页。
     * @param query 平台目录分页查询
     * @throws BusinessException 校验或授权条件不满足
     */
    private void checkPage(PlatformCatalogQO query) {
        ThrowUtil.throwIf(query.getPageNum() == null || query.getPageSize() == null
                        || query.getPageNum() < 1 || query.getPageSize() < 1 || query.getPageSize() > 100,
                () -> new BusinessException("Invalid pagination"));
    }
}
