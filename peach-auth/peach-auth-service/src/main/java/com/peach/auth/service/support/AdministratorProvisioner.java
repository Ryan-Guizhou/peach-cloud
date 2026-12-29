package com.peach.auth.service.support;

import com.peach.auth.dao.RoleDao;
import com.peach.common.constant.ValidationMessageKey;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;

/**
 * 维护预制管理员的实际机构绑定和授权数据，不参与鉴权放行判断。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 16:00
 */
@Slf4j
@Service
@Validated
@RequiredArgsConstructor
public class AdministratorProvisioner {

    private final RoleDao roles;

    private final LoginPermissionCacheRefresher refresher;

    /**
     * 在创建机构的事务中建立预制管理员机构、角色及完整授权。
     *
     * @param orgId 新机构 ID
     */
    public void provisionOrganization(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String orgId) {
        String operator = AdminScope.actor().getUserId();
        roles.provisionAdministratorRole(orgId, operator);
        roles.provisionAdministratorOrganization(orgId, operator);
        roles.provisionAdministratorMember(orgId, operator);
        synchronizeDefinitions();
    }

    /**
     * 在定义变更的事务内补齐预制角色授权，提交后刷新全部受影响角色的成员权限。
     */
    public void synchronizeDefinitions() {
        String operator = AdminScope.actor().getUserId();
        roles.lockProvisionedAdministrators();
        roles.provisionAdministratorFunctions(operator);
        roles.provisionAdministratorResources(operator);
        PermissionRefreshSupport.afterCommit(() -> {
            for (var role : roles.selectPermissionRoles()) {
                refresher.refreshUsersByRole(role.getOrgId(), role.getRoleCode());
            }
        });
    }
}
