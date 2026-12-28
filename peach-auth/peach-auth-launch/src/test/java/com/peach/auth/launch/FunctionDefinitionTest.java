package com.peach.auth.launch;

import com.github.pagehelper.page.PageMethod;
import com.peach.auth.dao.FunctionDao;
import com.peach.auth.dto.FunctionDTO;
import com.peach.auth.entity.FunctionDO;
import com.peach.auth.qo.FunctionQO;
import com.peach.auth.service.impl.FunctionServiceImpl;
import com.peach.auth.service.support.AdministratorProvisioner;
import com.peach.auth.vo.FunctionVO;
import com.peach.code.CodeGenerator;
import com.peach.common.exception.BusinessException;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

/**
 * 功能定义的引用与编码保护回归测试。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 12:00
 */
@ExtendWith(MockitoExtension.class)
class FunctionDefinitionTest {

    @Mock private AdministratorProvisioner provisioner;
    @Mock private FunctionDao dao;
    @Mock private CodeGenerator codeGenerator;
    @InjectMocks private FunctionServiceImpl service;

    /**
     * 建立功能管理测试的身份上下文。
     */
    @BeforeEach void context() {
        UserContext user = new UserContext();
        user.setOrgId("org");
        user.setUserId("user");
        SecurityContextHolder.set(user);
    }

    @AfterEach
    void clear() {
        // 模拟 DAO 不经过分页拦截器，必须主动释放当前线程的分页状态。
        PageMethod.clearPage();
        SecurityContextHolder.clear();
    }

    /**
     * 验证功能编码一经创建不可修改。
     */
    @Test void rejectsChangingAnExistingCode() {
        FunctionVO existing = new FunctionVO();
        existing.setFuncId("id");
        existing.setFuncCode("ORIGINAL");
        when(dao.selectById("id")).thenReturn(existing);
        FunctionDTO change = new FunctionDTO();
        change.setFuncId("id");
        change.setFuncCode("CHANGED");
        assertThrows(BusinessException.class, () -> service.update(change));
        verify(dao, never()).updateById(any());
    }

    /**
     * 准备已存在的功能定义。
     *
     * @return 已有功能记录
     */
    private FunctionVO existing() {
        FunctionVO row = new FunctionVO();
        row.setFuncId("id");
        row.setFuncCode("CODE");
        when(dao.selectById("id")).thenReturn(row);
        return row;
    }

    @Test void rejectsMissingFunction() {
        when(dao.selectById("id")).thenReturn(null);
        assertThrows(BusinessException.class, () -> service.selectById("id"));
    }

    /**
     * 验证仍被引用的功能不能删除。
     */
    @Test void refusesDeletingReferencedFunctions() {
        FunctionVO row = existing();
        when(dao.lockByCode(row)).thenReturn(row);
        when(dao.countReferences(row)).thenReturn(1);
        assertThrows(BusinessException.class, () -> service.delById("id"));
        verify(dao, never()).delById(any());
    }

    /**
     * 验证无引用的叶子功能可删除。
     */
    @Test void deletesUnreferencedLeaf() {
        FunctionVO row = existing();
        when(dao.lockByCode(row)).thenReturn(row);
        service.delById("id");
        verify(dao).delById("id");
    }

    /**
     * 验证不能将后代指定为父功能。
     */
    @Test void refusesDescendantAsParent() {
        FunctionVO row = existing();
        FunctionVO child = new FunctionVO();
        child.setFuncCode("CHILD");
        child.setParentFuncCode("CODE");
        when(dao.lockByCode(any())).thenAnswer(call ->
                "CHILD".equals(((FunctionDO) call.getArgument(0)).getFuncCode()) ? child : row);
        FunctionDTO change = new FunctionDTO();
        change.setFuncId("id");
        change.setParentFuncCode("CHILD");
        assertThrows(BusinessException.class, () -> service.update(change));
        verify(dao, never()).updateById(any());
    }

    /**
     * 验证列表只向下传递查询筛选项。
     */
    @Test void listPassesClientFiltersOnly() {
        var query = new FunctionQO();
        query.setFuncCode("F0002");
        service.pageList(query);
        assertEquals("F0002", query.getFuncCode());
        verify(dao).selectByQO(query);
    }

    /**
     * 核验新增功能时分配标识并填充默认值。
     */
    @Test void generatesIdAndDefaultsOnCreate() {
        when(codeGenerator.next("FUNCTION")).thenReturn("F0001");
        FunctionDTO input = new FunctionDTO();
        input.setFuncCode("NEW");
        service.add(input);
        var saved = ArgumentCaptor.forClass(FunctionDO.class);
        verify(dao).insert(saved.capture());
        assertEquals(32, saved.getValue().getFuncId().length());
        assertEquals("F0001", saved.getValue().getFuncCode());
        assertEquals(0, saved.getValue().getIsDelete());
        assertEquals(1, saved.getValue().getIsAuthorize());
    }
}
