package com.peach.auth.launch.tenant;

import com.peach.auth.dao.OrganizationDao;
import com.peach.auth.dao.RoleWorkspaceDao;
import com.peach.auth.dao.TenantDao;
import com.peach.auth.dto.OrganizationDTO;
import com.peach.auth.entity.OrganizationDO;
import com.peach.auth.service.impl.OrganizationServiceImpl;
import com.peach.auth.service.support.AuthorizationChangeService;
import com.peach.auth.vo.OrganizationVO;
import com.peach.auth.vo.TenantVO;
import com.peach.common.exception.BusinessException;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 验证机构管理仅在可信租户及明确组织授权范围内执行，保护技术根和组织模式约束。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 16:23
 */
class OrganizationScopeTest {

    /** 用于构建真实技术根路径的测试机构ID。 */
    private static final String ROOT_ID = "a".repeat(32);
    /** 用于构建当前业务机构路径的测试机构ID。 */
    private static final String CHILD_ID = "b".repeat(32);

    private final OrganizationDao organizationDao = mock(OrganizationDao.class);
    private final TenantDao tenantDao = mock(TenantDao.class);
    private final RoleWorkspaceDao workspaceDao = mock(RoleWorkspaceDao.class);
    private final OrganizationServiceImpl service = new OrganizationServiceImpl(
            mock(AuthorizationChangeService.class), organizationDao, tenantDao, workspaceDao);

    private TenantVO tenant;
    private UserContext actor;

    /**
     * 建立当前可信租户、业务机构和操作者，以及相应依赖的测试环境。
     */
    @BeforeEach
    void setUp() {
        actor = new UserContext();
        actor.setAuthDomain("TENANT");
        actor.setUserId("actor");
        actor.setTenantId("tenant");
        actor.setOrgId(CHILD_ID);
        SecurityContextHolder.set(actor);
        tenant = new TenantVO();
        tenant.setTenantId("tenant");
        tenant.setRootOrgId(ROOT_ID);
        tenant.setStatus("ACTIVE");
        tenant.setOrgMode("FLAT");
        when(tenantDao.lockByTenantId("tenant")).thenReturn(tenant);
        when(tenantDao.selectByTenantId("tenant")).thenReturn(tenant);
        when(workspaceDao.hasPermission(eq(actor), anyString())).thenReturn(1);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clear();
    }

    @Test
    void buttonPermissionDoesNotImplyTenantWideCreation() {
        assertThrows(BusinessException.class, () -> service.add(input()));
        verify(organizationDao, never()).insert(any());
    }

    /**
     * 验证新增机构使用服务端可信租户及技术根路径，而非请求伪造的归属。
     */
    @Test
    void createsChildUnderTechnicalRootUsingServerTenantAndPath() {
        allowCreation();
        when(organizationDao.selectScopedById("tenant", ROOT_ID)).thenReturn(root());
        service.add(input());
        ArgumentCaptor<OrganizationDO> saved = ArgumentCaptor.forClass(OrganizationDO.class);
        verify(organizationDao).insert(saved.capture());
        OrganizationDO row = saved.getValue();
        assertEquals("tenant", row.getTenantId());
        assertEquals(ROOT_ID, row.getParentOrgId());
        assertEquals("/" + ROOT_ID + "/" + row.getOrgId() + "/", row.getOrgPath());
        assertEquals(1, row.getOrgLevel());
    }

    /**
     * 验证拒绝其他租户机构及 FLAT 模式的多层子机构。
     */
    @Test
    void deniesForeignTenantAndNestedFlatOrganization() {
        allowCreation();
        OrganizationDTO foreign = input();
        foreign.setTenantId("other");
        assertThrows(BusinessException.class, () -> service.add(foreign));
        OrganizationVO child = root();
        child.setOrgId(CHILD_ID);
        child.setParentOrgId(ROOT_ID);
        child.setOrgType("DEPARTMENT");
        child.setOrgLevel(1);
        child.setOrgPath("/" + ROOT_ID + "/" + CHILD_ID + "/");
        when(organizationDao.selectScopedById("tenant", CHILD_ID)).thenReturn(child);
        OrganizationDTO nested = input();
        nested.setParentOrgId(CHILD_ID);
        assertThrows(BusinessException.class, () -> service.add(nested));
        verify(organizationDao, never()).insert(any());
    }

    /**
     * 验证技术根不可编辑，缺少明确授权路径时不可读取其他机构。
     */
    @Test
    void rootCannotBeEditedAndOtherOrganizationCannotBeViewedWithoutExplicitScope() {
        when(workspaceDao.hasTenantOrganizationPermission(actor, "organization:update", "UPDATE")).thenReturn(1);
        when(organizationDao.selectScopedById("tenant", ROOT_ID)).thenReturn(root());
        OrganizationDTO edit = input();
        edit.setOrgId(ROOT_ID);
        edit.setVersion(0L);
        assertThrows(BusinessException.class, () -> service.update(edit));
        assertThrows(BusinessException.class, () -> service.selectById("foreign"));
        verify(organizationDao, never()).updateScopedDetails(any());
        verify(organizationDao, never()).selectScopedById(anyString(), eq("foreign"));
    }

    private void allowCreation() {
        when(workspaceDao.hasTenantOrganizationPermission(actor, "organization:add", "ADD")).thenReturn(1);
    }

    /**
     * 构造不包含客户端指定租户归属的机构新增命令。
     * @return 用于新增的机构命令
     */
    private OrganizationDTO input() {
        OrganizationDTO input = new OrganizationDTO();
        input.setOrgCode("DEPT");
        input.setOrgName("Department");
        return input;
    }

    /**
     * 构造带真实根ID和根节点类型的技术根投影。
     * @return 测试用技术根投影
     */
    private OrganizationVO root() {
        OrganizationVO root = new OrganizationVO();
        root.setOrgId(ROOT_ID);
        root.setOrgType("ROOT");
        root.setOrgLevel(0);
        root.setOrgPath("/" + ROOT_ID + "/");
        root.setStatus("ENABLE");
        root.setTenantId("tenant");
        root.setVersion(0L);
        return root;
    }
}
