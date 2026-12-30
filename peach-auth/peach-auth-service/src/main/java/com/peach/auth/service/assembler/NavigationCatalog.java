package com.peach.auth.service.assembler;

import com.peach.auth.dao.MenuDao;
import com.peach.auth.dao.RouterDao;
import com.peach.auth.vo.MenuVO;
import com.peach.auth.vo.RouterVO;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.util.StringUtil;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.CollectionUtils;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 仅按本次已授权的功能编码复用平台导航定义。用户、机构、角色和资源权限每次重新计算。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/27 00:00
 */
@Service
@RequiredArgsConstructor
@Validated
public class NavigationCatalog {
    private final MenuDao menuDao;
    private final RouterDao routerDao;

    /**
     * 导航展示数据，使用可反序列化的列表类型，不能用于接口授权。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/27 00:00
     */
    @Data
    public static class Definitions {
        private List<MenuVO> menus;
        private List<RouterVO> routers;
    }

    /**
     * 功能集合来源于当前机构授权查询，定义变更提交后清理导航缓存并撤销在途回填。
     */
    @Cacheable(cacheNames = "navigation", sync = true, key = "@navigationCache.key(#p0)",
            condition = "!#root.target.inTransaction()")
    public Definitions load(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) Set<String> funcCodes) {
        Definitions result = new Definitions();
        result.setMenus(loadMenus(funcCodes));
        result.setRouters(loadRouters(funcCodes));
        return result;
    }

    /**
     * 写事务内直接查库，避免把未提交的定义放进共享缓存。
     */
    public boolean inTransaction() {
        return TransactionSynchronizationManager.isActualTransactionActive();
    }

    /**
     * 加载导航菜单及所需的层级信息。
     *
     * @param funcCodes 功能编码集合
     * @return 可见菜单集合
     */
    private List<MenuVO> loadMenus(Set<String> funcCodes) {
        if (funcCodes.isEmpty()) {
            return new ArrayList<>();
        }
        List<MenuVO> menus = menuDao.selectByFuncCodes(funcCodes);
        if (CollectionUtils.isEmpty(menus)) {
            return new ArrayList<>();
        }
        Map<String, MenuVO> result = new LinkedHashMap<>();

        for (MenuVO menu : menus) {
            if (menu != null && StringUtil.isNotBlank(menu.getMenuId())) {
                result.put(menu.getMenuId(), menu);
            }
        }

        Map<String, MenuVO> catalogs = new LinkedHashMap<>();
        List<MenuVO> available = menuDao.selectCatalogs();

        if (available != null) {
            for (MenuVO catalog : available) {
                catalogs.put(catalog.getMenuId(), catalog);
            }
        }

        for (MenuVO menu : menus) {
            if (menu == null) {
                continue;
            }

            String parent = menu.getParentMenuId();
            Set<String> visited = new LinkedHashSet<>();

            while (StringUtil.isNotBlank(parent) && visited.add(parent)) {
                MenuVO catalog = catalogs.get(parent);

                if (catalog == null) {
                    break;
                }

                result.putIfAbsent(parent, catalog);
                parent = catalog.getParentMenuId();
            }
        }
        return new ArrayList<>(result.values());
    }

    /**
     * 加载功能路由及公共路由。
     *
     * @param funcCodes 功能编码集合
     * @return 可用路由集合
     */
    private List<RouterVO> loadRouters(Set<String> funcCodes) {
        Map<String, RouterVO> routerMap = new LinkedHashMap<>();
        List<RouterVO> publicRouters = routerDao.selectPublicRouters();
        if (!CollectionUtils.isEmpty(publicRouters)) {
            for (RouterVO router : publicRouters) {
                if (router != null && StringUtil.isNotBlank(router.getRouterId())) {
                    routerMap.put(router.getRouterId(), router);
                }
            }
        }
        if (!funcCodes.isEmpty()) {
            List<RouterVO> authorizedRouters = routerDao.selectByFuncCodes(funcCodes);
            if (!CollectionUtils.isEmpty(authorizedRouters)) {
                for (RouterVO router : authorizedRouters) {
                    if (router != null && StringUtil.isNotBlank(router.getRouterId())) {
                        routerMap.put(router.getRouterId(), router);
                    }
                }
            }
        }
        return new ArrayList<>(routerMap.values());
    }

}
