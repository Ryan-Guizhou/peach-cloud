package com.peach.auth.service.impl;

import com.peach.auth.dao.RoleWorkspaceDao;
import com.peach.auth.dao.TenantDao;
import com.peach.auth.dto.TenantProfileDTO;
import com.peach.auth.service.support.AdminScope;
import com.peach.auth.service.support.AuthorizationChangeService;
import com.peach.auth.vo.TenantVO;
import com.peach.common.exception.BusinessException;
import com.peach.common.util.DateUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.satoken.context.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.util.Objects;

/**
 * 企业资料入口只面向当前真实租户，禁止使用平台会话代客户修改资料。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 21:00
 */
@Indexed
@Service
@RequiredArgsConstructor
public class TenantProfileService {
    private final TenantDao tenantDao;
    private final RoleWorkspaceDao workspaceDao;
    private final TenantInitializationService initializationService;
    private final AuthorizationChangeService authorizationChanges;

    /** 返回当前企业基本信息，联系人存储值由模型排除序列化。 */
    public TenantVO get() {
        UserContext actor = AdminScope.actor();
        requirePermission(actor, "tenantProfile:view");
        TenantVO tenant = tenantDao.selectByTenantId(actor.getTenantId());
        ThrowUtil.throwIf(tenant == null || !"ACTIVE".equals(tenant.getStatus()),
                () -> new BusinessException("Current enterprise is unavailable"));
        return tenant;
    }

    /** 只变更名称和说明，同步技术根；不接受任意租户ID或权限字段。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(TenantProfileDTO input) {
        UserContext actor = AdminScope.actor();
        requirePermission(actor, "tenantProfile:update");
        TenantVO tenant = tenantDao.lockByTenantId(actor.getTenantId());
        ThrowUtil.throwIf(tenant == null || !"ACTIVE".equals(tenant.getStatus())
                        || !Objects.equals(input.getVersion(), tenant.getVersion()),
                () -> new BusinessException("Enterprise profile changed; refresh and retry"));
        authorizationChanges.beginTenantChange(actor.getTenantId());
        tenant.setTenantName(input.getTenantName().trim());
        tenant.setDescription(input.getDescription());
        tenant.setModifierId(actor.getUserId());
        tenant.setModifierCode(actor.getUserCode());
        tenant.setModifyTime(DateUtil.nowTime());
        ThrowUtil.throwIf(tenantDao.updateDetails(tenant) != 1,
                () -> new BusinessException("Enterprise profile changed"));
        initializationService.renameRoot(tenant);
    }

    private void requirePermission(UserContext actor, String permission) {
        ThrowUtil.throwIf(workspaceDao.hasPermission(actor, permission) == 0,
                () -> new BusinessException("Enterprise profile permission is required"));
    }
}
