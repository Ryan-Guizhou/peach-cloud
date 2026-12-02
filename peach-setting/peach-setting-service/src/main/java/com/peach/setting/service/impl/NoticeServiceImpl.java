package com.peach.setting.service.impl;

import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.common.PageResult;
import com.peach.common.constant.PubCommonConst;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.data.AuthorizationWriteGuard;
import com.peach.satoken.data.DataAuthorization;
import com.peach.satoken.data.DataAuthorizationProvider;
import com.peach.satoken.data.RecordOwnership;
import com.peach.setting.common.enums.SettingEnum;
import com.peach.setting.dao.NoticeDao;
import com.peach.setting.dao.SiteMessageDao;
import com.peach.setting.dto.NoticeDTO;
import com.peach.setting.dto.NoticePublishDTO;
import com.peach.setting.entity.NoticeDO;
import com.peach.setting.entity.SiteMessageDO;
import com.peach.setting.qo.NoticeQO;
import com.peach.setting.qo.SiteMessageQO;
import com.peach.setting.service.INoticeService;
import com.peach.setting.service.support.SettingScope;
import com.peach.setting.vo.NoticeVO;
import com.peach.setting.vo.SiteMessageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 公告按真实租户和完整授权路径访问，个人收件箱绑定当前成员。
 * 阅读确认及计数在一个事务内幂等提交，不依赖缺少租户信息的 Redis 队列。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/2 01:00
 */
@Indexed
@Service
@RequiredArgsConstructor
public class NoticeServiceImpl implements INoticeService {

    private final NoticeDao noticeDao;

    private final SiteMessageDao siteMessageDao;

    private final DataAuthorizationProvider authorizationProvider;

    private final AuthorizationWriteGuard writeGuard;

    @Override
    public PageResult<NoticeVO> noticePageList(NoticeQO query) {
        DataAuthorization authorization = authorizationProvider.authorize("NOTICE", "LIST");
        query.setTenantId(requireTenant());
        PageInfo<NoticeVO> page = PageMethod.startPage(query.getPageNum(), query.getPageSize())
                .doSelectPageInfo(() -> noticeDao.selectAuthorized(query, authorization));
        return new PageResult<>(page.getList(), page.getTotal());
    }

    @Override
    public NoticeVO noticeSelectById(String id) {
        return requireNotice(id, "DETAIL", false);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void saveNotice(NoticeDTO input) {
        writeGuard.requireCurrent();
        String tenant = requireTenant();
        String actor = SecurityContextHolder.currentUserId();
        String org = SettingScope.orgId();
        String path = org == null ? null : noticeDao.organizationPath(tenant, org);
        authorizationProvider.authorize("NOTICE", "ADD")
                .requireRecord(new RecordOwnership(tenant, org, path, actor));
        NoticeDO row = new NoticeDO();
        BeanUtils.copyProperties(input, row);
        row.setId(UniqueIdFacade.generateUuid());
        row.setNoticeCode(UniqueIdFacade.generateUuid());
        row.setTenantId(tenant);
        row.setOrgId(org);
        row.setReadCount(0);
        row.setPublishStatus(SettingEnum.PublishStatus.DRAFT.getCode());
        row.setStatus(1);
        row.setIsDelete(0);
        row.fillCreateTime(actor);
        requirePeriod(row);
        noticeDao.insert(row);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void updateNotice(NoticeDTO input) {
        writeGuard.requireCurrent();
        NoticeVO stored = requireNotice(input.getId(), "UPDATE", true);
        ThrowUtil.throwIf("PUBLISHED".equals(stored.getPublishStatus()),
                () -> new BusinessException("Revoke a published notice before editing it"));
        NoticeDO row = new NoticeDO();
        BeanUtils.copyProperties(input, row);
        row.setId(stored.getId());
        row.setNoticeCode(stored.getNoticeCode());
        row.setTenantId(stored.getTenantId());
        row.setOrgId(stored.getOrgId());
        row.setPublishStatus(stored.getPublishStatus());
        row.setReadCount(stored.getReadCount());
        row.fillModifyTime(SecurityContextHolder.currentUserId());
        requirePeriod(row);
        noticeDao.updateById(row);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void deleteNotice(List<String> ids) {
        writeGuard.requireCurrent();
        ThrowUtil.throwIf(ids == null || ids.isEmpty() || ids.size() > 100
                        || ids.stream().distinct().count() != ids.size(),
                () -> new BusinessException("Choose a bounded set of distinct notices"));
        for (String id : ids.stream().sorted().toList()) {
            NoticeVO row = requireNotice(id, "DELETE", true);
            ThrowUtil.throwIf("PUBLISHED".equals(row.getPublishStatus()),
                    () -> new BusinessException("Revoke a published notice before deleting it"));
        }
        noticeDao.delByIds(ids);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void publishNotice(NoticePublishDTO input) {
        writeGuard.requireCurrent();
        NoticeVO row = requireNotice(input.getId(), "PUBLISH", true);
        ThrowUtil.throwIf("PUBLISHED".equals(row.getPublishStatus()),
                () -> new BusinessException("Notice is already published"));
        requirePeriod(row);
        List<String> receivers = input.getReceiverIdList();
        if (PubCommonConst.LOGIC_TRUE.equals(row.getInboxEnabled())) {
            ThrowUtil.throwIf(receivers == null || receivers.isEmpty() || receivers.size() > 1000
                            || receivers.stream().distinct().count() != receivers.size()
                            || noticeDao.countActiveRecipients(row.getTenantId(), row.getOrgId(), receivers) != receivers.size(),
                    () -> new BusinessException("Recipients must be active members in the notice audience"));
        }
        NoticeDO update = new NoticeDO();
        update.setId(row.getId());
        update.setPublishStatus(SettingEnum.PublishStatus.PUBLISHED.getCode());
        update.fillModifyTime(SecurityContextHolder.currentUserId());
        noticeDao.updateById(update);
        if (!PubCommonConst.LOGIC_TRUE.equals(row.getInboxEnabled())) {
            return;
        }
        List<SiteMessageDO> messages = new ArrayList<>();
        for (String receiver : receivers) {
            SiteMessageDO message = new SiteMessageDO();
            message.setId(UniqueIdFacade.generateUuid());
            message.setMessageCode(UniqueIdFacade.generateUuid());
            message.setTenantId(row.getTenantId());
            message.setOrgId(row.getOrgId());
            message.setReceiverId(receiver);
            message.setTitleMessageKey(row.getTitleMessageKey());
            message.setContentMessageKey(row.getContentMessageKey());
            message.setMessageType(SettingEnum.MessageType.ANNOUNCEMENT.getCode());
            message.setSourceType(SettingEnum.MessageSourceType.ANNOUNCEMENT.getCode());
            message.setSourceCode(row.getNoticeCode());
            message.setReadFlag(0);
            message.setSendStatus(SettingEnum.SendStatus.SENT.getCode());
            message.fillCreateTime(SecurityContextHolder.currentUserId());
            messages.add(message);
        }
        siteMessageDao.batchInsert(messages);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void revokeNotice(String id) {
        writeGuard.requireCurrent();
        NoticeVO row = requireNotice(id, "REVOKE", true);
        ThrowUtil.throwIf(!"PUBLISHED".equals(row.getPublishStatus()),
                () -> new BusinessException("Only a published notice can be revoked"));
        NoticeDO update = new NoticeDO();
        update.setId(id);
        update.setPublishStatus(SettingEnum.PublishStatus.REVOKED.getCode());
        update.fillModifyTime(SecurityContextHolder.currentUserId());
        noticeDao.updateById(update);
        siteMessageDao.revokeBySourceCode(row.getNoticeCode());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void markNoticeRead(String noticeCode, String userId) {
        writeGuard.requireCurrent();
        ThrowUtil.throwIf(!Objects.equals(userId, SecurityContextHolder.currentUserId()),
                () -> new BusinessException("Only the current member may acknowledge a notice"));
        List<NoticeVO> rows = noticeDao.lockByCode(requireTenant(), noticeCode);
        ThrowUtil.throwIf(rows.size() != 1,
                () -> new BusinessException("Notice is unavailable or its legacy code is ambiguous"));
        NoticeVO notice = rows.getFirst();
        authorizationProvider.authorize("NOTICE", "READ").requireRecord(ownership(notice));
        String now = DateUtil.nowTime();
        ThrowUtil.throwIf(!"PUBLISHED".equals(notice.getPublishStatus())
                        || (notice.getEffectiveFrom() != null && notice.getEffectiveFrom().compareTo(now) > 0)
                        || (notice.getEffectiveTo() != null && notice.getEffectiveTo().compareTo(now) <= 0),
                () -> new BusinessException("Notice is not currently effective"));
        if (noticeDao.recordRead(notice, userId, UniqueIdFacade.generateUuid(), now) == 1) {
            noticeDao.incrementReadById(notice.getId(), notice.getTenantId());
        }
    }

    @Override
    public PageResult<SiteMessageVO> siteMessagePageList(SiteMessageQO query) {
        authorizationProvider.authorize("SITE_MESSAGE", "LIST");
        query.setTenantId(requireTenant());
        query.setReceiverId(SecurityContextHolder.currentUserId());
        PageInfo<SiteMessageVO> page = PageMethod.startPage(query.getPageNum(), query.getPageSize())
                .doSelectPageInfo(() -> siteMessageDao.selectByQO(query));
        return new PageResult<>(page.getList(), page.getTotal());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void markSiteMessageRead(String id) {
        writeGuard.requireCurrent();
        authorizationProvider.authorize("SITE_MESSAGE", "UPDATE");
        SiteMessageVO row = siteMessageDao.selectById(id);
        ThrowUtil.throwIf(row == null || !Objects.equals(row.getReceiverId(), SecurityContextHolder.currentUserId())
                        || !Objects.equals(row.getTenantId(), requireTenant()),
                () -> new BusinessException("Message is not addressed to the current member"));
        SiteMessageDO update = new SiteMessageDO();
        update.setId(id);
        update.setReceiverId(SecurityContextHolder.currentUserId());
        update.setReadFlag(1);
        update.fillModifyTime(SecurityContextHolder.currentUserId());
        siteMessageDao.updateById(update);
    }

    /**
     * 在当前租户读取公告并校验记录操作权限，可按需加锁。
     * @param id 公告标识
     * @param operation 待执行操作
     * @param lock 是否加锁读取
     * @return 已授权的公告记录
     */
    private NoticeVO requireNotice(String id, String operation, boolean lock) {
        NoticeVO row = noticeDao.selectScoped(requireTenant(), id, lock);
        ThrowUtil.throwIfNull(row, () -> new BusinessException("Notice is unavailable in the current tenant"));
        authorizationProvider.authorize("NOTICE", operation).requireRecord(ownership(row));
        return row;
    }

    private RecordOwnership ownership(NoticeVO row) {
        return new RecordOwnership(row.getTenantId(), row.getOrgId(), row.getOrgPath(), row.getCreatorId());
    }

    /**
     * 要求当前可信身份属于租户授权域。
     * @return 当前租户标识
     */
    private String requireTenant() {
        ThrowUtil.throwIf(!"TENANT".equals(SettingScope.actor().getAuthDomain()),
                () -> new BusinessException("Customer notices require a real tenant member"));
        return SettingScope.tenantId();
    }

    /**
     * 校验公告生效时间格式及起止时间顺序。
     * @param row 待校验公告实体
     */
    private void requirePeriod(NoticeDO row) {
        for (String time : new String[]{row.getEffectiveFrom(), row.getEffectiveTo()}) {
            if (time != null && !time.isBlank()) {
                ThrowUtil.throwIf(time.length() != 19 || !time.equals(DateUtil.formatTime(time)),
                        () -> new BusinessException("Notice times must use yyyy-MM-dd HH:mm:ss"));
            }
        }
        ThrowUtil.throwIf(row.getEffectiveFrom() != null && row.getEffectiveTo() != null
                        && row.getEffectiveFrom().compareTo(row.getEffectiveTo()) >= 0,
                () -> new BusinessException("Notice effective period is invalid"));
    }
}
