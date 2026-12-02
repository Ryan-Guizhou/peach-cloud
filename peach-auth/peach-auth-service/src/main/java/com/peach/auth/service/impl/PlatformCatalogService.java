package com.peach.auth.service.impl;

import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.auth.dao.PlatformCatalogDao;
import com.peach.auth.dto.PlatformFunctionDTO;
import com.peach.auth.dto.PlatformResourceDTO;
import com.peach.auth.entity.FunctionDO;
import com.peach.auth.entity.ResourceDO;
import com.peach.auth.qo.PlatformCatalogQO;
import com.peach.auth.vo.FunctionVO;
import com.peach.auth.vo.ResourceVO;
import com.peach.common.constant.PlatformEndpointPolicy;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.StringUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.satoken.context.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * 平台全局功能资源目录。定义与租户实际开通权限分离；
 * 已有关联引用的定义禁止直接修改授权边界，避免绕过权限撤销流程。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1
 */
@Indexed
@Service
@RequiredArgsConstructor
public class PlatformCatalogService {

    private final PlatformCatalogDao catalogDao;

    private final PlatformMemberService platformMemberService;

    public PageInfo<FunctionVO> functionPage(PlatformCatalogQO query) {
        platformMemberService.requirePermission("platformCatalog:view", null);
        checkPage(query);
        return PageMethod.startPage(query.getPageNum(), query.getPageSize())
                .doSelectPageInfo(() -> catalogDao.selectFunctions(query));
    }

    public PageInfo<ResourceVO> resourcePage(PlatformCatalogQO query) {
        platformMemberService.requirePermission("platformCatalog:view", null);
        checkPage(query);
        return PageMethod.startPage(query.getPageNum(), query.getPageSize())
                .doSelectPageInfo(() -> catalogDao.selectResources(query));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void addFunction(PlatformFunctionDTO input) {
        UserContext actor = platformMemberService.requireSuperAdminForWrite();
        ThrowUtil.throwIf(StringUtil.isNotBlank(input.getFuncId()) || input.getVersion() != null,
                () -> new BusinessException("Creation must not specify an existing definition"));
        FunctionDO row = new FunctionDO();
        BeanUtils.copyProperties(input, row);
        row.setFuncId(UniqueIdFacade.generateUuid());
        validateFunction(row);
        row.fillCreateTime(actor.getUserId());
        try {
            ThrowUtil.throwIf(catalogDao.insertFunction(row) != 1,
                    () -> new BusinessException("Function creation failed"));
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("Global function code already exists");
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void updateFunction(PlatformFunctionDTO input) {
        UserContext actor = platformMemberService.requireSuperAdminForWrite();
        FunctionVO existing = requireFunction(input.getFuncId());
        requireVersion(input.getVersion(), existing.getVersion());
        ThrowUtil.throwIf(!Objects.equals(input.getFuncCode(), existing.getFuncCode())
                        || !Objects.equals(input.getFuncScope(), existing.getFuncScope()),
                () -> new BusinessException("Function code and scope are immutable"));
        FunctionDO row = new FunctionDO();
        BeanUtils.copyProperties(input, row);
        validateFunction(row);
        boolean changed = !Objects.equals(row.getParentFuncId(), existing.getParentFuncId())
                || !Objects.equals(row.getIsGrantable(), existing.getIsGrantable())
                || !Objects.equals(row.getIsRequired(), existing.getIsRequired())
                || !Objects.equals(row.getIsDisable(), existing.getIsDisable());
        if (changed) {
            requireUnreferenced(catalogDao.countFunctionReferences(row.getFuncId()));
        }
        row.setIsDelete(0);
        row.fillModifyTime(actor.getUserId());
        requireUpdated(catalogDao.updateFunction(row));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void deleteFunction(String id, Long version) {
        UserContext actor = platformMemberService.requireSuperAdminForWrite();
        FunctionVO existing = requireFunction(id);
        requireVersion(version, existing.getVersion());
        requireUnreferenced(catalogDao.countFunctionReferences(id));
        existing.setIsDelete(1);
        existing.fillModifyTime(actor.getUserId());
        requireUpdated(catalogDao.updateFunction(existing));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void addResource(PlatformResourceDTO input) {
        UserContext actor = platformMemberService.requireSuperAdminForWrite();
        ThrowUtil.throwIf(StringUtil.isNotBlank(input.getResourceId()) || input.getVersion() != null,
                () -> new BusinessException("Creation must not specify an existing definition"));
        FunctionVO parent = requireFunction(input.getFuncId());
        ResourceDO row = new ResourceDO();
        BeanUtils.copyProperties(input, row);
        row.setResourceId(UniqueIdFacade.generateUuid());
        row.setFuncCode(parent.getFuncCode());
        validateResource(row, parent);
        row.fillCreateTime(actor.getUserId());
        try {
            ThrowUtil.throwIf(catalogDao.insertResource(row) != 1,
                    () -> new BusinessException("Resource creation failed"));
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("Global resource code already exists for this function");
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void updateResource(PlatformResourceDTO input) {
        UserContext actor = platformMemberService.requireSuperAdminForWrite();
        FunctionVO parent = requireFunction(input.getFuncId());
        ResourceVO existing = requireResource(input.getResourceId());
        requireVersion(input.getVersion(), existing.getVersion());
        ThrowUtil.throwIf(!Objects.equals(input.getFuncId(), existing.getFuncId())
                        || !Objects.equals(input.getResourceType(), existing.getResourceType())
                        || !Objects.equals(input.getResourceCode(), existing.getResourceCode())
                        || !Objects.equals(input.getResourceScope(), existing.getResourceScope()),
                () -> new BusinessException("Resource identity and scope are immutable"));
        ResourceDO row = new ResourceDO();
        BeanUtils.copyProperties(input, row);
        row.setFuncCode(parent.getFuncCode());
        validateResource(row, parent);
        boolean changed = !Objects.equals(row.getIsGrantable(), existing.getIsGrantable())
                || !Objects.equals(row.getIsRequired(), existing.getIsRequired())
                || !Objects.equals(row.getIsPrivileged(), existing.getIsPrivileged())
                || !Objects.equals(row.getIsDisable(), existing.getIsDisable());
        if (changed) {
            requireUnreferenced(catalogDao.countResourceReferences(row.getResourceId()));
        }
        row.setIsDelete(0);
        row.fillModifyTime(actor.getUserId());
        requireUpdated(catalogDao.updateResource(row));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void deleteResource(String id, Long version) {
        UserContext actor = platformMemberService.requireSuperAdminForWrite();
        ResourceVO initial = catalogDao.selectResource(id);
        ThrowUtil.throwIfNull(initial, () -> new BusinessException("Global resource does not exist"));
        requireFunction(initial.getFuncId());
        ResourceVO existing = requireResource(id);
        requireVersion(version, existing.getVersion());
        requireUnreferenced(catalogDao.countResourceReferences(id));
        existing.setIsDelete(1);
        existing.fillModifyTime(actor.getUserId());
        requireUpdated(catalogDao.updateResource(existing));
    }

    /**
     * 验证父链及权限范围，不允许子节点将平台专属定义转换为租户能力。
     * 父链与本次变更在同一事务内校验。
     * @param row 全局功能
     */
    private void validateFunction(FunctionDO row) {
        ThrowUtil.throwIf(row.getFuncCode() == null || !row.getFuncCode().matches("[A-Za-z][A-Za-z0-9_.:-]{0,127}"),
                () -> new BusinessException("Function code must be a stable identifier"));
        validateFlags(row.getFuncScope(), row.getIsGrantable(), row.getIsRequired(), row.getIsDisable());
        if (StringUtil.isBlank(row.getParentFuncId())) {
            row.setParentFuncId(null);
            row.setParentFuncCode(null);
            return;
        }
        Set<String> visited = new HashSet<>();
        visited.add(row.getFuncId());
        String parentId = row.getParentFuncId();
        while (StringUtil.isNotBlank(parentId)) {
            ThrowUtil.throwIf(!visited.add(parentId), () -> new BusinessException("Function hierarchy contains a cycle"));
            FunctionVO parent = requireFunction(parentId);
            validateChild(parent, row.getFuncScope(), row.getIsGrantable(), row.getIsRequired(), row.getIsDisable());
            parentId = parent.getParentFuncId();
        }
        // 全局层级只使用稳定业务ID，不回写长度受限的历史父编码。
        row.setParentFuncCode(null);
    }

    /**
     * 新目录API仅允许明确的方法与规范路径，禁止宽泛模式下发及权限域绕过。
     * @param row 资源定义
     * @param parent 所属全局功能
     */
    private void validateResource(ResourceDO row, FunctionVO parent) {
        validateFlags(row.getResourceScope(), row.getIsGrantable(), row.getIsRequired(), row.getIsDisable());
        validateChild(parent, row.getResourceScope(), row.getIsGrantable(), row.getIsRequired(), row.getIsDisable());
        ThrowUtil.throwIf(!Set.of("API", "BUTTON", "FIELD").contains(row.getResourceType())
                        || (Integer.valueOf(1).equals(row.getIsRequired())
                        && (Integer.valueOf(1).equals(row.getIsPrivileged()) || "FIELD".equals(row.getResourceType()))),
                () -> new BusinessException("Privileged or field resources cannot be mandatory tenant grants"));
        String code = row.getResourceCode();
        if ("API".equals(row.getResourceType())) {
            ThrowUtil.throwIf(code == null || !code.matches("(GET|POST|PUT|PATCH|DELETE|HEAD|OPTIONS):/api/[A-Za-z0-9_-]+(/[A-Za-z0-9_-]+)*"),
                    () -> new BusinessException("API resource requires an exact HTTP method and canonical gateway path"));
            String path = code.substring(code.indexOf(':') + 1);
            ThrowUtil.throwIf(!"PLATFORM".equals(row.getResourceScope())
                            && (PlatformEndpointPolicy.isGovernancePath(path)
                            || path.equals("/api/auth/tenant") || path.startsWith("/api/auth/tenant/")),
                    () -> new BusinessException("Platform governance endpoints cannot be tenant resources"));
        } else {
            ThrowUtil.throwIf(code == null || !code.matches("[A-Za-z0-9_.:-]+"),
                    () -> new BusinessException("Resource code must be a stable identifier"));
        }
    }

    private void validateFlags(String scope, Integer grantable, Integer required, Integer disabled) {
        ThrowUtil.throwIf(scope == null || !Set.of("PLATFORM", "TENANT", "SHARED").contains(scope)
                        || ("PLATFORM".equals(scope) && Integer.valueOf(1).equals(grantable))
                        || (Integer.valueOf(1).equals(required)
                        && (!Integer.valueOf(1).equals(grantable) || !Integer.valueOf(0).equals(disabled))),
                () -> new BusinessException("Definition scope and entitlement flags are inconsistent"));
    }

    private void validateChild(FunctionVO parent, String scope, Integer grantable, Integer required, Integer disabled) {
        ThrowUtil.throwIf(!"SHARED".equals(parent.getFuncScope()) && !Objects.equals(parent.getFuncScope(), scope),
                () -> new BusinessException("Child scope must be within its parent scope"));
        ThrowUtil.throwIf((Integer.valueOf(1).equals(grantable) && !Integer.valueOf(1).equals(parent.getIsGrantable()))
                        || (Integer.valueOf(1).equals(required) && !Integer.valueOf(1).equals(parent.getIsRequired()))
                        || (Integer.valueOf(0).equals(disabled) && !Integer.valueOf(0).equals(parent.getIsDisable())),
                () -> new BusinessException("Child entitlement flags must be within its parent boundary"));
    }

    private FunctionVO requireFunction(String id) {
        ThrowUtil.throwIf(StringUtil.isBlank(id), () -> new BusinessException("Function id is required"));
        FunctionVO row = catalogDao.lockFunction(id);
        ThrowUtil.throwIfNull(row, () -> new BusinessException("Global function does not exist"));
        return row;
    }

    private ResourceVO requireResource(String id) {
        ThrowUtil.throwIf(StringUtil.isBlank(id), () -> new BusinessException("Resource id is required"));
        ResourceVO row = catalogDao.lockResource(id);
        ThrowUtil.throwIfNull(row, () -> new BusinessException("Global resource does not exist"));
        return row;
    }

    private void requireVersion(Long requested, Long actual) {
        ThrowUtil.throwIf(requested == null || !Objects.equals(requested, actual),
                () -> new BusinessException("Definition changed, refresh and retry"));
    }

    private void requireUnreferenced(int references) {
        ThrowUtil.throwIf(references > 0, () -> new BusinessException("Definition has dependent records; authorization changes require the dedicated revocation workflow"));
    }

    private void requireUpdated(int count) {
        ThrowUtil.throwIf(count != 1, () -> new BusinessException("Definition changed, refresh and retry"));
    }

    private void checkPage(PlatformCatalogQO query) {
        ThrowUtil.throwIf(query.getPageNum() == null || query.getPageSize() == null
                        || query.getPageNum() < 1 || query.getPageSize() < 1 || query.getPageSize() > 100,
                () -> new BusinessException("Invalid pagination"));
    }
}
