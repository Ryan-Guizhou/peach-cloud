package com.peach.auth.service.assembler;

import com.peach.auth.dao.AuthFunctionDao;
import com.peach.auth.dao.AuthResourceDao;
import com.peach.auth.vo.AuthFunctionVO;
import com.peach.auth.vo.AuthResourceVO;
import com.peach.auth.vo.LoginPermissionSnapshotVO;
import com.peach.auth.vo.RoleVO;
import com.peach.auth.vo.UserOrgVO;
import com.peach.common.util.StringUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 登录权限快照装配器，统一编译角色、功能、菜单、路由与资源授权结果。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 20:00
 */
@Service
@RequiredArgsConstructor
public class LoginPermissionAssembler {

    private final AuthFunctionDao authFunctionDao;
    private final AuthResourceDao authResourceDao;
    private final NavigationCatalog navigation;

    public LoginPermissionSnapshotVO assemble(UserOrgVO currentUserOrg,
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
        snapshot.setApiResourceCodes(extractResourceCodes(resources, "API"));
        snapshot.setButtonResourceCodes(extractResourceCodes(resources, "BUTTON"));
        return snapshot;
    }

    private Set<String> collectRoleCodes(List<RoleVO> roleList) {
        if (CollectionUtils.isEmpty(roleList)) {
            return Set.of();
        }
        return roleList.stream()
                .map(RoleVO::getRoleCode)
                .filter(StringUtil::isNotBlank)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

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
            String key = resource.getOpType() + ":" + resource.getResourceCode();
            resourceMap.put(key, resource);
        }
        return new ArrayList<>(resourceMap.values());
    }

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
