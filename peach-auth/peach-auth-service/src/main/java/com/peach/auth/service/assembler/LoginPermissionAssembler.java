package com.peach.auth.service.assembler;

import com.peach.common.constant.PubCommonConst;
import com.peach.auth.common.AuthPermissionConst;
import com.peach.auth.dao.AuthFunctionDao;
import com.peach.auth.dao.AuthResourceDao;
import com.peach.auth.vo.AuthFunctionVO;
import com.peach.auth.vo.AuthResourceVO;
import com.peach.auth.vo.LoginPermissionSnapshotVO;
import com.peach.auth.vo.RoleVO;
import com.peach.auth.vo.UserOrgVO;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.util.StringUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 登录权限快照装配器，统一编译角色、功能、菜单、路由与资源授权结果。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 20:00
 */
@Service
@Validated
@RequiredArgsConstructor
public class LoginPermissionAssembler {

    private final AuthFunctionDao authFunctionDao;

    private final AuthResourceDao authResourceDao;

    private final NavigationCatalog navigation;

    /**
     * 汇总当前机构下的菜单和资源权限。
     *
     * @param currentUserOrg 当前用户机构关系
     * @param roleList 角色列表
     * @return 当前机构权限快照
     */
    public LoginPermissionSnapshotVO assemble(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) UserOrgVO currentUserOrg,
            List<RoleVO> roleList) {
        LoginPermissionSnapshotVO snapshot = new LoginPermissionSnapshotVO();
        snapshot.setRoleList(roleList == null ? List.of() : roleList);

        Set<String> roleCodes = collectRoleCodes(roleList);

        if (roleCodes.isEmpty()) {
            return snapshot;
        }

        String orgId = currentUserOrg.getOrgId();
        Set<String> funcCodes = loadAuthorizedFunctionCodes(orgId, roleCodes);
        List<AuthResourceVO> resources = loadAuthorizedResources(orgId, roleCodes);
        var definitions = navigation.load(funcCodes);

        snapshot.setResourceList(resources);
        snapshot.setMenuList(definitions.getMenus());
        snapshot.setRouterList(definitions.getRouters());
        snapshot.setPermissionList(buildPermissionList(resources));
        snapshot.setApiResourceCodes(extractResourceCodes(resources, AuthPermissionConst.API));
        snapshot.setButtonResourceCodes(extractResourceCodes(resources, AuthPermissionConst.BUTTON));
        return snapshot;
    }

    /**
     * 提取用户已绑定的角色编码。
     *
     * @param roleList 角色列表
     * @return 不重复的角色编码
     */
    private Set<String> collectRoleCodes(List<RoleVO> roleList) {
        if (CollectionUtils.isEmpty(roleList)) {
            return Set.of();
        }
        return roleList.stream()
                .map(RoleVO::getRoleCode)
                .filter(StringUtil::isNotBlank)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /**
     * 加载角色获准访问的功能编码。
     *
     * @param orgId 机构标识
     * @param roleCodes 角色编码集合
     * @return 获准访问的功能集合
     */
    private Set<String> loadAuthorizedFunctionCodes(String orgId,
                                                    Set<String> roleCodes) {
        if (roleCodes.isEmpty()) {
            return Set.of();
        }
        List<AuthFunctionVO> authFunctions = authFunctionDao.selectByPartyCodes(
                orgId, roleCodes);
        if (CollectionUtils.isEmpty(authFunctions)) {
            return Set.of();
        }
        return authFunctions.stream()
                .map(AuthFunctionVO::getFuncCode)
                .filter(StringUtil::isNotBlank)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /**
     * 获取指定角色的资源授权记录。
     *
     * @param orgId 机构标识
     * @param roleCodes 角色编码集合
     * @return 资源授权明细
     */
    private List<AuthResourceVO> loadAuthorizedResources(String orgId,
                                                         Set<String> roleCodes) {
        if (roleCodes.isEmpty()) {
            return List.of();
        }
        List<AuthResourceVO> resources = authResourceDao.selectByPartyCodes(
                orgId, roleCodes);
        if (CollectionUtils.isEmpty(resources)) {
            return List.of();
        }
        Map<String, AuthResourceVO> resourceMap = new LinkedHashMap<>();
        for (AuthResourceVO resource : resources) {
            if (resource == null || StringUtil.isBlank(resource.getResourceCode())) {
                continue;
            }
            String key = resource.getOpType() + PubCommonConst.SEPARATOR_COLON + resource.getResourceCode();
            resourceMap.put(key, resource);
        }
        return new ArrayList<>(resourceMap.values());
    }

    /**
     * 将资源授权转换为权限列表。
     *
     * @param resourceList 资源列表
     * @return 资源权限列表
     */
    private List<String> buildPermissionList(List<AuthResourceVO> resourceList) {
        if (CollectionUtils.isEmpty(resourceList)) {
            return List.of();
        }
        Set<String> permissionSet = new LinkedHashSet<>();
        for (AuthResourceVO resource : resourceList) {
            if (resource != null && StringUtil.isNotBlank(resource.getResourceCode())) {
                permissionSet.add(resource.getResourceCode());
            }
        }
        return new ArrayList<>(permissionSet);
    }

    /**
     * 从授权记录中提取资源编码。
     *
     * @param resourceList 资源列表
     * @param opType 操作类型
     * @return 指定操作对应的资源编码，无匹配时为空列表
     */
    private List<String> extractResourceCodes(List<AuthResourceVO> resourceList, String opType) {
        if (CollectionUtils.isEmpty(resourceList) || StringUtil.isBlank(opType)) {
            return List.of();
        }
        Set<String> codes = new LinkedHashSet<>();
        for (AuthResourceVO resource : resourceList) {
            if (resource == null || StringUtil.isBlank(resource.getResourceCode())) {
                continue;
            }
            if (opType.equalsIgnoreCase(resource.getOpType())) {
                codes.add(resource.getResourceCode());
            }
        }
        return new ArrayList<>(codes);
    }
}
