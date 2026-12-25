package com.peach.setting.service.impl;

import com.github.pagehelper.page.PageMethod;

import lombok.RequiredArgsConstructor;

import com.github.pagehelper.PageInfo;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.PageResult;
import com.peach.common.constant.PubCommonConst;
import com.peach.common.util.DateUtil;
import com.peach.common.audit.AuditContext;
import com.peach.setting.dao.NoticeDao;
import com.peach.setting.dao.SiteMessageDao;
import com.peach.setting.dto.NoticeDTO;
import com.peach.setting.dto.NoticePublishDTO;
import com.peach.setting.entity.NoticeDO;
import com.peach.setting.qo.NoticeQO;
import com.peach.setting.qo.SiteMessageQO;
import com.peach.setting.service.INoticeService;
import com.peach.setting.vo.NoticeVO;
import com.peach.setting.vo.SiteMessageVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * 公告服务实现。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 20:50
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NoticeServiceImpl implements INoticeService {

    private final NoticeDao noticeDao;

    private final NoticePublicationService publications;

    private final NoticeContentService contentService;

    private final SiteMessageDao siteMessageDao;


    @Override
    public PageResult<NoticeVO> noticePageList(NoticeQO qo) {
        fillCurrentOrg(qo);
        PageInfo<NoticeVO> pageInfo = PageMethod.startPage(qo.getPageNum(), qo.getPageSize())
                .doSelectPageInfo(() -> noticeDao.selectByQO(qo));
        pageInfo.getList().forEach(contentService::populate);
        pageInfo.getList().forEach(publications::fillStatistics);
        return new PageResult<>(pageInfo.getList(), pageInfo.getTotal());
    }

    @Override
    public NoticeVO noticeSelectById(String id) {
        NoticeVO value = noticeDao.selectById(id);
        if (value == null || !AuditContext.requireOrgId().equals(value.getOrgId())) {
            throw new com.peach.common.exception.BusinessException("Notice was not found");
        }
        contentService.populate(value);
        return value;
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void saveNotice(NoticeDTO data) {
        NoticeDO noticeDO = new NoticeDO();
        BeanUtils.copyProperties(data, noticeDO);
        noticeDO.setId(UniqueIdFacade.generateUuid());
        noticeDO.setReadCount(Optional.ofNullable(noticeDO.getReadCount()).orElse(PubCommonConst.LOGIC_FLASE));
        noticeDO.setInboxEnabled(Optional.ofNullable(noticeDO.getInboxEnabled()).orElse(PubCommonConst.LOGIC_FLASE));
        noticeDO.fillCreateTime();
        noticeDO.setOrgId(AuditContext.requireOrgId());
        noticeDO.setPublishStatus("DRAFT");
        contentService.apply(data, noticeDO);
        com.peach.setting.service.support.PlatformSettings.persist(() -> noticeDao.insert(noticeDO));
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void updateNotice(NoticeDTO data) {
        NoticeDO noticeDO = new NoticeDO();
        BeanUtils.copyProperties(data, noticeDO);
        var existing = publications.lockDraft(data.getId());
        noticeDO.setOrgId(existing.getOrgId());
        noticeDO.setPublishStatus("DRAFT");
        noticeDO.setNoticeCode(existing.getNoticeCode());
        noticeDO.setReadCount(existing.getReadCount());
        contentService.apply(data, noticeDO);
        noticeDO.setModifyTime(DateUtil.nowTime());
        com.peach.setting.service.support.PlatformSettings.persist(() -> noticeDao.updateById(noticeDO));
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void deleteNotice(List<String> ids) {
        for (String id : ids) {
            publications.lockDraft(id);
            if (!publications.historyEmpty(id)) {
                throw new com.peach.common.exception.BusinessException("Published notice history must be retained");
            }
        }
        noticeDao.delByIds(ids);
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void publishNotice(NoticePublishDTO data) {
        publications.publish(data);
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void revokeNotice(String id) {
        publications.revoke(id);
        var notice = noticeSelectById(id);
        siteMessageDao.revokeBySourceCode(notice.getNoticeCode(), AuditContext.requireOrgId());
    }

    @Override
    public void markNoticeRead(String noticeCode, String userId) {
        String actor = AuditContext.currentUserId().orElseThrow(() -> new com.peach.common.exception.BusinessException("Login context is missing"));
        if (!actor.equals(userId)) {
            throw new com.peach.common.exception.BusinessException("Cannot mark another user's notice as read");
        }
        NoticeQO query = new NoticeQO();
        query.setOrgId(AuditContext.requireOrgId());
        query.setNoticeCode(noticeCode);
        var notices = noticeDao.selectByQO(query);
        if (notices.size() != 1) {
            throw new com.peach.common.exception.BusinessException("Notice was not found");
        }
        publications.read(publications.latestPublicationId(notices.getFirst().getId()));
    }

    @Override
    public PageResult<SiteMessageVO> siteMessagePageList(SiteMessageQO qo) {
        fillCurrentOrg(qo);
        qo.setReceiverId(AuditContext.currentUserId().orElseThrow(() ->
                new com.peach.common.exception.BusinessException("Login context is missing")));
        qo.setSendStatus("SENT");
        PageInfo<SiteMessageVO> pageInfo = PageMethod.startPage(qo.getPageNum(), qo.getPageSize())
                .doSelectPageInfo(() -> siteMessageDao.selectByQO(qo));
        return new PageResult<>(pageInfo.getList(), pageInfo.getTotal());
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void markSiteMessageRead(String id) {
        String orgId = AuditContext.requireOrgId();
        String userId = AuditContext.currentUserId().orElseThrow(() ->
                new com.peach.common.exception.BusinessException("Login context is missing"));
        if (siteMessageDao.selectReadableById(id, orgId, userId) == null) {
            throw new com.peach.common.exception.BusinessException("Message is unavailable");
        }
        siteMessageDao.markReadInScope(id, orgId, userId);
    }

    private void fillCurrentOrg(NoticeQO qo) {
        qo.setOrgId(AuditContext.requireOrgId());
    }

    private void fillCurrentOrg(SiteMessageQO qo) {
        qo.setOrgId(AuditContext.requireOrgId());
    }
}

