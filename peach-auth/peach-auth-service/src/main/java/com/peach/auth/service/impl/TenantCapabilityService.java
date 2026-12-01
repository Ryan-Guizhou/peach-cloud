package com.peach.auth.service.impl;

import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.auth.dao.PlatformCatalogDao;
import com.peach.auth.dao.TenantDao;
import com.peach.auth.dao.TenantEntitlementDao;
import com.peach.auth.dto.TenantCapabilityDTO;
import com.peach.auth.qo.TenantCapabilityQO;
import com.peach.auth.vo.FunctionVO;
import com.peach.auth.vo.ResourceVO;
import com.peach.auth.vo.TenantCapabilityVO;
import com.peach.auth.vo.TenantVO;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.common.util.StringUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.satoken.context.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * 平台配置租户能力上限，使用稳定定义ID与持久版本。
 * 当前仅允许尚未激活的租户写入，避免活动会话的授权快照在撤权后继续生效。
 * 已激活租户的能力变更必须接入持久版本与失效闭环后开放。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class TenantCapabilityService {

    private final PlatformMemberService platformMemberService;

    private final TenantDao tenantDao;

    private final PlatformCatalogDao catalogDao;

    private final TenantEntitlementDao entitlementDao;

    /**
     * 分页读取指定租户的能力目录与历史开通状态；不读取客户业务记录。
     * @param query 查询条件
     * @return 能力目录分页
     */
    public PageInfo<TenantCapabilityVO> pageList(TenantCapabilityQO query) {
        platformMemberService.requireSuperAdmin();
        ThrowUtil.throwIfNull(tenantDao.selectByTenantId(query.getTenantId()),
                () -> new BusinessException("Tenant does not exist"));
        ThrowUtil.throwIf(query.getPageNum() == null || query.getPageSize() == null
                        || query.getPageNum() < 1 || query.getPageSize() < 1 || query.getPageSize() > 100,
                () -> new BusinessException("Invalid pagination"));
        boolean resource = isResource(query.getKind());
        return PageMethod.startPage(query.getPageNum(), query.getPageSize())
                .doSelectPageInfo(() -> {
                    if (resource) {
                        entitlementDao.selectResourceCapabilities(query);
                    } else {
                        entitlementDao.selectFunctionCapabilities(query);
                    }
                });
    }

    /**
     * 显式开通、停用或撤销一项能力。共享租户主记录锁，串行化初始化、激活及能力写入。
     * 首次开通不能携带版本；存在历史记录时必须提交当前版本，不隐式恢复已撤销授权。
     * @param input 平台能力变更命令
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void changeState(TenantCapabilityDTO input) {
        UserContext actor = platformMemberService.requireSuperAdminForWrite();
        boolean resource = isResource(input.getKind());
        String state = input.getState();
        ThrowUtil.throwIf(!Set.of("ENABLED", "DISABLED", "REVOKED").contains(Objects.toString(state, "")),
                () -> new BusinessException("Invalid entitlement state"));

        TenantVO tenant = tenantDao.lockByTenantId(input.getTenantId());
        ThrowUtil.throwIf(tenant == null || !"PENDING".equals(tenant.getStatus())
                        || tenant.getActivatedTime() != null,
                () -> new BusinessException("Only never-activated tenants can change capabilities before live revocation is available"));

        String tenantId = tenant.getTenantId();
        String definitionId = input.getDefinitionId();
        String now = DateUtil.nowTime();
        if (resource) {
            changeResource(tenantId, definitionId, input.getVersion(), state, actor.getUserId(), now);
        } else {
            changeFunction(tenantId, definitionId, input.getVersion(), state, actor.getUserId(), now);
        }

        log.info("Tenant capability state changed, tenantId={}, kind={}, definitionId={}, state={}, actorId={}",
                tenantId, input.getKind(), definitionId, state, actor.getUserId());
    }

    /**
     * 验证功能定义及完整父链，先开通父级，停用前先处理全部直接依赖。
     * @param tenantId 真实租户业务ID
     * @param definitionId 全局功能ID
     * @param version 已读记录版本
     * @param state 目标状态
     * @param actorId 操作者ID
     * @param now 当前业务时间
     */
    private void changeFunction(String tenantId, String definitionId, Long version,
                                String state, String actorId, String now) {
        FunctionVO definition = requireFunction(definitionId);
        TenantCapabilityVO existing = entitlementDao.lockFunctionEntitlement(tenantId, definitionId);
        boolean create = checkVersion(existing, version, state);
        if ("ENABLED".equals(state)) {
            requireGrantable(definition.getFuncScope(), definition.getIsGrantable(), definition.getIsDisable());
            requireParentChain(tenantId, definition.getParentFuncId(), definitionId, now);
        } else {
            ThrowUtil.throwIf(Integer.valueOf(1).equals(definition.getIsRequired()),
                    () -> new BusinessException("Required functions cannot be disabled or revoked"));
            ThrowUtil.throwIf(entitlementDao.countEnabledDependents(tenantId, definitionId) > 0,
                    () -> new BusinessException("Disable dependent functions and resources first"));
        }

        int changed = create
                ? entitlementDao.insertManualFunction(UniqueIdFacade.generateUuid(), tenantId, definitionId, actorId, now)
                : entitlementDao.updateFunctionEntitlement(tenantId, definitionId, version, state, actorId, now);
        requireChanged(changed);
    }

    /**
     * 资源必须绑定真实全局功能与已开通的完整父链。
     * 敏感资源及字段策略不在普通开通入口中授权。
     * @param tenantId 真实租户业务ID
     * @param definitionId 全局资源ID
     * @param version 已读记录版本
     * @param state 目标状态
     * @param actorId 操作者ID
     * @param now 当前业务时间
     */
    private void changeResource(String tenantId, String definitionId, Long version,
                                String state, String actorId, String now) {
        ResourceVO initial = catalogDao.selectResource(definitionId);
        ThrowUtil.throwIfNull(initial, () -> new BusinessException("Global resource does not exist"));
        FunctionVO parent = requireFunction(initial.getFuncId());
        ResourceVO definition = catalogDao.lockResource(definitionId);
        ThrowUtil.throwIf(definition == null || !Objects.equals(initial.getFuncId(), definition.getFuncId())
                        || !Objects.equals(parent.getFuncCode(), definition.getFuncCode()),
                () -> new BusinessException("Resource definition changed"));
        TenantCapabilityVO existing = entitlementDao.lockResourceEntitlement(tenantId, definitionId);
        boolean create = checkVersion(existing, version, state);
        if ("ENABLED".equals(state)) {
            requireGrantable(definition.getResourceScope(), definition.getIsGrantable(), definition.getIsDisable());
            ThrowUtil.throwIf(!Integer.valueOf(0).equals(definition.getIsPrivileged())
                            || !Set.of("API", "BUTTON").contains(Objects.toString(definition.getResourceType(), "")),
                    () -> new BusinessException("Sensitive or field resources require a dedicated authorization workflow"));
            requireParentChain(tenantId, parent.getFuncId(), null, now);
        } else {
            ThrowUtil.throwIf(Integer.valueOf(1).equals(definition.getIsRequired()),
                    () -> new BusinessException("Required resources cannot be disabled or revoked"));
        }

        int changed = create
                ? entitlementDao.insertManualResource(UniqueIdFacade.generateUuid(), tenantId, definitionId, actorId, now)
                : entitlementDao.updateResourceEntitlement(tenantId, definitionId, version, state, actorId, now);
        requireChanged(changed);
    }

    /**
     * 沿父链验证定义可授予且授权当前有效。循环、缺失或过期均拒绝。
     * @param tenantId 真实租户业务ID
     * @param parentId 起始父功能ID
     * @param currentId 本次修改的功能ID
     * @param now 当前业务时间
     */
    private void requireParentChain(String tenantId, String parentId, String currentId, String now) {
        Set<String> visited = new HashSet<>();
        if (currentId != null) {
            visited.add(currentId);
        }

        while (StringUtil.isNotBlank(parentId)) {
            ThrowUtil.throwIf(!visited.add(parentId),
                    () -> new BusinessException("Function hierarchy contains a cycle"));
            FunctionVO parent = requireFunction(parentId);
            requireGrantable(parent.getFuncScope(), parent.getIsGrantable(), parent.getIsDisable());
            ThrowUtil.throwIf(entitlementDao.countEnabledFunction(tenantId, parentId, now) != 1,
                    () -> new BusinessException("Parent function must be enabled first"));
            parentId = parent.getParentFuncId();
        }
    }

    /**
     * 校验首次或历史记录的乐观锁前提。
     * @param existing 已锁定记录
     * @param version 请求版本
     * @param state 目标状态
     * @return 首次开通返回true
     */
    private boolean checkVersion(TenantCapabilityVO existing, Long version, String state) {
        if (existing == null) {
            ThrowUtil.throwIf(version != null || !"ENABLED".equals(state),
                    () -> new BusinessException("Capability does not exist; explicitly enable it first"));
            return true;
        }

        ThrowUtil.throwIf(version == null || !Objects.equals(version, existing.getVersion())
                        || !Integer.valueOf(0).equals(existing.getEntitlementDeleted()),
                () -> new BusinessException("Capability changed, refresh and retry"));
        ThrowUtil.throwIf(Objects.equals(existing.getState(), state),
                () -> new BusinessException("Capability is already in the requested state"));
        return false;
    }

    private FunctionVO requireFunction(String id) {
        ThrowUtil.throwIf(StringUtil.isBlank(id), () -> new BusinessException("Function ID is required"));
        FunctionVO definition = catalogDao.lockFunction(id);
        ThrowUtil.throwIfNull(definition, () -> new BusinessException("Global function does not exist"));
        return definition;
    }

    private void requireGrantable(String scope, Integer grantable, Integer disabled) {
        ThrowUtil.throwIf(!("TENANT".equals(scope) || "SHARED".equals(scope))
                        || !Integer.valueOf(1).equals(grantable) || !Integer.valueOf(0).equals(disabled),
                () -> new BusinessException("Definition cannot be granted to tenants"));
    }

    private boolean isResource(String kind) {
        ThrowUtil.throwIf(!"FUNCTION".equals(kind) && !"RESOURCE".equals(kind),
                () -> new BusinessException("Invalid capability kind"));
        return "RESOURCE".equals(kind);
    }

    private void requireChanged(int changed) {
        ThrowUtil.throwIf(changed != 1,
                () -> new BusinessException("Capability changed, refresh and retry"));
    }
}
