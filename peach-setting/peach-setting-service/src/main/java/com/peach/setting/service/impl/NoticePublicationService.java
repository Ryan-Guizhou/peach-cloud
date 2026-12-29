package com.peach.setting.service.impl;

import com.alibaba.fastjson.JSON;
import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.common.PageResult;
import com.peach.common.PeachGroup;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.audit.AuditContext;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.language.TranslationSnapshot;
import com.peach.setting.dao.MultiMessageDao;
import com.peach.setting.dao.NoticeDao;
import com.peach.setting.dao.NoticePublicationDao;
import com.peach.setting.dto.NoticePublishDTO;
import com.peach.setting.entity.NoticeDO;
import com.peach.setting.entity.NoticePublicationDO;
import com.peach.setting.qo.NoticePublicationQO;
import com.peach.setting.qo.SettingOptionQO;
import com.peach.setting.service.support.PlatformSettings;
import com.peach.setting.service.support.TransactionUtils;
import com.peach.setting.vo.NoticePublicationVO;
import com.peach.setting.vo.NoticeRecipientVO;
import com.peach.setting.vo.NoticeVO;
import com.peach.setting.vo.SettingOptionVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.groups.ConvertGroup;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 公告受众快照、版本生命周期和机构内幂等阅读。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:39
 */
@Slf4j
@Service
@Validated
@RequiredArgsConstructor
public class NoticePublicationService {

    /**
     * 公告生效时间的严格解析格式，拒绝非法日期。
     */
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")
            .withResolverStyle(ResolverStyle.STRICT);

    private final NoticeDao noticeDao;

    private final NoticePublicationDao dao;

    private final MultiMessageDao messageDao;

    private final NoticeDispatchService dispatch;

    /**
     * 编辑与删除必须锁住所属机构草稿，已发布版本禁止原地修改。
     *
     * @param id
     * @return
     */
    public NoticeVO lockDraft(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id) {
        actor();
        var value = dao.lockNotice(id, AuditContext.requireOrgId());
        if (value == null || "PUBLISHED".equals(value.getPublishStatus())) {
            throw new BusinessException("Notice is missing or must be revoked before editing");
        }
        return value;
    }

    /**
     * 历史发布版本不能随草稿删除。
     *
     * @param id
     * @return
     */
    public boolean historyEmpty(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id) {
        return dao.selectLatest(id, AuditContext.requireOrgId()) == null;
    }

    /**
     * 给管理卡片补齐最新版本的阅读进度。
     *
     * @param notice
     */
    public void fillStatistics(NoticeVO notice) {
        fillStatistics(List.of(notice));
    }

    /**
     * 按页批量补齐最新发布统计。
     *
     * @param notices 当前页公告
     */
    public void fillStatistics(List<NoticeVO> notices) {
        if (notices == null || notices.isEmpty()) {
            return;
        }
        List<String> noticeIds = notices.stream().map(NoticeVO::getId).filter(id -> id != null && !id.isBlank()).toList();
        if (noticeIds.isEmpty()) {
            return;
        }
        Map<String, NoticePublicationVO> latestByNotice = dao.selectLatestByNoticeIds(noticeIds, AuditContext.requireOrgId())
                .stream()
                .collect(Collectors.toMap(NoticePublicationVO::getNoticeId, item -> item, (left, right) -> left));
        for (NoticeVO notice : notices) {
            NoticePublicationVO latest = latestByNotice.get(notice.getId());
            if (latest != null) {
                notice.setRecipientCount(latest.getRecipientCount());
                notice.setReadCount(Math.toIntExact(latest.getReadCount()));
            }
        }
    }

    /**
     * 返回当前发布者有实际公告发布权限的机构。
     *
     * @return
     */
    public List<SettingOptionVO> organizations() {
        return dao.selectAuthorizedOrganizations(actor());
    }

    /**
     * 兼容旧候选列表接口，只返回已授权机构内的首屏，不用于完整遍历。
     *
     * @param kind 候选类型
     * @param orgId 待验证的目标机构
     * @param keyword 检索词
     * @return 机构列表或候选首屏
     */
    public List<SettingOptionVO> options(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String kind,
            String orgId,
            String keyword) {
        if ("ORGANIZATION".equals(kind)) {
            return organizations();
        }
        var query = new SettingOptionQO();
        query.setKind(kind);
        query.setOrgId(orgId);
        query.setKeyword(keyword);
        query.setPageNum(1);
        query.setPageSize(100);
        return optionPage(query).getResult();
    }

    /**
     * 在发布者已授权机构内分页检索候选，旧列表入口仍兼容首屏结果。
     *
     * @param query 候选类型、机构、检索词和分页
     * @return 当前候选页及完整总数
     */
    public PageResult<SettingOptionVO> optionPage(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid SettingOptionQO query) {
        PlatformSettings.requirePage(query);
        if (query.getKeyword() != null && query.getKeyword().length() > 100) {
            throw new BusinessException("Option keyword is too long");
        }
        if (query.getKind() == null || !List.of("ROLE", "USER").contains(query.getKind())) {
            throw new BusinessException("Unsupported dynamic value set");
        }
        if (organizations().stream().noneMatch(item -> item.getValue().equals(query.getOrgId()))) {
            throw new BusinessException("Organization is outside the authorized scope");
        }
        PageInfo<SettingOptionVO> page = PageMethod.startPage(query.getPageNum(), query.getPageSize())
                .doSelectPageInfo(() -> {
                    if ("ROLE".equals(query.getKind())) {
                        dao.selectRoleOptions(query.getOrgId(), query.getKeyword());
                    } else {
                        dao.selectUserOptions(query.getOrgId(), query.getKeyword());
                    }
                });
        return new PageResult<>(page.getList(), page.getTotal());
    }

    /**
     * 锁定草稿并创建不可变发布版本，受众在同一事务内去重持久化。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void publish(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.InsertGroup.class) NoticePublishDTO command) {
        String actorId = actor();
        String orgId = AuditContext.requireOrgId();
        var notice = dao.lockNotice(command.getId(), orgId);
        if (notice == null) {
            throw new BusinessException("Notice was not found");
        }
        if ("PUBLISHED".equals(notice.getPublishStatus())) {
            throw new BusinessException("Revoke the published notice before publishing a new version");
        }
        List<String> authorized = organizations().stream().map(SettingOptionVO::getValue).toList();
        List<String> targets;
        switch (command.getTargetType()) {
            case "ALL_ORGS" -> targets = authorized;
            case "ORGS", "ROLES" -> targets = command.getOrgIds() == null ? List.of() : command.getOrgIds().stream().distinct().toList();
            default -> throw new BusinessException("Invalid notice audience type");
        }
        if (targets.isEmpty() || !authorized.containsAll(targets)) {
            throw new BusinessException("Notice audience is empty or outside the authorized scope");
        }
        if (command.getReceiverIdList() != null && !command.getReceiverIdList().isEmpty()) {
            throw new BusinessException("Direct user targeting is not supported");
        }
        List<String> roles = "ROLES".equals(command.getTargetType()) ? command.getRoleCodes() : List.of();
        if ("ROLES".equals(command.getTargetType()) && (roles == null || roles.isEmpty())) {
            throw new BusinessException("Role audience requires role codes");
        }
        validateTimes(notice.getEffectiveFrom(), notice.getEffectiveTo());
        var latest = dao.selectLatest(command.getId(), orgId);
        NoticePublicationDO publication = new NoticePublicationDO();
        publication.setId(UniqueIdFacade.generateUuid());
        publication.setNoticeId(notice.getId());
        publication.setOrgId(orgId);
        publication.setVersion(latest == null ? 1 : latest.getVersion() + 1);
        publication.setPublishStatus("PUBLISHED");
        publication.setTitleJson(snapshot(notice.getTitleMessageKey()));
        publication.setContentJson(snapshot(notice.getContentMessageKey()));
        publication.setTargetType(command.getTargetType());
        publication.setTargetJson(JSON.toJSONString(Map.of("orgIds", targets, "roleCodes", roles == null ? List.of() : roles)));
        publication.setEffectiveFrom(notice.getEffectiveFrom());
        publication.setEffectiveTo(notice.getEffectiveTo());
        publication.setIsDelete(0);
        publication.fillCreateTime();
        dao.insert(publication);
        dao.insertRecipients(publication.getId(), targets, roles, actorId);
        if (dao.selectById(publication.getId()).getRecipientCount() == 0) {
            throw new BusinessException("Notice audience contains no active recipients");
        }
        NoticeDO change = new NoticeDO();
        change.setId(notice.getId());
        change.setPublishStatus("PUBLISHED");
        change.fillModifyTime();
        noticeDao.updateById(change);
        TransactionUtils.runAfterCommit(this::dispatchBestEffort);
    }

    /**
     * 撤回当前版本；阅读写入与撤回共享发布行锁。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void revoke(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String noticeId) {
        String orgId = AuditContext.requireOrgId();
        actor();
        var notice = dao.lockNotice(noticeId, orgId);
        if (notice == null) {
            throw new BusinessException("Notice was not found");
        }
        var latest = dao.selectLatest(noticeId, orgId);
        if (latest != null) {
            dao.lockPublication(latest.getId());
            dao.revoke(latest.getId());
        }
        NoticeDO change = new NoticeDO();
        change.setId(noticeId);
        change.setPublishStatus("REVOKED");
        change.fillModifyTime();
        noticeDao.updateById(change);
        TransactionUtils.runAfterCommit(this::dispatchBestEffort);
    }

    /**
     * 管理端分页查看当前发布机构的历史。
     */
    public PageResult<NoticePublicationVO> history(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid NoticePublicationQO query, String locale) {
        actor();
        PlatformSettings.requirePage(query);
        PageInfo<NoticePublicationVO> page = PageMethod.startPage(query.getPageNum(), query.getPageSize())
                .doSelectPageInfo(() -> dao.selectHistory(query.getNoticeId(), AuditContext.requireOrgId()));
        String language = TranslationSnapshot.resolveLocale(locale, List.of("zh_CN", "en_US"), "zh_CN");
        page.getList().forEach(item -> localize(item, language));
        return new PageResult<>(page.getList(), page.getTotal());
    }

    /**
     * 接收中心只返回当前机构内仍有资格查看的有效公告。
     */
    public PageResult<NoticePublicationVO> inbox(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid NoticePublicationQO query, String locale) {
        PlatformSettings.requirePage(query);
        String userId = actor();
        String orgId = AuditContext.requireOrgId();
        PageInfo<NoticePublicationVO> page = PageMethod.startPage(query.getPageNum(), query.getPageSize())
                .doSelectPageInfo(() -> dao.selectInbox(userId, orgId, query.getReadFlag()));
        String language = TranslationSnapshot.resolveLocale(locale, List.of("zh_CN", "en_US"), "zh_CN");
        page.getList().forEach(item -> {
            localize(item, language);
            if (item.getContent() != null) {
                String content = item.getContent();
                int length = content.offsetByCodePoints(0, Math.min(150, content.codePointCount(0, content.length())));
                item.setSummary(content.substring(0, length));
            }
            item.setContent(null);
            item.setContentJson(null);
            item.setTargetJson(null);
        });
        return new PageResult<>(page.getList(), page.getTotal());
    }

    /**
     * 按当前凭证用户和机构统计仍有效的未读公告。
     */
    public long unreadCount() {
        return dao.countUnread(actor(), AuditContext.requireOrgId());
    }

    /**
     * 详情每次回查发布状态、快照接收资格和当前机构绑定。
     */
    public NoticePublicationVO detail(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String publicationId,
            String locale) {
        String userId = actor();
        if (dao.recipientExists(publicationId, userId, AuditContext.requireOrgId()) != 1) {
            throw new BusinessException("Notice is unavailable");
        }
        NoticePublicationVO value = dao.selectById(publicationId);
        localize(value, TranslationSnapshot.resolveLocale(locale, List.of("zh_CN", "en_US"), "zh_CN"));
        value.setTargetJson(null);
        value.setRecipientCount(null);
        value.setReadCount(null);
        value.setUniqueRecipientCount(null);
        value.setUniqueReadCount(null);
        return value;
    }

    /**
     * 用户不能代他人上报阅读；首次阅读通过条件更新去重。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void read(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String publicationId) {
        String userId = actor();
        String orgId = AuditContext.requireOrgId();
        var publication = dao.lockPublication(publicationId);
        if (publication == null || dao.recipientExists(publicationId, userId, orgId) != 1) {
            throw new BusinessException("Notice is unavailable");
        }
        if (dao.markRead(publicationId, userId, orgId) > 0) {
            TransactionUtils.runAfterCommit(() -> {
                try {
                    dispatch.notifyUser(publication.getCreatorId(), "NOTICE_STATS_CHANGED", publicationId, publication.getOrgId());
                    dispatch.notifyUser(userId, "NOTICE_READ", publicationId, orgId);
                } catch (RuntimeException exception) {
                    log.warn("Notice statistics notification failed, publicationId={}, reason={}",
                            publicationId, exception.getClass().getSimpleName());
                }
            });
        }
    }

    /**
     * 发布机构内有统计接口权限的管理员可查看阅读明细。
     */
    public PageResult<NoticeRecipientVO> recipients(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid NoticePublicationQO query) {
        PlatformSettings.requirePage(query);
        var publication = dao.selectById(query.getPublicationId());
        actor();
        if (publication == null || !AuditContext.requireOrgId().equals(publication.getOrgId())) {
            throw new BusinessException("Notice statistics are unavailable");
        }
        PageInfo<NoticeRecipientVO> page = PageMethod.startPage(query.getPageNum(), query.getPageSize())
                .doSelectPageInfo(() -> dao.selectRecipients(query.getPublicationId(), query.getOrgId()));
        return new PageResult<>(page.getList(), page.getTotal());
    }

    /**
     * 兼容旧阅读入口，仅映射当前机构最新发布版本。
     */
    public String latestPublicationId(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String noticeId) {
        var latest = dao.selectLatest(noticeId, AuditContext.requireOrgId());
        if (latest == null) {
            throw new BusinessException("Notice has no published version");
        }
        return latest.getId();
    }

    /**
     * 复制启用的内容翻译，缺少公告基线语言时拒绝发布。
     *
     * @param key 草稿标题或正文Key
     * @return 语言到内容的JSON快照
     */
    private String snapshot(String key) {
        Map<String, String> translations = new LinkedHashMap<>();
        for (var entry : messageDao.selectByMessageKey(key)) {
            translations.put(entry.getLocale().replace('-', '_'), entry.getMessageContent());
        }
        if (!translations.containsKey("zh_CN") || translations.get("zh_CN") == null) {
            throw new BusinessException("Notice requires a Simplified Chinese content translation");
        }
        return JSON.toJSONString(translations);
    }

    /**
     * 按请求语言展示已冻结内容，并移除原始JSON字段。
     *
     * @param value 发布视图
     * @param language 已匹配的公告语言
     */
    private void localize(NoticePublicationVO value, String language) {
        var titles = JSON.parseObject(value.getTitleJson());
        var contents = JSON.parseObject(value.getContentJson());
        value.setTitle(titles.getString(language) == null ? titles.getString("zh_CN") : titles.getString(language));
        value.setContent(contents.getString(language) == null ? contents.getString("zh_CN") : contents.getString(language));
        value.setTitleJson(null);
        value.setContentJson(null);
    }

    /**
     * 读取可信操作者，缺少身份时拒绝业务调用。
     *
     * @return 当前用户ID
     */
    private String actor() {
        return AuditContext.currentUserId().orElseThrow(() -> new BusinessException("Login context is missing"));
    }

    /**
     * 严格校验公告生效区间，不允许发布已到期版本。
     *
     * @param from 可选开始时间
     * @param to 可选结束时间
     */
    private void validateTimes(String from, String to) {
        try {
            LocalDateTime start = from == null || from.isBlank() ? null : LocalDateTime.parse(from, TIME);
            LocalDateTime end = to == null || to.isBlank() ? null : LocalDateTime.parse(to, TIME);
            if (end != null && ((start != null && !end.isAfter(start)) || !end.isAfter(LocalDateTime.now()))) {
                throw new BusinessException("Invalid notice effective period");
            }
        } catch (DateTimeParseException exception) {
            throw new BusinessException("Notice time must use yyyy-MM-dd HH:mm:ss");
        }
    }

    /**
     * 首次触达失败时保留接收账本，由补偿任务续发，不回滚已完成的发布。
     */
    private void dispatchBestEffort() {
        try {
            dispatch.dispatch();
        } catch (RuntimeException exception) {
            log.warn("Notice dispatch remains pending, reason={}", exception.getClass().getSimpleName());
        }
    }
}
