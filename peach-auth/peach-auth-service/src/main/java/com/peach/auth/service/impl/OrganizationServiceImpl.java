package com.peach.auth.service.impl;

import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.auth.service.support.AuthorizationChangeService;
import com.peach.auth.dao.OrganizationDao;
import com.peach.auth.dao.RoleWorkspaceDao;
import com.peach.auth.dao.TenantDao;
import com.peach.auth.dto.OrganizationDTO;
import com.peach.auth.entity.OrganizationDO;
import com.peach.auth.qo.OrganizationQO;
import com.peach.auth.service.IOrganizationService;
import com.peach.auth.service.support.AdminScope;
import com.peach.auth.vo.OrganizationVO;
import com.peach.auth.vo.TenantVO;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.StringUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.satoken.context.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 组织机构维护：租户来源固定为可信会话，技术根和路径由服务端管理。
 * 普通旧机构角色仅可访问本机构，不根据组织树或按钮权限自动扩大记录范围。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/8 14:10
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class OrganizationServiceImpl implements IOrganizationService {

    private final AuthorizationChangeService authorizationChanges;

    /** 1024字符物化路径最多容纳根及30级业务节点。 */
    private static final int MAX_LEVEL = 30;

    private final OrganizationDao organizationDao;

    private final TenantDao tenantDao;

    private final RoleWorkspaceDao workspaceDao;

    @Override
    public PageInfo<OrganizationVO> pageList(OrganizationQO query) {
        UserContext actor = AdminScope.actor();
        permission(actor, "organization:view");
        TenantVO tenant = tenantDao.selectByTenantId(actor.getTenantId());
        requireActiveTenant(tenant);
        query.setTenantId(actor.getTenantId());
        query.setIsDelete(0);
        boolean all = tenantWide(actor, "organization:view", "VIEW");
        if (!all) {
            query.setOrgId(actor.getOrgId());
        }

        if ("NONE".equals(tenant.getOrgMode())) {
            return new PageInfo<>(List.of());
        }

        PageInfo<OrganizationVO> result = PageMethod.startPage(query.getPageNum(), query.getPageSize())
                .doSelectPageInfo(() -> organizationDao.selectByQO(query));
        boolean add = tenantWide(actor, "organization:add", "ADD");
        boolean update = workspaceDao.hasPermission(actor, "organization:update") > 0;
        boolean updateAll = tenantWide(actor, "organization:update", "UPDATE");
        boolean delete = tenantWide(actor, "organization:delete", "DELETE");

        for (OrganizationVO row : result.getList()) {
            decorate(row, tenant, actor, add, update, updateAll, delete);
        }

        return result;
    }

    @Override
    public OrganizationVO selectById(String id) {
        UserContext actor = AdminScope.actor();
        permission(actor, "organization:view");
        TenantVO tenant = tenantDao.selectByTenantId(actor.getTenantId());
        requireActiveTenant(tenant);
        OrganizationVO row = scoped(actor, id, tenantWide(actor, "organization:view", "VIEW"));
        ThrowUtil.throwIf("NONE".equals(tenant.getOrgMode()),
                () -> new BusinessException("Organization directory is not enabled"));
        decorate(row, tenant, actor, tenantWide(actor, "organization:add", "ADD"),
                workspaceDao.hasPermission(actor, "organization:update") > 0,
                tenantWide(actor, "organization:update", "UPDATE"), tenantWide(actor, "organization:delete", "DELETE"));
        return row;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void add(OrganizationDTO input) {
        UserContext actor = AdminScope.actor();
        TenantVO tenant = tenantDao.lockByTenantId(actor.getTenantId());
        requireActiveTenant(tenant);
        permission(actor, "organization:add");
        ThrowUtil.throwIf(!tenantWide(actor, "organization:add", "ADD"),
                () -> new BusinessException("Organization creation requires explicit tenant-wide authorization"));
        ThrowUtil.throwIf("NONE".equals(tenant.getOrgMode()) || StringUtil.isBlank(tenant.getRootOrgId()),
                () -> new BusinessException("Organization hierarchy is not initialized"));
        ThrowUtil.throwIf(StringUtil.isNotBlank(input.getTenantId()) && !actor.getTenantId().equals(input.getTenantId()),
                () -> new BusinessException("Organization tenant does not match the current tenant"));
        ThrowUtil.throwIf(StringUtil.isBlank(input.getOrgCode()) || "__ROOT__".equalsIgnoreCase(input.getOrgCode().trim())
                        || StringUtil.isBlank(input.getOrgName()),
                () -> new BusinessException("Organization code and name must be valid"));
        ThrowUtil.throwIf(input.getStatus() != null && !"ENABLE".equals(input.getStatus()),
                () -> new BusinessException("New organization must be enabled"));

        String parentId = StringUtil.isBlank(input.getParentOrgId()) ? tenant.getRootOrgId() : input.getParentOrgId();
        OrganizationVO parent = scoped(actor, parentId, true);
        ThrowUtil.throwIf(!"ENABLE".equals(parent.getStatus()) || !validPath(parent, tenant.getRootOrgId())
                        || parent.getOrgLevel() >= MAX_LEVEL
                        || ("FLAT".equals(tenant.getOrgMode()) && !tenant.getRootOrgId().equals(parentId))
                        || !("FLAT".equals(tenant.getOrgMode()) || "TREE".equals(tenant.getOrgMode())),
                () -> new BusinessException("Parent organization is not valid for the current organization mode"));

        OrganizationDO row = new OrganizationDO();
        row.setOrgId(UniqueIdFacade.generateUuid());
        row.setTenantId(actor.getTenantId());
        row.setOrgCode(input.getOrgCode().trim());
        row.setOrgName(input.getOrgName().trim());
        row.setParentOrgId(parent.getOrgId());
        row.setOrgType("DEPARTMENT");
        row.setOrgPath(parent.getOrgPath() + row.getOrgId() + "/");
        row.setOrgLevel(parent.getOrgLevel() + 1);
        row.setStatus("ENABLE");
        row.setIsDelete(0);
        row.setSortNum(input.getSortNum() == null ? 0 : input.getSortNum());
        row.setVersion(0L);
        row.fillCreateTime(actor.getUserId());

        try {
            authorizationChanges.beginTenantChange(actor.getTenantId());
            organizationDao.insert(row);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException("Organization code already exists in the current tenant");
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void delById(String id) {
        UserContext actor = AdminScope.actor();
        TenantVO tenant = tenantDao.lockByTenantId(actor.getTenantId());
        requireActiveTenant(tenant);
        permission(actor, "organization:delete");
        ThrowUtil.throwIf(!tenantWide(actor, "organization:delete", "DELETE"),
                () -> new BusinessException("Organization deletion requires explicit tenant-wide authorization"));
        OrganizationVO row = scoped(actor, id, true);
        protectBusinessNode(row, tenant);
        ThrowUtil.throwIf(Objects.equals(actor.getOrgId(), id) || organizationDao.countReferences(actor.getTenantId(), id) > 0,
                () -> new BusinessException("Organization is still referenced by members, roles, child organizations or business data"));
        authorizationChanges.beginTenantChange(actor.getTenantId());
        row.fillModifyTime(actor.getUserId());
        ThrowUtil.throwIf(organizationDao.deleteScoped(row) != 1,
                () -> new BusinessException("Organization has changed, refresh and retry"));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(OrganizationDTO input) {
        UserContext actor = AdminScope.actor();
        TenantVO tenant = tenantDao.lockByTenantId(actor.getTenantId());
        requireActiveTenant(tenant);
        permission(actor, "organization:update");
        OrganizationVO row = scoped(actor, input.getOrgId(), tenantWide(actor, "organization:update", "UPDATE"));
        protectBusinessNode(row, tenant);
        ThrowUtil.throwIf(input.getVersion() == null || !Objects.equals(input.getVersion(), row.getVersion()),
                () -> new BusinessException("Organization has changed, refresh and retry"));
        ThrowUtil.throwIf((StringUtil.isNotBlank(input.getTenantId()) && !actor.getTenantId().equals(input.getTenantId()))
                        || (input.getOrgCode() != null && !Objects.equals(input.getOrgCode(), row.getOrgCode()))
                        || (input.getParentOrgId() != null && !Objects.equals(input.getParentOrgId(), row.getParentOrgId()))
                        || (input.getStatus() != null && !Objects.equals(input.getStatus(), row.getStatus()))
                        || (input.getIsDelete() != null && !Integer.valueOf(0).equals(input.getIsDelete())),
                () -> new BusinessException("Use dedicated workflows for organization code, hierarchy, status and deletion changes"));

        if (input.getOrgName() != null) {
            ThrowUtil.throwIf(StringUtil.isBlank(input.getOrgName()),
                    () -> new BusinessException("Organization name must not be blank"));
            row.setOrgName(input.getOrgName().trim());
        }

        if (input.getSortNum() != null) {
            row.setSortNum(input.getSortNum());
        }

        row.fillModifyTime(actor.getUserId());
        ThrowUtil.throwIf(organizationDao.updateScopedDetails(row) != 1,
                () -> new BusinessException("Organization has changed, refresh and retry"));
    }

    /**
     * 根据当前授权和目标节点生成展示能力，实际写入仍由服务端重新验证。
     * @param row 当前可见节点
     * @param tenant 当前租户
     * @param actor 可信操作者
     * @param add 租户级新增许可
     * @param update 基础修改许可
     * @param updateAll 租户级修改许可
     * @param delete 租户级删除许可
     */
    private void decorate(OrganizationVO row, TenantVO tenant, UserContext actor, boolean add, boolean update,
                          boolean updateAll, boolean delete) {
        boolean valid = validPath(row, tenant.getRootOrgId());
        boolean root = tenant.getRootOrgId() != null && tenant.getRootOrgId().equals(row.getOrgId());
        row.setOrgMode(tenant.getOrgMode());
        row.setCanCreateChild(add && valid && "ENABLE".equals(row.getStatus()) && row.getOrgLevel() < MAX_LEVEL
                && ("TREE".equals(tenant.getOrgMode()) || ("FLAT".equals(tenant.getOrgMode()) && root)));
        row.setCanUpdate(valid && !root && update && (updateAll || Objects.equals(actor.getOrgId(), row.getOrgId())));
        row.setCanDelete(valid && !root && delete && !Objects.equals(actor.getOrgId(), row.getOrgId()));
    }

    /**
     * 验证完整路径、根和当前节点匹配，拒绝尚未迁移或路径不一致的历史记录。
     * @param row 待验证机构
     * @param rootId 租户唯一技术根
     * @return 路径符合已初始化层级契约时为 true
     */
    private boolean validPath(OrganizationVO row, String rootId) {
        String path = row.getOrgPath();
        Integer level = row.getOrgLevel();
        if (StringUtil.isBlank(rootId) || StringUtil.isBlank(path) || level == null
                || level < 0 || level > MAX_LEVEL || path.length() > 1024
                || !path.matches("(/[0-9a-fA-F]{32})+/") || !path.startsWith("/" + rootId + "/")
                || !path.endsWith("/" + row.getOrgId() + "/")) {
            return false;
        }

        if (path.length() != (level + 1) * 33 + 1) {
            return false;
        }

        if (level == 0) {
            return "ROOT".equals(row.getOrgType()) && rootId.equals(row.getOrgId())
                    && StringUtil.isBlank(row.getParentOrgId());
        }

        return !"ROOT".equals(row.getOrgType()) && StringUtil.isNotBlank(row.getParentOrgId())
                && path.endsWith("/" + row.getParentOrgId() + "/" + row.getOrgId() + "/");
    }

    /**
     * 在数据库查询中固定当前租户，并且只有明确租户级授权才能访问本机构以外的记录。
     * @param actor 可信操作者
     * @param id 目标机构业务ID
     * @param tenantWide 是否具备当前操作的租户级路径
     * @return 可访问且未删除的机构
     */
    private OrganizationVO scoped(UserContext actor, String id, boolean tenantWide) {
        ThrowUtil.throwIf(StringUtil.isBlank(id) || (!tenantWide && !actor.getOrgId().equals(id)),
                () -> new BusinessException("Organization does not exist or is not accessible"));
        OrganizationVO row = organizationDao.selectScopedById(actor.getTenantId(), id);
        ThrowUtil.throwIfNull(row,
                () -> new BusinessException("Organization does not exist or is not accessible"));
        return row;
    }

    /**
     * 保护技术根及尚未完成路径迁移的机构，NONE 模式下禁止业务机构写入。
     * @param row 待调整机构
     * @param tenant 机构所属真实租户
     */
    private void protectBusinessNode(OrganizationVO row, TenantVO tenant) {
        ThrowUtil.throwIf("ROOT".equals(row.getOrgType()) || Objects.equals(row.getOrgId(), tenant.getRootOrgId())
                        || !validPath(row, tenant.getRootOrgId()) || "NONE".equals(tenant.getOrgMode()),
                () -> new BusinessException("Technical root and unmigrated organization records cannot be changed"));
    }

    private void requireActiveTenant(TenantVO tenant) {
        ThrowUtil.throwIf(tenant == null || !"ACTIVE".equals(tenant.getStatus()),
                () -> new BusinessException("Current tenant is unavailable"));
    }

    private void permission(UserContext actor, String code) {
        ThrowUtil.throwIf(workspaceDao.hasPermission(actor, code) == 0,
                () -> new BusinessException("No permission to maintain organization"));
    }

    private boolean tenantWide(UserContext actor, String code, String operation) {
        return workspaceDao.hasTenantOrganizationPermission(actor, code, operation) > 0;
    }
}
