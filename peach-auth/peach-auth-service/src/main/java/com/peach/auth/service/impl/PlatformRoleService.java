package com.peach.auth.service.impl;

import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.auth.dao.PlatformMemberDao;
import com.peach.auth.dao.PlatformRoleDao;
import com.peach.auth.dao.RoleWorkspaceDao;
import com.peach.auth.dao.UserDao;
import com.peach.auth.dto.PlatformRoleDTO;
import com.peach.auth.entity.AuthFunctionDO;
import com.peach.auth.entity.AuthResourceDO;
import com.peach.auth.vo.PlatformRoleWorkspaceVO;
import com.peach.auth.vo.ResourceVO;
import com.peach.auth.vo.RoleVO;
import com.peach.auth.service.support.SecurityAuditService;
import com.peach.code.CodeGenerator;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.common.util.ThrowUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 平台超管显式配置普通平台角色和固定治理目标，禁止普通角色修改受保护角色。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class PlatformRoleService {
    private final PlatformMemberService platform;
    private final PlatformRoleDao dao;
    private final PlatformMemberDao memberDao;
    private final RoleWorkspaceDao workspaceDao;
    private final UserDao userDao;
    private final CodeGenerator codes;
    private final SecurityAuditService audit;

    /** 查询平台角色，不读取任何租户业务数据。 */
    public PageInfo<RoleVO> pageList(int pageNum, int pageSize) {
        platform.requireSuperAdmin();
        ThrowUtil.throwIf(pageNum < 1 || pageSize < 1 || pageSize > 100,
                () -> new BusinessException("Invalid pagination"));
        return PageMethod.startPage(pageNum, pageSize).doSelectPageInfo(dao::roles);
    }

    /** 查询普通角色及可授予资源；新建时roleId可为空。 */
    public PlatformRoleWorkspaceVO selectById(String roleId) {
        platform.requireSuperAdmin();
        PlatformRoleWorkspaceVO result = new PlatformRoleWorkspaceVO();
        result.setResources(dao.availableResources());
        if (roleId != null && !roleId.isBlank()) {
            RoleVO role = dao.role(roleId);
            ThrowUtil.throwIfNull(role, () -> new BusinessException("Ordinary platform role does not exist"));
            result.setRole(role);
            result.setResourceIds(dao.resourceIds(roleId));
            result.setUserIds(dao.userIds(roleId));
            result.setTargetTenantIds(dao.targets(roleId));
        } else {
            result.setResourceIds(List.of());
            result.setUserIds(List.of());
            result.setTargetTenantIds(List.of());
        }
        return result;
    }

    /** 显式原子保存资源、平台成员分配及目标租户；空目标不代表全部租户。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void save(PlatformRoleDTO input) {
        var actor = platform.requireSuperAdminForWrite();
        ThrowUtil.throwIf(input.getUserIds().contains(actor.getUserId()),
                () -> new BusinessException("Cannot appoint yourself through ordinary platform roles"));
        ThrowUtil.throwIf(input.getResourceIds().stream().distinct().count() != input.getResourceIds().size()
                        || input.getUserIds().stream().distinct().count() != input.getUserIds().size()
                        || input.getTargetTenantIds().stream().distinct().count() != input.getTargetTenantIds().size(),
                () -> new BusinessException("Duplicate platform role references"));
        Map<String, ResourceVO> available = dao.availableResources().stream()
                .collect(Collectors.toMap(ResourceVO::getResourceId, Function.identity()));
        ThrowUtil.throwIf(!available.keySet().containsAll(input.getResourceIds()),
                () -> new BusinessException("Platform role resources are unavailable or protected"));
        for (String target : input.getTargetTenantIds()) {
            ThrowUtil.throwIf(dao.tenantExists(target) != 1,
                    () -> new BusinessException("Governance target tenant is unavailable"));
        }
        String now = DateUtil.nowTime();
        RoleVO role;
        if (input.getRoleId() == null) {
            ThrowUtil.throwIf(input.getVersion() != null,
                    () -> new BusinessException("New role cannot specify a version"));
            String id = UniqueIdFacade.generateUuid();
            ThrowUtil.throwIf(dao.insertRole(id, codes.next("PLATFORM", "ROLE"), input.getRoleName(), actor.getUserId(), now) != 1,
                    () -> new BusinessException("Platform role creation failed"));
            role = dao.role(id);
        } else {
            role = dao.role(input.getRoleId());
            ThrowUtil.throwIf(role == null || !Objects.equals(role.getVersion(), input.getVersion()),
                    () -> new BusinessException("Platform role changed, refresh and retry"));
            ThrowUtil.throwIf(dao.userIds(role.getRoleId()).contains(actor.getUserId()),
                    () -> new BusinessException("Cannot change permissions of your assigned role"));
            ThrowUtil.throwIf(dao.updateRole(role.getRoleId(), input.getVersion(), input.getRoleName(), actor.getUserId(), now) != 1,
                    () -> new BusinessException("Platform role changed, refresh and retry"));
        }
        dao.revokeFunctions(role.getRoleId(), actor.getUserId(), now);
        dao.revokeResources(role.getRoleId(), actor.getUserId(), now);
        dao.revokeAssignments(role.getRoleId(), actor.getUserId(), now);
        Set<String> functions = new HashSet<>();
        for (String resourceId : input.getResourceIds()) {
            ResourceVO resource = available.get(resourceId);
            if (functions.add(resource.getFuncId())) {
                AuthFunctionDO function = new AuthFunctionDO();
                function.setId(UniqueIdFacade.generateUuid());
                function.setRoleId(role.getRoleId());
                function.setPartyCode(role.getRoleCode());
                function.setFuncId(resource.getFuncId());
                function.setFuncCode(resource.getFuncCode());
                function.fillCreateTime(actor.getUserId());
                workspaceDao.insertFunction(function);
            }
            AuthResourceDO grant = new AuthResourceDO();
            grant.setResourceId(UniqueIdFacade.generateUuid());
            grant.setRoleId(role.getRoleId());
            grant.setPartyCode(role.getRoleCode());
            grant.setFuncId(resource.getFuncId());
            grant.setDefinitionResourceId(resource.getResourceId());
            grant.setFuncCode(resource.getFuncCode());
            grant.setOpType(resource.getResourceType());
            grant.setResourceCode(resource.getResourceCode());
            grant.setResourceName(resource.getResourceName());
            grant.fillCreateTime(actor.getUserId());
            workspaceDao.insertResource(grant);
        }
        for (String userId : input.getUserIds()) {
            var account = userDao.selectById(userId);
            ThrowUtil.throwIf(account == null || !Set.of("ENABLE", "1").contains(Objects.toString(account.getStatus(), ""))
                            || Integer.valueOf(1).equals(account.getIsDelete()),
                    () -> new BusinessException("Recipient global account is unavailable"));
            var member = memberDao.lockMember(userId);
            if (member == null) {
                ThrowUtil.throwIf(memberDao.insertMember(UniqueIdFacade.generateUuid(), userId, actor.getUserId(), now) != 1,
                        () -> new BusinessException("Platform membership creation failed"));
            } else {
                ThrowUtil.throwIf(!"ENABLE".equals(member.getStatus()),
                        () -> new BusinessException("Restore platform membership explicitly before appointment"));
            }
            dao.assign(UniqueIdFacade.generateUuid(), role, userId, "PLATFORM", "PLATFORM", actor.getUserId(), now);
            for (String tenantId : input.getTargetTenantIds()) {
                dao.assign(UniqueIdFacade.generateUuid(), role, userId, "TENANT", tenantId, actor.getUserId(), now);
            }
        }
        audit.record("PLATFORM_ROLE_SAVE", null, role.getRoleId(), List.of(), "EXPLICIT_APPOINTMENT");
    }

    /** 删除普通角色并明确撤销全部关系；受保护超管角色不满足DAO条件。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void delete(String roleId, Long version) {
        var actor = platform.requireSuperAdminForWrite();
        RoleVO role = dao.role(roleId);
        ThrowUtil.throwIf(role == null || !Objects.equals(role.getVersion(), version)
                        || dao.userIds(roleId).contains(actor.getUserId()),
                () -> new BusinessException("Platform role is unavailable or changed"));
        dao.revokeFunctions(roleId, actor.getUserId(), DateUtil.nowTime());
        dao.revokeResources(roleId, actor.getUserId(), DateUtil.nowTime());
        dao.revokeAssignments(roleId, actor.getUserId(), DateUtil.nowTime());
        ThrowUtil.throwIf(dao.deleteRole(roleId, version) != 1,
                () -> new BusinessException("Platform role changed, refresh and retry"));
        audit.record("PLATFORM_ROLE_DELETE", null, roleId, List.of(), "EXPLICIT_REVOCATION");
    }
}
