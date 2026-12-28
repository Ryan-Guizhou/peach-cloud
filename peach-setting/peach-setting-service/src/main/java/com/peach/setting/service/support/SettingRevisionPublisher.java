package com.peach.setting.service.support;

import com.alibaba.fastjson.JSON;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.common.security.IpWhitelistPolicy;
import com.peach.common.util.IpNetwork;
import com.peach.common.util.language.PublishedJsonCache;
import com.peach.common.util.language.TranslationSnapshot;
import com.peach.message.common.enums.MessageEnum;
import com.peach.message.dto.WebSocketMessageDTO;
import com.peach.redis.tool.RedisTextDao;
import com.peach.setting.dao.IpWhitelistDao;
import com.peach.setting.dao.LanguageDao;
import com.peach.setting.dao.MultiMessageDao;
import com.peach.setting.dao.QuickCodeDao;
import com.peach.setting.dao.SettingRevisionDao;
import com.peach.setting.qo.LanguageQO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * 发布已提交配置快照，Redis 故障保留数据库待发布状态。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:34
 */
@Service
@RequiredArgsConstructor
public class SettingRevisionPublisher {

    /**
     * 单键原子发布，拒绝旧版本覆盖并允许修复损坏的缓存。
     */
    private static final DefaultRedisScript<Long> PUBLISH = new DefaultRedisScript<>(
            "local old=redis.call('GET',KEYS[1]); "
            + "if old then local ok,value=pcall(cjson.decode,old); "
            + "if ok and type(value)=='table' and tonumber(value.revision) "
            + "and tonumber(value.revision)>tonumber(ARGV[1]) then return 0 end end; "
            + "redis.call('SET',KEYS[1],ARGV[2]); return 1", Long.class);

    private final RedisTextDao redis;

    private final ObjectMapper mapper;

    private final IpWhitelistDao ipDao;

    private final LanguageDao languageDao;

    private final QuickCodeDao quickCodeDao;

    private final MultiMessageDao messageDao;

    private final SettingRevisionDao revisionDao;

    private final PublishedJsonCache<Long> policyVersions = new PublishedJsonCache<>();

    private final PublishedJsonCache<Long> translationVersions = new PublishedJsonCache<>();

    /**
     * 独立事务避免提交回调的数据库写入悬挂在已提交事务上。
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void publish() {
        publishSnapshot(false);
    }

    /**
     * 管理员主动刷新时强制重建当前版本的两份快照。
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void forcePublish() {
        publishSnapshot(true);
    }

    /**
     * 先构建再锁定版本行，避免并发发布相同版本时重复写入和广播。
     *
     * @param force 人工刷新时忽略已有快照
     * @throws IllegalStateException 配置变化、资源超限或发布失败
     */
    private void publishSnapshot(boolean force) {
        long version = revisionDao.selectVersion();
        if (!force && isPublished(version)) {
            return;
        }
        TranslationSnapshot translations = buildTranslations(version);
        IpWhitelistPolicy policy = new IpWhitelistPolicy();
        policy.setRevision(version);
        var enabled = quickCodeDao.selectByCode("GATEWAY_IP_WHITELIST_ENABLED");
        if (enabled == null || !Integer.valueOf(1).equals(enabled.getStatus()) || !"BOOLEAN".equals(enabled.getValueType())
                || (!"true".equals(enabled.getValue()) && !"false".equals(enabled.getValue()))) {
            throw new IllegalStateException("IP policy parameter is missing or invalid");
        }
        policy.setEnabled("true".equals(enabled.getValue()));
        policy.setNetworks(ipDao.selectEnabledList().stream()
                .map(item -> IpNetwork.parse(item.getIpAddress()).toCidr()).distinct().toList());
        String translationJson = JSON.toJSONString(translations);
        if (translationJson.getBytes(StandardCharsets.UTF_8).length > 2_000_000) {
            throw new IllegalStateException("Translation bundle exceeds publication limit");
        }
        if (version != revisionDao.lockPublicationVersion()) {
            throw new IllegalStateException("Settings changed during publication; retry publication");
        }
        if (!force && isPublished(version)) {
            return;
        }
        Long ipPublished = redis.execute(PUBLISH, List.of(IpWhitelistPolicy.REDIS_KEY), String.valueOf(version), JSON.toJSONString(policy));
        Long translationsPublished = redis.execute(PUBLISH, List.of(TranslationSnapshot.REDIS_KEY), String.valueOf(version), translationJson);
        if (!Long.valueOf(1).equals(ipPublished) || !Long.valueOf(1).equals(translationsPublished)) {
            throw new IllegalStateException("A newer setting version has been published; retry with the current version");
        }
        WebSocketMessageDTO event = new WebSocketMessageDTO();
        event.setMode(MessageEnum.WsPushMode.BROADCAST);
        event.setType("SETTINGS_CHANGED");
        event.setPayload(Map.of("revision", version));
        event.setTimestamp(System.currentTimeMillis());
        redis.publish("peach:message:websocket:push", JSON.toJSONString(event));
        revisionDao.markPublished(version);
    }

    /**
     * 只有发布状态与两个完整快照都匹配才允许跳过本次发布。
     *
     * @param version 当前数据库版本
     * @return 是否可以复用已有快照
     */
    private boolean isPublished(long version) {
        return "PUBLISHED".equals(revisionDao.selectPublishStatus())
                && Long.valueOf(version).equals(policyVersions.resolve(redis.get(IpWhitelistPolicy.REDIS_KEY),
                        json -> validatedVersion(json, this::validPolicy)))
                && Long.valueOf(version).equals(translationVersions.resolve(redis.get(TranslationSnapshot.REDIS_KEY),
                        json -> validatedVersion(json, this::validTranslations)));
    }

    /**
     * 按网关使用的 JSON 解析规则检查快照，损坏数据不复用旧结果。
     *
     * @param json 当前发布原文
     * @param validator 资源结构检查
     * @return 通过检查的版本，缺字段或内容损坏时返回空
     */
    private Long validatedVersion(String json, Predicate<Map<?, ?>> validator) {
        try {
            if (!(mapper.readValue(json, Object.class) instanceof Map<?, ?> snapshot)
                    || !(snapshot.get("revision") instanceof Number revision)) {
                return null;
            }
            long version = Long.parseLong(revision.toString());
            return version > 0 && validator.test(snapshot) ? version : null;
        } catch (JsonProcessingException | IllegalArgumentException exception) {
            return null;
        }
    }

    /**
     * 按网关的网络规则检查每个地址，非法字面量由快照校验入口判为失效。
     *
     * @param snapshot 网关策略
     * @return 是否包含完整的策略开关与网络列表
     * @throws IllegalArgumentException 存在非法网络地址
     */
    private boolean validPolicy(Map<?, ?> snapshot) {
        if (!(snapshot.get("enabled") instanceof Boolean) || !(snapshot.get("networks") instanceof List<?> networks)) {
            return false;
        }
        for (Object network : networks) {
            if (!(network instanceof String literal)) {
                return false;
            }
            IpNetwork.parse(literal);
        }
        return true;
    }

    /**
     * 确认基线语言和默认语言均已启用，且两端资源具备可读取的结构。
     *
     * @param snapshot 翻译快照
     * @return 是否符合发布协议
     */
    private boolean validTranslations(Map<?, ?> snapshot) {
        return snapshot.get("defaultLocale") instanceof String locale && !locale.isBlank()
                && snapshot.get("locales") instanceof List<?> locales && locales.contains(locale)
                && locales.contains("zh_CN") && locales.stream().allMatch(item -> item instanceof String code && !code.isBlank())
                && validMessages(snapshot.get("frontend")) && validMessages(snapshot.get("backend"));
    }

    /**
     * 校验翻译资源的语言和消息两层映射。
     *
     * @param translations 待校验的资源
     * @return 是否符合消费端映射结构
     */
    private boolean validMessages(Object translations) {
        return translations instanceof Map<?, ?> locales && locales.values().stream()
                .allMatch(messages -> messages instanceof Map<?, ?> entries
                        && entries.values().stream().allMatch(String.class::isInstance));
    }

    /**
     * 从启用语言和可发布资源构造快照，基线或默认语言无效时拒绝发布。
     *
     * @param version 待发布的配置版本
     * @return 当前版本的前后端分类翻译快照
     */
    private TranslationSnapshot buildTranslations(long version) {
        TranslationSnapshot snapshot = new TranslationSnapshot();
        snapshot.setRevision(version);
        LanguageQO query = new LanguageQO();
        query.setOrgId(PlatformSettings.SCOPE);
        var languages = languageDao.selectByQO(query).stream()
                .filter(item -> Integer.valueOf(1).equals(item.getStatus())).toList();
        if (languages.stream().noneMatch(item -> "zh_CN".equals(item.getLanguageCode()))
                || languages.stream().filter(item -> Integer.valueOf(1).equals(item.getDefaultFlag())).count() != 1) {
            throw new IllegalStateException("The baseline language and exactly one active default language are required");
        }
        snapshot.setLocales(languages.stream().map(item -> item.getLanguageCode().replace('-', '_')).toList());
        snapshot.setDefaultLocale(languages.stream().filter(item -> Integer.valueOf(1).equals(item.getDefaultFlag()))
                .map(item -> item.getLanguageCode().replace('-', '_')).findFirst().orElse("zh_CN"));
        Map<String, Map<String, String>> front = new LinkedHashMap<>();
        Map<String, Map<String, String>> back = new LinkedHashMap<>();
        var entries = messageDao.selectPublishedResources();
        if (entries.size() > 10000) {
            throw new IllegalStateException("Too many published translations");
        }
        for (var entry : entries) {
            String locale = entry.getLocale().replace('-', '_');
            if (entry.getMessageContent() == null || entry.getUsageScope() == null) {
                continue;
            }
            String type = entry.getMessageType();
            boolean internal = "RESPONSE".equals(type) || "EXCEPTION".equals(type) || "VALIDATION".equals(type);
            if (!internal && List.of("FRONTEND", "BOTH", "COMMON").contains(entry.getUsageScope())) {
                front.computeIfAbsent(locale, ignored -> new LinkedHashMap<>()).put(entry.getMessageKey(), entry.getMessageContent());
            }
            if (!"FRONTEND".equals(type) && (internal || List.of("BACKEND", "BOTH", "COMMON").contains(entry.getUsageScope()))) {
                back.computeIfAbsent(locale, ignored -> new LinkedHashMap<>()).put(entry.getMessageKey(), entry.getMessageContent());
            }
        }
        snapshot.setFrontend(front);
        snapshot.setBackend(back);
        return snapshot;
    }
}
