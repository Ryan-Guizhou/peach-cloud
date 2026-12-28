package com.peach.auth.launch;

import com.github.pagehelper.page.PageMethod;
import com.peach.auth.dao.*;
import com.peach.auth.dto.*;
import com.peach.auth.entity.*;
import com.peach.auth.qo.MenuQO;
import com.peach.auth.service.impl.*;
import com.peach.auth.service.support.AdministratorProvisioner;
import com.peach.auth.service.support.NavigationVersion;
import com.peach.auth.vo.*;
import com.peach.code.CodeGenerator;
import com.peach.code.CodeGeneratorException;
import com.peach.common.PeachGroup;
import com.peach.common.exception.BusinessException;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.ParameterMapping;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.*;
import org.mockito.*;

import jakarta.validation.Validation;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 四类业务编码生成、不可变性和菜单访问边界回归。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/23 22:00
 */
class BusinessCodeTest {

    @Mock private AdministratorProvisioner provisioner;
    @Mock MenuDao menus;
    @Mock FunctionDao functions;
    @Mock RoleDao roles;
    @Mock RoleWorkspaceDao workspace;
    @Mock CodeGenerator generator;
    @Mock NavigationVersion navigationVersion;
    @InjectMocks MenuServiceImpl menuService;
    @InjectMocks FunctionServiceImpl functionService;
    @InjectMocks RoleServiceImpl roleService;
    AutoCloseable mocks;

    /**
     * 准备业务编码测试的登录上下文与依赖。
     */
    @BeforeEach void setup() {
        mocks = MockitoAnnotations.openMocks(this);
        var actor = new UserContext();
        actor.setOrgId("org");
        actor.setUserId("actor");
        SecurityContextHolder.set(actor);
        when(generator.next("MENU")).thenReturn("M0001");
        when(generator.next("FUNCTION")).thenReturn("F0001");
        when(generator.next("ROLE")).thenReturn("RL0001");
    }

    /**
     * 模拟查询不触发 MyBatis 的分页清理，避免后续加锁查询被追加分页子句。
     */
    @AfterEach
    void cleanup() throws Exception {
        PageMethod.clearPage();
        SecurityContextHolder.clear();
        mocks.close();
    }

    /**
     * 验证编号与标识来自服务端可信上下文。
     */
    @Test void createsServerCodesAndIdsUsingTrustedContext() {
        var menu = new MenuDTO(); menu.setMenuCode("client"); menu.setMenuId("client-id");
        menuService.add(menu);
        verify(menus).insert(argThat((MenuDO row) -> "M0001".equals(row.getMenuCode())
                && row.getMenuId().length() == 32
                && !"client-id".equals(row.getMenuId())
                && Integer.valueOf(1).equals(row.getIsLeaf())));
        var function = new FunctionDTO(); function.setFuncCode("client"); function.setFuncId("client-id");
        functionService.add(function);
        verify(functions).insert(argThat((FunctionDO row) -> "F0001".equals(row.getFuncCode())
                && row.getFuncId().length() == 32));
        var role = new RoleDTO(); role.setRoleCode("client"); role.setOrgId("other");
        roleService.add(role);
        verify(roles).insert(argThat((RoleDO row) -> "RL0001".equals(row.getRoleCode())
                && row.getRoleId().length() == 32
                && "org".equals(row.getOrgId())));
    }

    /**
     * 验证已删除菜单不可读写或重复删除。
     */
    @Test void menuCannotReadUpdateOrDeleteADeletedMenu() {
        var deleted = new MenuVO(); deleted.setIsDelete(1);
        when(menus.selectById("gone")).thenReturn(deleted);
        assertThrows(BusinessException.class, () -> menuService.selectById("gone"));
        assertThrows(BusinessException.class, () -> menuService.delById("gone"));
        var input = new MenuDTO(); input.setMenuId("gone");
        assertThrows(BusinessException.class, () -> menuService.update(input));
        verify(menus, never()).delById(anyString()); verify(menus, never()).updateById(any());
    }

    /**
     * 验证菜单编码不可篡改且父级和功能归属受限。
     */
    @Test void menuPreservesCodeAndRejectsForeignParentOrFunction() {
        var existing = new MenuVO(); existing.setMenuId("id"); existing.setMenuCode("M0007"); existing.setFuncCode("F0002");
        when(menus.selectById("id")).thenReturn(existing); when(functions.count(any())).thenReturn(1);
        var update = new MenuDTO(); update.setMenuId("id"); menuService.update(update);
        verify(menus).updateById(argThat((MenuDO row) -> "M0007".equals(row.getMenuCode()) && "F0002".equals(row.getFuncCode())));
        update.setMenuCode("changed"); assertThrows(BusinessException.class, () -> menuService.update(update));
        var create = new MenuDTO(); create.setParentMenuId("foreign");
        assertThrows(BusinessException.class, () -> menuService.add(create));
        create.setParentMenuId(null); create.setFuncCode("missing"); when(functions.count(any())).thenReturn(0);
        assertThrows(BusinessException.class, () -> menuService.add(create));
        verify(menus, never()).insert(any());
    }

    /**
     * 验证菜单查询仅透传允许的筛选项。
     */
    @Test void menuQueryPassesOnlyClientFiltersToDao() {
        var query = new MenuQO(); query.setMenuCode("MENU_A");
        menuService.pageList(query);
        verify(menus).selectByQO(argThat(q -> "MENU_A".equals(q.getMenuCode())));
    }

    /**
     * 验证新增时无需提交服务端生成的标识。
     */
    @Test void insertValidationDoesNotRequireServerGeneratedCodesOrMenuId() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            for (Object dto : new Object[]{new MenuDTO(),new FunctionDTO(),new RoleDTO(),new RouterDTO()}) {
                assertTrue(validator.validate(dto, PeachGroup.InsertGroup.class).stream().noneMatch(v -> v.getPropertyPath().toString().matches("menuId|menuCode|funcCode|roleCode|routerCode")));
            }
        }
    }

    /**
     * 验证角色更新可省略原编码且不可改码。
     */
    @Test void roleUpdatePreservesOmittedCodeAndRejectsChanges() {
        var existing = new RoleVO(); existing.setRoleId("role"); existing.setRoleCode("RL0009"); existing.setOrgId("org");
        when(workspace.lockRole(eq("role"), any())).thenReturn(existing);
        var input = new RoleDTO(); input.setRoleId("role"); roleService.update(input);
        verify(roles).updateById(argThat((RoleDO row) -> "RL0009".equals(row.getRoleCode())));
        input.setRoleCode("changed"); assertThrows(BusinessException.class, () -> roleService.update(input));
        verifyNoInteractions(generator);
    }

    /**
     * 验证流水号耗尽时不写入业务行。
     */
    @Test void exhaustedSequencesDoNotInsertBusinessRows() {
        when(generator.next("MENU")).thenThrow(new CodeGeneratorException("Exhausted"));
        when(generator.next("FUNCTION")).thenThrow(new CodeGeneratorException("Exhausted"));
        when(generator.next("ROLE")).thenThrow(new CodeGeneratorException("Exhausted"));
        assertThrows(CodeGeneratorException.class, () -> menuService.add(new MenuDTO()));
        assertThrows(CodeGeneratorException.class, () -> functionService.add(new FunctionDTO()));
        assertThrows(CodeGeneratorException.class, () -> roleService.add(new RoleDTO()));
        verify(menus, never()).insert(any()); verify(functions, never()).insert(any()); verify(roles, never()).insert(any());
    }

    /**
     * 核验菜单映射只保留客户端筛选条件。
     */
    @Test void menuMapperKeepsOnlyClientFilters() throws Exception {
        var configuration = new Configuration();
        String resource = "com/peach/auth/dao/MenuDao.xml";
        try (var stream = getClass().getClassLoader().getResourceAsStream(resource)) {
            new XMLMapperBuilder(stream, configuration, resource, configuration.getSqlFragments()).parse();
        }
        var query = new MenuQO(); query.setMenuCode("MENU_A");
        var sql = configuration.getMappedStatement(MenuDao.class.getName()+".selectByQO").getBoundSql(query);
        var properties = sql.getParameterMappings().stream().map(ParameterMapping::getProperty).toList();
        assertTrue(properties.contains("menuCode"));
        assertEquals(List.of("menuCode"), properties);
        var inserted = configuration.getMappedStatement(MenuDao.class.getName()+".insert").getBoundSql(new MenuDO());
        assertEquals(
                List.of("menuId", "menuName", "menuCode", "isLeaf", "menuUrl", "menuParam", "parentMenuId",
                        "menuLevel", "sortNo", "collapseIcon", "expandIcon", "menuSeq", "openMode", "subcount",
                        "funcCode", "isDelete", "isDisable", "isShow", "sfBlank", "menuIcon", "createdTime",
                        "creatorId", "modifyTime", "modifierId"),
                inserted.getParameterMappings().stream().map(ParameterMapping::getProperty).toList());
    }

    /**
     * 验证非法父功能不会消耗编码序列。
     */
    @Test void invalidFunctionParentDoesNotConsumeASequence() {
        var input = new FunctionDTO(); input.setFuncCode("client"); input.setParentFuncCode("missing");
        assertThrows(BusinessException.class, () -> functionService.add(input));
        verifyNoInteractions(generator); verify(functions, never()).insert(any());
    }
}
