package com.peach.auth.service.impl;

import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.auth.service.support.AuthorizationChangeService;
import com.peach.auth.common.SensitiveFieldCipher;
import com.peach.common.util.desensitize.DesensitizeUtil;
import com.peach.auth.dao.TenantDao;
import com.peach.auth.dto.TenantDTO;
import com.peach.auth.entity.TenantDO;
import com.peach.auth.event.TenantUnavailableEvent;
import com.peach.auth.qo.TenantQO;
import com.peach.auth.service.ITenantService;
import com.peach.auth.vo.TenantVO;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.ThrowUtil;
import com.peach.common.util.StringUtil;
import com.peach.satoken.context.UserContext;
import com.peach.satoken.context.SecurityContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.Set;

/**
 * 租户管理。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/21 18:00
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class TenantServiceImpl implements ITenantService {

    private final AuthorizationChangeService authorizationChanges;

    private final TenantDao tenantDao;
    private final ApplicationEventPublisher events;

    private final TenantInitializationService initializationService;

    private final TenantOwnerInvitationService ownerInvitationService;

    private final PlatformMemberService platformMemberService;

    @Override
    public PageInfo<TenantVO> pageList(TenantQO query) {
        query.setManagedTenantIds(platformMemberService.allowedTenantIds("tenant:view"));
        PageInfo<TenantVO> result = PageMethod.startPage(query.getPageNum(), query.getPageSize())
                .doSelectPageInfo(() -> tenantDao.selectByQO(query));
        result.getList().forEach(this::maskContacts);
        return result;
    }

    @Override
    public TenantVO selectById(String id) {
        TenantVO tenant = tenantDao.selectById(id);
        ThrowUtil.throwIfNull(tenant,
                () -> new BusinessException("Tenant does not exist or has been deleted"));
        platformMemberService.requirePermission("tenant:view", tenant.getTenantId());
        tenant.setInitTasks(initializationService.tasks(tenant.getTenantId()));
        maskContacts(tenant);
        return tenant;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void add(TenantDTO input) {
        platformMemberService.requireSuperAdminForWrite();
        uniqueCode(input.getTenantCode(), null);
        TenantDO tenant = new TenantDO();
        details(input, tenant);
        tenant.setId(uuid());
        tenant.setTenantId(uuid());
        tenant.setStatus("PENDING");
        tenant.setInitStatus("PENDING");
        String mode = StringUtil.isBlank(input.getOrgMode()) ? "NONE" : input.getOrgMode();
        ThrowUtil.throwIf(!Set.of("NONE", "FLAT", "TREE").contains(mode),
                () -> new BusinessException("Invalid organization mode"));
        tenant.setOrgMode(mode);
        tenant.setDeleted(0);
        tenant.setVersion(0L);
        tenant.setAuthVersion(0L);
        UserContext actor = actor();
        tenant.setCreatorId(actor.getUserId());
        tenant.setCreatorCode(actor.getUserCode());
        tenant.setCreateTime(now());

        try {
            changed(tenantDao.insert(tenant));
            initializationService.register(tenant.getTenantId(), actor.getUserId(), tenant.getCreateTime());
            ownerInvitationService.registerOwner(tenant.getTenantId(), input.getOwnerUserCode(), input.getOwnerEmail(),
                    actor.getUserId(), tenant.getCreateTime());
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("Tenant code already exists");
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(TenantDTO input) {
        ThrowUtil.throwIf(StringUtil.isNotBlank(input.getOwnerUserCode()) || StringUtil.isNotBlank(input.getOwnerEmail()),
                () -> new BusinessException("Change administrator through the dedicated membership workflow"));
        TenantVO tenant = current(input.getId(), input.getVersion());
        platformMemberService.requirePermissionForWrite("tenant:update", tenant.getTenantId());
        ThrowUtil.throwIf(StringUtil.isNotBlank(input.getOrgMode()) && !Objects.equals(input.getOrgMode(), tenant.getOrgMode()),
                () -> new BusinessException("Change organization mode through the dedicated migration workflow"));
        uniqueCode(input.getTenantCode(), tenant.getId());
        details(input, tenant);
        audit(tenant);

        try {
            changed(tenantDao.updateDetails(tenant));
            initializationService.renameRoot(tenant);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException("Tenant code already exists");
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void status(String id, Long version, String status) {
        TenantVO tenant = current(id, version);
        platformMemberService.requirePermissionForWrite("tenant:status", tenant.getTenantId());
        String from = tenant.getStatus();
        if ("PENDING".equals(from) && "PENDING".equals(status)) {
            ThrowUtil.throwIf(!"FAILED".equals(tenant.getInitStatus()),
                    () -> new BusinessException("Only failed tenant initialization can be restarted"));
            initializationService.retryExhausted(tenant.getTenantId());
            audit(tenant);
            changed(tenantDao.restartInitialization(tenant));
            return;
        }

        boolean allowed = switch (from) {
            case "PENDING" -> Set.of("ACTIVE", "CLOSED").contains(status);
            case "ACTIVE" -> Set.of("SUSPENDED", "CLOSED").contains(status);
            case "SUSPENDED" -> Set.of("ACTIVE", "CLOSED").contains(status);
            default -> false;
        };
        ThrowUtil.throwIf(!allowed,
                () -> new BusinessException("Tenant status change is not allowed"));

        if ("ACTIVE".equals(status)) {
            ThrowUtil.throwIf(!"SUCCESS".equals(tenant.getInitStatus())
                            || StringUtil.isBlank(tenant.getRootOrgId())
                            || !initializationService.isComplete(tenant.getTenantId()),
                    () -> new BusinessException("Tenant initialization or administrator activation is incomplete"));
        }

        boolean unavailable = "SUSPENDED".equals(status) || "CLOSED".equals(status);

        if (unavailable) {
            protectCurrent(tenant);
        }

        authorizationChanges.beginTenantChange(tenant.getTenantId());
        tenant.setStatus(status);

        if ("ACTIVE".equals(status) && tenant.getActivatedTime() == null) {
            tenant.setActivatedTime(now());
        }

        if ("CLOSED".equals(status)) {
            tenant.setClosedAt(now());
            initializationService.cancel(tenant.getTenantId());
        }

        audit(tenant);
        changed(tenantDao.updateStatus(tenant));

        if (unavailable) {
            events.publishEvent(new TenantUnavailableEvent(tenant.getTenantId()));
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void delete(String id, Long version) {
        TenantVO tenant = current(id, version);
        platformMemberService.requirePermissionForWrite("tenant:delete", tenant.getTenantId());
        protectCurrent(tenant);
        ThrowUtil.throwIf(!Set.of("PENDING", "CLOSED").contains(tenant.getStatus()),
                () -> new BusinessException("Only pending or closed tenants can be deleted"));

        audit(tenant);
        authorizationChanges.beginTenantChange(tenant.getTenantId());
        tenant.setDeleter(actor().getUserId());
        tenant.setDeleteTime(now());
        changed(tenantDao.logicalDelete(tenant));
        initializationService.cancel(tenant.getTenantId());
        events.publishEvent(new TenantUnavailableEvent(tenant.getTenantId()));
    }

    private TenantVO current(String id, Long version) {
        ThrowUtil.throwIf(id == null || id.isBlank() || version == null || version < 0,
                () -> new BusinessException("Tenant id and version must not be blank"));
        TenantVO row = tenantDao.selectById(id);
        ThrowUtil.throwIfNull(row, () -> new BusinessException("Tenant does not exist"));
        TenantVO tenant = tenantDao.lockByTenantId(row.getTenantId());
        ThrowUtil.throwIfNull(tenant,
                () -> new BusinessException("Tenant does not exist or has been deleted"));
        ThrowUtil.throwIf(!Objects.equals(version, tenant.getVersion()),
                () -> new BusinessException("The record has changed, refresh and retry"));
        return tenant;
    }

    private void protectCurrent(TenantDO tenant) {
        UserContext user = actor();
        ThrowUtil.throwIf(Objects.equals(tenant.getTenantId(), user.getTenantId()),
                () -> new BusinessException("The current login tenant cannot be disabled, closed, or deleted"));
    }

    private void uniqueCode(String code, String id) {
        ThrowUtil.throwIf(tenantDao.countByCode(code, id) > 0,
                () -> new BusinessException("Tenant code already exists"));
    }

    private static void changed(int count) {
        ThrowUtil.throwIf(count != 1,
                () -> new BusinessException("The record has changed, refresh and retry"));
    }

    /**
     * 读取可信平台主体，拒绝租户域或缺失的安全上下文。
     * @return 当前可信平台主体
     * @throws BusinessException 校验或授权条件不满足
     */
    private UserContext actor() {
        UserContext actor = SecurityContextHolder.get();
        ThrowUtil.throwIf(actor == null || !"PLATFORM".equals(actor.getAuthDomain()),
                () -> new BusinessException("Platform context is required"));
        return actor;
    }

    /**
     * 从当前可信平台主体填充租户修改审计字段。
     * @param tenant 待持久化的租户记录
     */
    private void audit(TenantDO tenant) {
        UserContext user = actor();
        tenant.setModifierId(user.getUserId());
        tenant.setModifierCode(user.getUserCode());
        tenant.setModifyTime(now());
    }

    private static void details(TenantDTO input, TenantDO tenant) {
        tenant.setTenantCode(input.getTenantCode());
        tenant.setTenantName(input.getTenantName());
        tenant.setTenantType(input.getTenantType());
        tenant.setDescription(input.getDescription());
        tenant.setContactName(input.getContactName());
        if (input.getContactPhone() != null) {
            ThrowUtil.throwIf(input.getContactPhone().contains("*"), () -> new BusinessException("Masked phone is not a valid field input"));
            tenant.setContactPhone(SensitiveFieldCipher.encrypt(input.getContactPhone()));
        }
        if (input.getContactEmail() != null) {
            ThrowUtil.throwIf(input.getContactEmail().contains("*"), () -> new BusinessException("Masked email is not a valid field input"));
            tenant.setContactEmail(SensitiveFieldCipher.encrypt(input.getContactEmail()));
        }
    }

    private static String now() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /** 通用运营接口只提供掩码；存储密文在模型中禁止序列化。 */
    private void maskContacts(TenantVO tenant) {
        tenant.setContactPhoneMasked(DesensitizeUtil.maskMobile(SensitiveFieldCipher.decrypt(tenant.getContactPhone())));
        tenant.setContactEmailMasked(DesensitizeUtil.maskEmail(SensitiveFieldCipher.decrypt(tenant.getContactEmail())));
    }

    private static String uuid() {
        return UniqueIdFacade.generateUuid();
    }
}
