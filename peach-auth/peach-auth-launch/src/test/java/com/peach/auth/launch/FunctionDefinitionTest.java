package com.peach.auth.launch;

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

    @BeforeEach void context() {
        UserContext user = new UserContext();
        user.setOrgId("org");
        user.setUserId("user");
        SecurityContextHolder.set(user);
    }

    @AfterEach void clear() { SecurityContextHolder.clear(); }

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

    @Test void refusesDeletingReferencedFunctions() {
        FunctionVO row = existing();
        when(dao.lockByCode(row)).thenReturn(row);
        when(dao.countReferences(row)).thenReturn(1);
        assertThrows(BusinessException.class, () -> service.delById("id"));
        verify(dao, never()).delById(any());
    }

    @Test void deletesUnreferencedLeaf() {
        FunctionVO row = existing();
        when(dao.lockByCode(row)).thenReturn(row);
        service.delById("id");
        verify(dao).delById("id");
    }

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

    @Test void listPassesClientFiltersOnly() {
        var query = new FunctionQO();
        query.setFuncCode("F0002");
        service.pageList(query);
        assertEquals("F0002", query.getFuncCode());
        verify(dao).selectByQO(query);
    }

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
