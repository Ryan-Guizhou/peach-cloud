package com.peach.setting.service.support;

import com.peach.setting.common.constant.SettingConst;
import com.alibaba.fastjson.JSON;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.common.security.IpWhitelistPolicy;
import com.peach.common.util.IpNetwork;

import com.peach.common.util.language.TranslationSnapshot;
import com.peach.message.common.MessageConst;
import com.peach.message.common.enums.MessageEnum;
import com.peach.message.dto.WebSocketMessageDTO;
import com.peach.redis.tool.RedisDao;
import com.peach.setting.dao.IpWhitelistDao;
import com.peach.setting.dao.LanguageDao;
import com.peach.setting.dao.MultiMessageDao;
import com.peach.setting.dao.QuickCodeDao;
import com.peach.setting.dao.SettingPublicationDao;
import com.peach.setting.qo.LanguageQO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.serializer.SerializationException;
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
public class SettingSnapshotPublisher {

    private final RedisDao redis;

    private final ObjectMapper mapper;

    private final IpWhitelistDao ipDao;

    private final LanguageDao languageDao;

    private final QuickCodeDao quickCodeDao;

    private final MultiMessageDao messageDao;

    private final SettingPublicationDao publication;

    /**
     * 独立事务避免提交回调的数据库写入悬挂在已提交事务上。
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void publish() {
        publishSnapshot(false);
    }

    /**
     * 管理员主动刷新时强制重建最新的两份快照。
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void forcePublish() {
        publishSnapshot(true);
    }

    /**
     * 锁定发布状态后重新读取最新数据。重试只保存待发布意图，不复用上次构建结果。
     */
    private void publishSnapshot(boolean force) {
        String status = publication.lockStatus();
        if (status == null) {
            throw new IllegalStateException("Missing settings publication state");
        }
        if (!force && SettingConst.PUBLISHED.equals(status) && snapshotsAvailable()) {
            return;
        }
        boolean all = force || "PENDING".equals(status) || SettingConst.PUBLISHED.equals(status);
        if (all || "POLICY".equals(status)) {
            publishPolicy();
        }
        if (all || "LANGUAGE".equals(status)) {
            publishTranslations();
        }
        WebSocketMessageDTO event = new WebSocketMessageDTO();
        event.setMode(MessageEnum.WsPushMode.BROADCAST);
        event.setType(MessageConst.SETTINGS_CHANGED);
        event.setPayload(Map.of());
        event.setTimestamp(System.currentTimeMillis());
        redis.convertAndSend(MessageConst.WEBSOCKET_REDIS_TOPIC, JSON.toJSONString(event));
        publication.published();
    }

    private void publishPolicy() {
        IpWhitelistPolicy policy = new IpWhitelistPolicy();
        var enabled = quickCodeDao.selectByCode(SettingConst.IP_WHITELIST_ENABLED_CODE);
        if (enabled == null || !Integer.valueOf(1).equals(enabled.getStatus()) || !"BOOLEAN".equals(enabled.getValueType())
                || (!"true".equals(enabled.getValue()) && !"false".equals(enabled.getValue()))) {
            throw new IllegalStateException("IP policy parameter is missing or invalid");
        }
        policy.setEnabled("true".equals(enabled.getValue()));
        policy.setNetworks(ipDao.selectEnabledList().stream()
                .map(item -> IpNetwork.parse(item.getIpAddress()).toCidr()).distinct().toList());
        if (!redis.vSet(IpWhitelistPolicy.REDIS_KEY, JSON.toJSONString(policy))) {
            throw new IllegalStateException("IP policy publication failed");
        }
    }

    private void publishTranslations() {
        TranslationSnapshot translations = buildTranslations();
        String translationJson = JSON.toJSONString(translations);
        if (translationJson.getBytes(StandardCharsets.UTF_8).length > SettingConst.MAX_SNAPSHOT_BYTES) {
            throw new IllegalStateException("Translation bundle exceeds publication limit");
        }
        if (!redis.vSet(TranslationSnapshot.REDIS_KEY, translationJson)) {
            throw new IllegalStateException("Translations publication failed");
        }
    }

    private boolean snapshotsAvailable() {
        try {
            return validSnapshot((String) redis.vGet(IpWhitelistPolicy.REDIS_KEY), this::validPolicy)
                    && validSnapshot((String) redis.vGet(TranslationSnapshot.REDIS_KEY), this::validTranslations);
        } catch (SerializationException | ClassCastException failure) {
            return false;
        }
    }

    private boolean validSnapshot(String json, Predicate<Map<?, ?>> validator) {
        try {
            return json != null && mapper.readValue(json, Object.class) instanceof Map<?, ?> snapshot
                    && validator.test(snapshot);
        } catch (JsonProcessingException | IllegalArgumentException failure) {
            return false;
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
                && snapshot.get("languageNames") instanceof Map<?, ?> names
                && locales.stream().allMatch(code -> names.get(code) instanceof String name && !name.isBlank())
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
     * @return 最新的前后端分类翻译快照
     */
    private TranslationSnapshot buildTranslations() {
        TranslationSnapshot snapshot = new TranslationSnapshot();
        LanguageQO query = new LanguageQO();
        query.setOrgId(PlatformSettings.SCOPE);
        var languages = languageDao.selectByQO(query).stream()
                .filter(item -> Integer.valueOf(1).equals(item.getStatus())).toList();
        if (languages.stream().noneMatch(item -> "zh_CN".equals(item.getLanguageCode()))
                || languages.stream().filter(item -> Integer.valueOf(1).equals(item.getDefaultFlag())).count() != 1) {
            throw new IllegalStateException("The baseline language and exactly one active default language are required");
        }
        Map<String, String> languageNames = new LinkedHashMap<>();
        for (var language : languages) {
            String code = language.getLanguageCode().replace('-', '_');
            String label = language.getLanguageName();
            if (label == null || label.isBlank()) {
                label = language.getNativeName();
            }
            languageNames.put(code, label == null || label.isBlank() ? code : label.trim());
        }
        snapshot.setLocales(List.copyOf(languageNames.keySet()));
        snapshot.setLanguageNames(languageNames);
        snapshot.setDefaultLocale(languages.stream().filter(item -> Integer.valueOf(1).equals(item.getDefaultFlag()))
                .map(item -> item.getLanguageCode().replace('-', '_')).findFirst().orElse("zh_CN"));
        Map<String, Map<String, String>> front = new LinkedHashMap<>();
        Map<String, Map<String, String>> back = new LinkedHashMap<>();
        var entries = messageDao.selectPublishedResources();
        if (entries.size() > SettingConst.MAX_TRANSLATION_ENTRIES) {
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
