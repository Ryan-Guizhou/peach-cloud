package com.peach.auth.service.impl;

import com.peach.auth.dao.RoleDao;
import com.peach.auth.dao.TenantEntitlementDao;
import com.peach.auth.entity.AuthFunctionDO;
import com.peach.auth.entity.AuthResourceDO;
import com.peach.auth.vo.FunctionVO;
import com.peach.auth.vo.ResourceVO;
import com.peach.auth.vo.RoleVO;
import com.peach.auth.vo.TenantVO;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.StringUtil;
import com.peach.common.util.ThrowUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 新租户能力上限初始化。只开通明确配置为必需的可授予全局定义，
 * 不复制历史租户、不复活撤销授权；仅为受保护的初始管理员登记普通必需角色许可。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Indexed
@Service
@RequiredArgsConstructor
public class TenantEntitlementInitializationService {

    private final TenantEntitlementDao entitlementDao;

    private final RoleDao roleDao;

    /**
     * 调用者持有真实租户主记录锁，能力记录及任务完成必须同事务提交。
     * @param tenant 当前已锁定待激活租户
     * @param now 当前业务时间
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void initialize(TenantVO tenant, String now) {
        ThrowUtil.throwIf(tenant == null || !"PENDING".equals(tenant.getStatus())
                        || StringUtil.isBlank(tenant.getTenantId()),
                () -> new BusinessException("Tenant is not awaiting initialization"));

        RoleVO role = roleDao.selectReservedRole(tenant.getTenantId(), tenant.getRootOrgId(), "TENANT_ADMIN");
        ThrowUtil.throwIf(role == null || StringUtil.isBlank(role.getRoleId())
                        || !"TENANT_ADMIN".equals(role.getRoleKey())
                        || !"TENANT_ADMIN".equals(role.getRoleCode())
                        || !"TENANT".equals(role.getRoleScope()) || !"SYSTEM".equals(role.getRoleType())
                        || !"ENABLE".equals(role.getStatus())
                        || !Objects.equals(tenant.getTenantId(), role.getTenantId())
                        || !Objects.equals(tenant.getRootOrgId(), role.getOrgId())
                        || !Integer.valueOf(0).equals(role.getIsDelete()),
                () -> new BusinessException("Stable initial tenant administrator role is unavailable"));

        List<FunctionVO> functions = entitlementDao.lockRequiredFunctions();
        List<ResourceVO> resources = entitlementDao.lockRequiredResources();
        ThrowUtil.throwIf(functions.isEmpty() || resources.isEmpty(),
                () -> new BusinessException("Required global catalog has not been configured"));

        Map<String, FunctionVO> byId = new HashMap<>();
        for (FunctionVO function : functions) {
            ThrowUtil.throwIf(StringUtil.isBlank(function.getFuncId())
                            || StringUtil.isBlank(function.getFuncCode())
                            || !tenantGrantable(function.getFuncScope(), function.getIsGrantable(), function.getIsDisable())
                            || byId.putIfAbsent(function.getFuncId(), function) != null,
                    () -> new BusinessException("Required function is not grantable"));
        }

        for (FunctionVO function : functions) {
            Set<String> visited = new HashSet<>();
            FunctionVO current = function;
            while (current != null) {
                ThrowUtil.throwIf(!visited.add(current.getFuncId()),
                        () -> new BusinessException("Required function hierarchy contains a cycle"));
                String parentId = current.getParentFuncId();
                if (StringUtil.isBlank(parentId)) {
                    break;
                }
                FunctionVO parent = byId.get(parentId);
                ThrowUtil.throwIfNull(parent,
                        () -> new BusinessException("Required parent function is not configured"));
                current = parent;
            }
        }

        for (ResourceVO resource : resources) {
            FunctionVO parent = byId.get(resource.getFuncId());
            ThrowUtil.throwIf(parent == null || StringUtil.isBlank(resource.getResourceId())
                            || StringUtil.isBlank(resource.getResourceCode())
                            || !Objects.equals(parent.getFuncCode(), resource.getFuncCode())
                            || !tenantGrantable(resource.getResourceScope(), resource.getIsGrantable(), resource.getIsDisable())
                            || !Integer.valueOf(0).equals(resource.getIsPrivileged())
                            || !Set.of("API", "BUTTON").contains(Objects.toString(resource.getResourceType(), "")),
                    () -> new BusinessException("Required resource is not grantable"));
        }

        for (FunctionVO function : functions) {
            entitlementDao.insertInitialFunction(UniqueIdFacade.generateUuid(), tenant.getTenantId(),
                    function.getFuncId(), now);
            ThrowUtil.throwIf(entitlementDao.countEnabledFunction(tenant.getTenantId(), function.getFuncId(), now) != 1,
                    () -> new BusinessException("Required function entitlement is unavailable"));
        }

        for (ResourceVO resource : resources) {
            entitlementDao.insertInitialResource(UniqueIdFacade.generateUuid(), tenant.getTenantId(),
                    resource.getResourceId(), now);
            ThrowUtil.throwIf(entitlementDao.countEnabledResource(tenant.getTenantId(), resource.getResourceId(), now) != 1,
                    () -> new BusinessException("Required resource entitlement is unavailable"));
        }

        initializeRoleGrants(tenant, role, functions, resources, now);
    }

    /**
     * 将长期有效的必需能力显式登记到初始租户管理员的稳定授权路径。
     * 事务重试只接受已有且完整一致的记录，不复活删除记录，也不赋予转授、字段或敏感许可。
     * @param tenant 已锁定待激活租户
     * @param role 已验证的受保护租户管理员角色
     * @param functions 已锁定全局必需功能
     * @param resources 已锁定全局必需资源
     * @param now 当前业务时间
     */
    private void initializeRoleGrants(TenantVO tenant, RoleVO role, List<FunctionVO> functions,
                                      List<ResourceVO> resources, String now) {
        for (FunctionVO function : functions) {
            AuthFunctionDO row = new AuthFunctionDO();
            row.setId(UniqueIdFacade.generateUuid());
            row.setTenantId(tenant.getTenantId());
            row.setOrgId(role.getOrgId());
            row.setPartyCode(role.getRoleCode());
            row.setRoleId(role.getRoleId());
            row.setFuncId(function.getFuncId());
            row.setFuncCode(function.getFuncCode());
            row.setPartyType("ROLE");
            row.setState("ENABLE");
            row.setCanDelegate(0);
            row.setIsDelete(0);
            row.setCreatedTime(now);
            row.setCreatorId(tenant.getCreatorId());
            entitlementDao.insertInitialRoleFunction(row);
            ThrowUtil.throwIf(entitlementDao.countInitialRoleFunction(row) != 1,
                    () -> new BusinessException("Required stable role function grant is unavailable"));
        }

        for (ResourceVO resource : resources) {
            AuthResourceDO row = new AuthResourceDO();
            row.setResourceId(UniqueIdFacade.generateUuid());
            row.setTenantId(tenant.getTenantId());
            row.setOrgId(role.getOrgId());
            row.setPartyCode(role.getRoleCode());
            row.setRoleId(role.getRoleId());
            row.setFuncId(resource.getFuncId());
            row.setDefinitionResourceId(resource.getResourceId());
            row.setFuncCode(resource.getFuncCode());
            row.setOpType(resource.getResourceType());
            row.setResourceCode(resource.getResourceCode());
            row.setResourceName(resource.getResourceName());
            row.setCanDelegate(0);
            row.setIsDelete(0);
            row.setCreatedTime(now);
            row.setCreatorId(tenant.getCreatorId());
            entitlementDao.insertInitialRoleResource(row);
            ThrowUtil.throwIf(entitlementDao.countInitialRoleResource(row) != 1,
                    () -> new BusinessException("Required stable role resource grant is unavailable"));
        }
    }

    /** 全局定义须显式允许授予租户，平台专属定义永远不进入租户默认能力。 */
    private static boolean tenantGrantable(String scope, Integer grantable, Integer disabled) {
        return ("TENANT".equals(scope) || "SHARED".equals(scope))
                && Integer.valueOf(1).equals(grantable)
                && Integer.valueOf(0).equals(disabled);
    }
}
