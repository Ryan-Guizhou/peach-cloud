package com.peach.auth.service.impl;

import com.peach.auth.dao.FunctionDao;
import com.peach.auth.dao.ResourceDao;
import com.peach.auth.dao.RoleDao;
import com.peach.auth.dao.RoleWorkspaceDao;
import com.peach.auth.dto.RoleFunctionAuthDTO;
import com.peach.auth.dto.RoleResourceAuthDTO;
import com.peach.auth.dto.RoleWorkspaceDTO;
import com.peach.auth.dto.UserRoleAuthDTO;
import com.peach.auth.entity.AuthFunctionDO;
import com.peach.auth.entity.AuthPartyDO;
import com.peach.auth.entity.AuthResourceDO;
import com.peach.auth.entity.FunctionDO;
import com.peach.auth.entity.RoleDO;
import com.peach.auth.qo.FunctionQO;
import com.peach.auth.qo.ResourceQO;
import com.peach.auth.service.support.AdminScope;
import com.peach.auth.service.support.AuthLogSupport;
import com.peach.auth.service.support.LoginPermissionCacheRefresher;
import com.peach.auth.service.support.PermissionRefreshSupport;
import com.peach.auth.service.support.UserSensitiveFieldSupport;
import com.peach.auth.vo.AuthResourceVO;
import com.peach.auth.vo.FunctionVO;
import com.peach.auth.vo.ResourceVO;
import com.peach.auth.vo.RoleCalibrationVO;
import com.peach.auth.vo.RoleMembersVO;
import com.peach.auth.vo.RoleVO;
import com.peach.auth.vo.RoleWorkspaceVO;
import com.peach.auth.vo.UserVO;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.StringUtil;
import com.peach.common.util.ThrowUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 角色工作区：限定当前上下文，原子保存功能和资源授权，校准只返回待清理差异。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 21:00
 */
@Slf4j
@Service
@Validated
@RequiredArgsConstructor
public class RoleWorkspaceService {

    private final RoleDao roleDao;

    private final RoleWorkspaceDao dao;

    private final FunctionDao functionDao;

    private final ResourceDao resourceDao;

    private final LoginPermissionCacheRefresher refresher;

    private final AuthLogSupport audit;

    /**
     * 兼容旧功能授权入口；保留仍属于已选功能的资源，统一走工作区原子保存。
     *
     * @param input 旧功能授权命令
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void saveLegacyFunctions(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid RoleFunctionAuthDTO input) {
        RoleVO target = roleByCode(input.getOrgId(), input.getPartyCode());
        RoleWorkspaceVO current = snapshot(locked(target.getRoleId()));
        Set<String> selected = required(input.getFuncCodeList());
        RoleWorkspaceDTO command = command(current);
        command.setFuncCodes(new ArrayList<>(selected));
        command.setResourceKeys(current.getResourceGrants().stream()
                .filter(row -> selected.contains(row.getFuncCode()))
                .map(row -> key(row.getFuncCode(), row.getOpType(), row.getResourceCode())).toList());
        saveGrants(command);
    }

    /**
     * 兼容旧资源授权入口；资源定义、功能归属和事务时点与工作区一致。
     *
     * @param input 旧资源授权命令
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void saveLegacyResources(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid RoleResourceAuthDTO input) {
        RoleVO target = roleByCode(input.getOrgId(), input.getPartyCode());
        RoleWorkspaceVO current = snapshot(locked(target.getRoleId()));
        ThrowUtil.throwIfNull(input.getResourceList(),
                () -> new BusinessException("A complete resource list is required"));
        RoleWorkspaceDTO command = command(current);
        command.setResourceKeys(input.getResourceList().stream()
                .map(row -> key(row.getFuncCode(), row.getOpType(), row.getResourceCode())).toList());
        saveGrants(command);
    }

    /**
     * 仅替换目标用户在当前机构的角色，拒绝伪造机构、用户和角色。
     *
     * @param input 用户角色命令
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void saveUserRoles(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid UserRoleAuthDTO input) {
        String orgId = AdminScope.actor().getOrgId();
        ThrowUtil.throwIf(!Objects.equals(orgId, input.getOrgId()),
                () -> new BusinessException("Organization does not match the current context"));
        Set<String> codes = required(input.getRoleCodeList());
        RoleDO scope = new RoleDO();
        scope.setOrgId(orgId);
        scope.setIsDelete(0);
        // 对当前机构角色按固定顺序加锁，旧角色的移除也与角色成员维护串行。
        List<RoleVO> allRoles = roleDao.select(scope).stream()
                .sorted(Comparator.comparing(RoleVO::getRoleCode))
                .map(row -> locked(row.getRoleId())).toList();
        List<RoleVO> selected = allRoles.stream().filter(row -> codes.contains(row.getRoleCode())).toList();
        ThrowUtil.throwIf(selected.size() != codes.size(),
                () -> new BusinessException("Roles must belong to the current organization"));
        ThrowUtil.throwIfNull(dao.lockUser(orgId, input.getUserCode()),
                () -> new BusinessException("User does not exist in the current organization"));
        dao.deleteUserRoles(orgId, input.getUserCode());
        for (RoleVO target : selected) {
            AuthPartyDO row = new AuthPartyDO();
            row.setId(UniqueIdFacade.generateUuid());
            row.setOrgId(orgId);
            row.setRoleCode(target.getRoleCode());
            row.setRoleType(StringUtil.nvl(target.getRoleType(), "CUSTOM"));
            row.setPartyCode(input.getUserCode());
            row.setPartyType("USER");
            row.fillCreateTime(AdminScope.actor().getUserId());
            dao.insertMember(row);
        }
        audit.recordUserRoleGrant(orgId, input.getUserCode(), "用户角色绑定，角色数量：" + selected.size());
        afterCommit(() -> refresher.refreshUserByCode(orgId, input.getUserCode()));
    }

    /**
     * 按可信机构解析角色编码，不能以请求中的机构扩大管理范围。
     *
     * @param orgId 请求机构
     * @param code 角色编码
     * @return 当前机构角色
     */
    private RoleVO roleByCode(String orgId, String code) {
        ThrowUtil.throwIf(StringUtil.isBlank(code),
                () -> new BusinessException("Role code must not be blank"));
        ThrowUtil.throwIf(!Objects.equals(orgId, AdminScope.actor().getOrgId()),
                () -> new BusinessException("Organization does not match the current context"));
        RoleDO query = new RoleDO();
        query.setOrgId(orgId);
        query.setRoleCode(code);
        query.setIsDelete(0);
        List<RoleVO> rows = roleDao.select(query);
        ThrowUtil.throwIf(rows.isEmpty(),
                () -> new BusinessException("Role does not exist in the current organization"));
        return rows.get(0);
    }

    /**
     * 从锁定快照构造兼容命令，避免旧入口绕过修订与集合校验。
     *
     * @param current 已锁定角色快照
     * @return 工作区命令
     */
    private RoleWorkspaceDTO command(RoleWorkspaceVO current) {
        RoleWorkspaceDTO command = new RoleWorkspaceDTO();
        command.setRoleId(current.getRole().getRoleId());
        command.setRevision(current.getRevision());
        command.setFuncCodes(current.getFuncCodes());
        return command;
    }

    /**
     * 完整快照，不将界面筛选后的子集作为全量授权事实。
     */
    public RoleWorkspaceVO get(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id) {
        return snapshot(role(id));
    }

    /**
     * 读取当前范围内的角色成员及修订号，避免旧成员列表覆盖后续授权变更。
     *
     * @param id 角色 ID
     * @return 可选择用户、已绑定账号和成员修订号
     */
    public RoleMembersVO members(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id) {
        RoleVO role = role(id);
        RoleMembersVO result = new RoleMembersVO();
        List<UserVO> users = dao.users(role);
        users.forEach(UserSensitiveFieldSupport::decryptUserFields);
        result.setUsers(users);
        result.setUserCodes(dao.memberCodes(role));
        result.setRevision(memberRevision(role, result.getUserCodes()));
        return result;
    }

    /**
     * 两类授权在同一事务更新；修订号不匹配时拒绝覆盖，缓存仅在提交后刷新。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void saveGrants(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid RoleWorkspaceDTO input) {
        RoleVO role = locked(input.getRoleId());
        Set<String> functions = required(input.getFuncCodes());
        Set<String> resources = required(input.getResourceKeys());

        for (String code : functions.stream().sorted().toList()) {
            FunctionDO definition = new FunctionDO();
            definition.setFuncCode(code);
            functionDao.lockByCode(definition);
        }

        RoleWorkspaceVO current = snapshot(role);
        revision(input.getRevision(), current.getRevision());
        Map<String, FunctionVO> available = current.getFunctions().stream()
                .filter(item -> !Integer.valueOf(1).equals(item.getIsDisable()))
                .collect(Collectors.toMap(FunctionVO::getFuncCode, Function.identity(), (left, right) -> left));
        Set<String> original = new HashSet<>(current.getFuncCodes());

        for (String code : functions) {
            ThrowUtil.throwIf(!available.containsKey(code) && !original.contains(code),
                    () -> new BusinessException("Function does not exist or is disabled"));
        }

        Map<String, ResourceVO> definitions = current.getResources().stream()
                .collect(Collectors.toMap(
                        item -> key(item.getFuncCode(), item.getResourceType(), item.getResourceCode()),
                        Function.identity(),
                        (left, right) -> left));
        Map<String, AuthResourceVO> existing = current.getResourceGrants().stream()
                .collect(Collectors.toMap(
                        item -> key(item.getFuncCode(), item.getOpType(), item.getResourceCode()),
                        Function.identity(),
                        (left, right) -> left));
        List<AuthResourceDO> granted = new ArrayList<>();

        for (String resourceKey : resources) {
            ResourceVO resource = definitions.get(resourceKey);
            AuthResourceVO previous = existing.get(resourceKey);
            String funcCode = resource == null
                    ? previous == null ? null : previous.getFuncCode()
                    : resource.getFuncCode();
            ThrowUtil.throwIf(funcCode == null || !functions.contains(funcCode),
                    () -> new BusinessException("Resource must belong to a selected function"));
            ThrowUtil.throwIf(resource == null && previous == null,
                    () -> new BusinessException("Resource does not exist"));
            ThrowUtil.throwIf(resource != null && !available.containsKey(funcCode) && previous == null,
                    () -> new BusinessException("Cannot grant a resource on a disabled function"));

            AuthResourceDO row = new AuthResourceDO();
            row.setResourceId(UniqueIdFacade.generateUuid());
            row.setOrgId(role.getOrgId());
            row.setPartyCode(role.getRoleCode());
            row.setFuncCode(funcCode);
            row.setOpType(resource == null ? previous.getOpType() : resource.getResourceType());
            row.setResourceCode(resource == null ? previous.getResourceCode() : resource.getResourceCode());
            row.setResourceName(resource == null ? previous.getResourceName() : resource.getResourceName());
            row.fillCreateTime(AdminScope.actor().getUserId());
            granted.add(row);
        }

        dao.deleteResources(role);
        dao.deleteFunctions(role);

        for (String code : functions) {
            AuthFunctionDO row = new AuthFunctionDO();
            row.setId(UniqueIdFacade.generateUuid());
            row.setOrgId(role.getOrgId());
            row.setPartyCode(role.getRoleCode());
            row.setFuncCode(code);
            row.fillCreateTime(AdminScope.actor().getUserId());
            dao.insertFunction(row);
        }

        for (AuthResourceDO row : granted) {
            dao.insertResource(row);
        }

        if (role.getSkipUrl() != null
                && !role.getSkipUrl().isBlank()
                && dao.menus(role).stream().noneMatch(menu -> role.getSkipUrl().equals(menu.getMenuUrl()))) {
            dao.updateDefault(role, "");
        }

        audit.recordRoleGrant(role.getOrgId(), role.getRoleCode(),
                "角色工作区授权，功能数量：" + functions.size() + "，资源数量：" + resources.size());
        afterCommit(() -> refresher.refreshUsersByRole(role.getOrgId(), role.getRoleCode()));
    }

    /**
     * 只生成差异，不新增授权，不自动写库。
     */
    public RoleCalibrationVO calibrate(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid RoleWorkspaceDTO input) {
        RoleWorkspaceVO current = snapshot(role(input.getRoleId()));
        revision(input.getRevision(), current.getRevision());
        Set<String> chosen = required(input.getFuncCodes());
        Set<String> resources = required(input.getResourceKeys());
        Set<String> active = current.getFunctions().stream()
                .filter(item -> !Integer.valueOf(1).equals(item.getIsDisable()))
                .map(FunctionVO::getFuncCode)
                .collect(Collectors.toSet());
        Set<String> allowed = current.getResources().stream()
                .filter(item -> active.contains(item.getFuncCode()) && chosen.contains(item.getFuncCode()))
                .map(item -> key(item.getFuncCode(), item.getResourceType(), item.getResourceCode()))
                .collect(Collectors.toSet());
        RoleCalibrationVO result = new RoleCalibrationVO();
        result.setRemovedFuncCodes(chosen.stream().filter(code -> !active.contains(code)).sorted().toList());
        result.setRemovedResourceKeys(resources.stream().filter(code -> !allowed.contains(code)).sorted().toList());
        return result;
    }

    /**
     * 仅替换本角色的成员，保留用户的其他角色；修订号防止旧成员列表覆盖新变更。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void saveMembers(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid RoleWorkspaceDTO input) {
        RoleVO role = locked(input.getRoleId());
        List<String> old = dao.memberCodes(role);
        revision(input.getRevision(), memberRevision(role, old));
        Set<String> desired = required(input.getUserCodes());
        Set<String> allowed = dao.users(role).stream().map(UserVO::getUserCode).collect(Collectors.toSet());
        allowed.addAll(old);
        ThrowUtil.throwIf(!allowed.containsAll(desired),
                () -> new BusinessException("Members must belong to the current organization"));

        dao.deleteMembers(role);

        for (String code : desired) {
            AuthPartyDO row = new AuthPartyDO();
            row.setId(UniqueIdFacade.generateUuid());
            row.setOrgId(role.getOrgId());
            row.setRoleCode(role.getRoleCode());
            row.setRoleType(StringUtil.nvl(role.getRoleType(), "CUSTOM"));
            row.setPartyCode(code);
            row.fillCreateTime(AdminScope.actor().getUserId());
            dao.insertMember(row);
        }

        Set<String> affected = new HashSet<>(old);
        affected.addAll(desired);
        audit.recordRoleGrant(role.getOrgId(), role.getRoleCode(),
                "角色成员维护，用户数量：" + desired.size());
        afterCommit(() -> {
            for (String code : affected) {
                refresher.refreshUserByCode(role.getOrgId(), code);
            }
        });
    }

    /**
     * 默认菜单必须是该角色已保存授权中的可用菜单；空值恢复工作台。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void saveDefault(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid RoleWorkspaceDTO input) {
        RoleVO role = locked(input.getRoleId());
        RoleWorkspaceVO current = snapshot(role);
        revision(input.getRevision(), current.getRevision());
        String url = StringUtil.getStringValue(input.getSkipUrl());
        ThrowUtil.throwIf(!url.isBlank()
                        && (!url.startsWith("/")
                        || url.startsWith("//")
                        || current.getMenus().stream().noneMatch(menu -> url.equals(menu.getMenuUrl()))),
                () -> new BusinessException("Default menu must come from menus granted to this role"));
        dao.updateDefault(role, url);
    }

    /**
     * 按已验证范围的角色组装完整授权快照，并由稳定排序内容生成修订号。
     *
     * @param role 已验证范围的角色
     * @return 功能、资源、菜单和修订号的完整快照
     */
    private RoleWorkspaceVO snapshot(RoleVO role) {
        RoleWorkspaceVO result = new RoleWorkspaceVO();
        result.setRole(role);
        FunctionQO functions = new FunctionQO();
        ResourceQO resources = new ResourceQO();
        result.setFunctions(functionDao.selectByQO(functions));
        result.setResources(resourceDao.selectByQO(resources));
        result.setFuncCodes(dao.functions(role));
        result.setResourceGrants(dao.resources(role));
        result.setMenus(dao.menus(role));
        result.setRevision(digest(part(result.getFuncCodes().stream().sorted().map(RoleWorkspaceService::part).collect(Collectors.joining()))
                + part(result.getResourceGrants().stream()
                .map(item -> key(item.getFuncCode(), item.getOpType(), item.getResourceCode()))
                .sorted()
                .map(RoleWorkspaceService::part)
                .collect(Collectors.joining()))
                + part(role.getSkipUrl())));
        return result;
    }

    /**
     * 读取未删除且属于当前机构的角色，不可访问时统一抛业务异常。
     *
     * @param id 角色 ID
     * @return 当前操作者可访问的角色
     */
    private RoleVO role(String id) {
        RoleVO row = roleDao.selectById(id);
        var actor = AdminScope.actor();
        ThrowUtil.throwIf(row == null
                        || Integer.valueOf(1).equals(row.getIsDelete())
                        || !Objects.equals(row.getOrgId(), actor.getOrgId()),
                () -> new BusinessException("Role does not exist or is not accessible"));
        return row;
    }

    /**
     * 在当前事务中锁定允许访问的角色；不存在或范围不符时拒绝写入。
     *
     * @param id 角色 ID
     * @return 已锁定的角色
     */
    private RoleVO locked(String id) {
        RoleVO row = dao.lockRole(id, AdminScope.actor());
        ThrowUtil.throwIfNull(row,
                () -> new BusinessException("Role does not exist or is not accessible"));
        return row;
    }

    /**
     * 校验完整列表已提交并去重，保留空列表以表达显式清空授权或成员。
     *
     * @param values 本次提交的完整列表
     * @return 保持输入顺序的去重集合
     */
    private static Set<String> required(List<String> values) {
        ThrowUtil.throwIfNull(values,
                () -> new BusinessException("A complete grant or member list is required"));
        ThrowUtil.throwIf(values.stream().anyMatch(StringUtil::isBlank),
                () -> new BusinessException("Grant or member codes must not be blank"));
        return new LinkedHashSet<>(values);
    }

    private static void revision(String supplied, String actual) {
        ThrowUtil.throwIf(!Objects.equals(supplied, actual),
                () -> new BusinessException("Role grants have changed, refresh and retry"));
    }

    private static String memberRevision(RoleVO role, List<String> users) {
        return digest(part(role.getRoleId()) + users.stream().sorted().map(RoleWorkspaceService::part).collect(Collectors.joining()));
    }

    /**
     * 长度前缀身份编码，与前端一致，避免分隔符出现在资源编码时发生碰撞。
     */
    public static String key(String function, String type, String code) {
        return part(function) + part(type) + part(code);
    }

    private static String part(String value) {
        String text = StringUtil.getStringValue(value);
        return text.length() + ":" + text;
    }

    /**
     * 对已规范编码的快照生成 SHA-256 修订号；算法不可用时明确失败。
     *
     * @param value 已稳定排序及长度编码的快照
     * @return 十六进制修订号
     */
    private static String digest(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    /**
     * 事务提交后刷新权限缓存；失败向调用方传播，避免把缓存未更新报告为成功。
     *
     * @param refresh 本次授权变更对应的缓存刷新操作
     */
    private static void afterCommit(Runnable refresh) {
        PermissionRefreshSupport.afterCommit(refresh);
    }
}
