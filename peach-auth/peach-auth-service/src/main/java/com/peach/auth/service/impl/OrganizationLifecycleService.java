package com.peach.auth.service.impl;

import com.peach.auth.dao.OrganizationDao;
import com.peach.auth.dao.RoleWorkspaceDao;
import com.peach.auth.dao.TenantDao;
import com.peach.auth.dto.OrganizationChangeDTO;
import com.peach.auth.dto.TenantOrganizationModeDTO;
import com.peach.auth.service.support.AdminScope;
import com.peach.auth.service.support.AuthorizationChangeService;
import com.peach.auth.vo.OrganizationImpactVO;
import com.peach.auth.vo.OrganizationVO;
import com.peach.auth.vo.TenantVO;
import com.peach.common.exception.BusinessException;
import com.peach.common.util.DateUtil;
import com.peach.common.util.StringUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.satoken.context.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

/**
 * 树变更与模式迁移在租户锁下执行，预览修订号覆盖授权版本及完整移动子树。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 21:00
 */
@Indexed
@Service
@RequiredArgsConstructor
public class OrganizationLifecycleService {
    private final OrganizationDao organizationDao;
    private final TenantDao tenantDao;
    private final RoleWorkspaceDao workspaceDao;
    private final AuthorizationChangeService authorizationChanges;

    /** 在树锁下生成将改变范围的机构和分配数量，不返回成员资料。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public OrganizationImpactVO preview(OrganizationChangeDTO input) {
        UserContext actor = AdminScope.actor();
        TenantVO tenant = requireTenant(actor);
        requireTreeManagement(actor);
        OrganizationVO source = requireNode(tenant, input.getOrgId(), false);
        requireVersion(source, input.getVersion());
        OrganizationVO parent = requireNode(tenant, input.getParentOrgId(), true);
        List<OrganizationVO> subtree = requireMove(tenant, source, parent);
        return impact(tenant, source, parent, subtree);
    }

    /** 显式确认预览后整体移动路径，旧授权快照先阻断。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void move(OrganizationChangeDTO input) {
        UserContext actor = AdminScope.actor();
        TenantVO tenant = requireTenant(actor);
        requireTreeManagement(actor);
        OrganizationVO source = requireNode(tenant, input.getOrgId(), false);
        requireVersion(source, input.getVersion());
        OrganizationVO parent = requireNode(tenant, input.getParentOrgId(), true);
        List<OrganizationVO> subtree = requireMove(tenant, source, parent);
        OrganizationImpactVO current = impact(tenant, source, parent, subtree);
        ThrowUtil.throwIf(!input.isConfirmed() || !Objects.equals(input.getRevision(), current.getRevision()),
                () -> new BusinessException("Organization impact changed; preview and confirm again"));
        authorizationChanges.beginTenantChange(tenant.getTenantId());
        String oldPath = source.getOrgPath();
        String newPath = parent.getOrgPath() + source.getOrgId() + "/";
        int levelDelta = parent.getOrgLevel() + 1 - source.getOrgLevel();
        for (OrganizationVO row : subtree) {
            row.setOrgPath(newPath + row.getOrgPath().substring(oldPath.length()));
            row.setOrgLevel(row.getOrgLevel() + levelDelta);
            if (source.getOrgId().equals(row.getOrgId())) {
                row.setParentOrgId(parent.getOrgId());
            }
            row.fillModifyTime(actor.getUserId());
            ThrowUtil.throwIf(organizationDao.moveScoped(row) != 1,
                    () -> new BusinessException("Organization tree changed during move"));
        }
    }

    /** 停用有任何引用的节点必须先完成明确迁移，不自动停用子树或扩大记录范围。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void status(OrganizationChangeDTO input) {
        UserContext actor = AdminScope.actor();
        TenantVO tenant = requireTenant(actor);
        requireTreeManagement(actor);
        OrganizationVO row = organizationDao.selectScopedById(tenant.getTenantId(), input.getOrgId());
        ThrowUtil.throwIf(row == null || "ROOT".equals(row.getOrgType()) || "NONE".equals(tenant.getOrgMode())
                        || row.getOrgPath() == null || !row.getOrgPath().startsWith("/" + tenant.getRootOrgId() + "/"),
                () -> new BusinessException("Business organization is unavailable"));
        requireVersion(row, input.getVersion());
        ThrowUtil.throwIf(!"ENABLE".equals(input.getStatus()) && !"DISABLE".equals(input.getStatus()),
                () -> new BusinessException("Invalid organization state"));
        ThrowUtil.throwIf(Objects.equals(row.getStatus(), input.getStatus()),
                () -> new BusinessException("Organization already has requested state"));
        if ("DISABLE".equals(input.getStatus())) {
            ThrowUtil.throwIf(organizationDao.countReferences(tenant.getTenantId(), row.getOrgId()) > 0,
                    () -> new BusinessException("Organization still has members, scopes or business references"));
        } else {
            requireNode(tenant, row.getParentOrgId(), true);
        }
        authorizationChanges.beginTenantChange(tenant.getTenantId());
        row.setStatus(input.getStatus());
        row.fillModifyTime(actor.getUserId());
        ThrowUtil.throwIf(organizationDao.statusScoped(row) != 1,
                () -> new BusinessException("Organization state changed"));
    }

    /** 模式迁移不搬迁业务数据，不自动把机构角色提升为租户范围。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void changeMode(TenantOrganizationModeDTO input) {
        UserContext actor = AdminScope.actor();
        TenantVO tenant = requireTenant(actor);
        requireTreeManagement(actor);
        ThrowUtil.throwIf(!input.isConfirmed() || !Objects.equals(input.getVersion(), tenant.getVersion())
                        || !List.of("NONE", "FLAT", "TREE").contains(input.getOrgMode())
                        || Objects.equals(input.getOrgMode(), tenant.getOrgMode()),
                () -> new BusinessException("Refresh enterprise profile and confirm a different organization mode"));
        if (!"TREE".equals(input.getOrgMode())) {
            ThrowUtil.throwIf(tenantDao.countModeConflicts(tenant.getTenantId(), input.getOrgMode()) > 0,
                    () -> new BusinessException("Organization mode has incompatible nodes, memberships or role scopes"));
        }
        authorizationChanges.beginTenantChange(tenant.getTenantId());
        ThrowUtil.throwIf(tenantDao.changeOrganizationMode(tenant.getTenantId(), tenant.getVersion(), input.getOrgMode(),
                        actor.getUserId(), DateUtil.nowTime()) != 1,
                () -> new BusinessException("Enterprise organization mode changed"));
    }

    /**
     * 锁定当前主体的真实租户，非活跃租户不可执行组织生命周期操作。
     * @param actor 当前可信登录上下文
     * @return 已锁定的活跃租户
     */
    private TenantVO requireTenant(UserContext actor) {
        TenantVO tenant = tenantDao.lockByTenantId(actor.getTenantId());
        ThrowUtil.throwIf(tenant == null || !"ACTIVE".equals(tenant.getStatus()),
                () -> new BusinessException("Current tenant is unavailable"));
        return tenant;
    }

    private void requireTreeManagement(UserContext actor) {
        ThrowUtil.throwIf(workspaceDao.hasTenantOrganizationPermission(actor, "organization:update", "UPDATE") == 0,
                () -> new BusinessException("Organization structure changes require tenant-wide management permission"));
    }

    /**
     * 读取同租户有效节点并校验物化路径、层级及技术根使用限制。
     * @param tenant 已锁定的真实租户
     * @param orgId 目标机构业务ID
     * @param rootAllowed 是否允许技术根
     * @return 符合树结构约束的机构
     */
    private OrganizationVO requireNode(TenantVO tenant, String orgId, boolean rootAllowed) {
        ThrowUtil.throwIf(StringUtil.isBlank(orgId), () -> new BusinessException("Organization is required"));
        OrganizationVO node = organizationDao.selectScopedById(tenant.getTenantId(), orgId);
        ThrowUtil.throwIf(node == null || !"ENABLE".equals(node.getStatus()) || node.getOrgPath() == null
                        || !node.getOrgPath().startsWith("/" + tenant.getRootOrgId() + "/")
                        || node.getOrgLevel() == null || node.getOrgLevel() < 0 || node.getOrgLevel() > 30
                        || (!rootAllowed && ("ROOT".equals(node.getOrgType()) || "NONE".equals(tenant.getOrgMode()))),
                () -> new BusinessException("Organization is unavailable for this operation"));
        return node;
    }

    private void requireVersion(OrganizationVO row, Long version) {
        ThrowUtil.throwIf(version == null || !Objects.equals(row.getVersion(), version),
                () -> new BusinessException("Organization changed; refresh and retry"));
    }

    /**
     * 校验移动不会形成环、重复父节点或违反组织模式，并读取受影响子树。
     * @param tenant 已锁定的租户
     * @param source 待移动机构
     * @param parent 目标父机构
     * @return 本次移动涉及的子树记录
     */
    private List<OrganizationVO> requireMove(TenantVO tenant, OrganizationVO source, OrganizationVO parent) {
        ThrowUtil.throwIf(parent.getOrgPath().startsWith(source.getOrgPath())
                        || Objects.equals(parent.getOrgId(), source.getParentOrgId())
                        || ("FLAT".equals(tenant.getOrgMode()) && !Objects.equals(parent.getOrgId(), tenant.getRootOrgId())),
                () -> new BusinessException("Organization move creates a cycle or violates organization mode"));
        List<OrganizationVO> rows = organizationDao.selectSubtree(tenant.getTenantId(), source.getOrgPath());
        int delta = parent.getOrgLevel() + 1 - source.getOrgLevel();
        ThrowUtil.throwIf(rows.isEmpty() || rows.stream().anyMatch(row -> row.getOrgLevel() + delta > 30
                        || parent.getOrgPath().length() + 33 + row.getOrgPath().length() - source.getOrgPath().length() > 1024),
                () -> new BusinessException("Organization move exceeds maximum hierarchy depth"));
        return rows;
    }

    /**
     * 计算组织移动影响数量及确认凭据，绑定当前租户版本和受影响子树。
     * @param tenant 已锁定租户
     * @param source 待移动机构
     * @param parent 目标父机构
     * @param rows 受影响子树
     * @return 移动影响预览
     */
    private OrganizationImpactVO impact(TenantVO tenant, OrganizationVO source, OrganizationVO parent,
                                        List<OrganizationVO> rows) {
        OrganizationImpactVO result = new OrganizationImpactVO();
        result.setOrganizationCount(rows.size());
        result.setAssignmentCount(organizationDao.countOrganizationAssignments(tenant.getTenantId()));
        StringBuilder evidence = new StringBuilder(tenant.getTenantId()).append('|').append(tenant.getVersion())
                .append('|').append(tenant.getAuthVersion()).append('|').append(parent.getOrgId()).append('|')
                .append(parent.getVersion()).append('|').append(source.getOrgPath()).append('|').append(result.getAssignmentCount());
        for (OrganizationVO row : rows) {
            evidence.append('|').append(row.getOrgId()).append(':').append(row.getVersion()).append(':').append(row.getOrgPath());
        }
        try {
            result.setRevision(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(evidence.toString().getBytes(StandardCharsets.UTF_8))));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
        return result;
    }
}
