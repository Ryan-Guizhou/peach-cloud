package com.peach.setting.service.support;

import com.alibaba.fastjson.JSON;
import com.peach.common.security.IpWhitelistPolicy;
import com.peach.common.util.IpNetwork;
import com.peach.common.util.language.TranslationSnapshot;
import com.peach.setting.dao.MultiMessageDao;
import com.peach.setting.dao.LanguageDao;
import com.peach.setting.qo.LanguageQO;
import java.util.LinkedHashMap;
import com.peach.setting.dao.SettingRevisionDao;
import com.peach.setting.dao.IpWhitelistDao;
import com.peach.setting.dao.QuickCodeDao;
import com.peach.message.dto.WebSocketMessageDTO;
import com.peach.message.common.enums.MessageEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Isolation;
import java.util.List;
import java.util.Map;

/**
 * 发布已提交配置快照，Redis 故障保留数据库待发布状态。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:34
 */
@Service
@RequiredArgsConstructor
public class SettingRevisionPublisher {
    /** 单键原子发布，拒绝旧版本覆盖并允许修复损坏的缓存。 */
    private static final DefaultRedisScript<Long> PUBLISH = new DefaultRedisScript<>(
            "local old=redis.call('GET',KEYS[1]); "
            + "if old then local ok,value=pcall(cjson.decode,old); "
            + "if ok and type(value)=='table' and tonumber(value.revision) "
            + "and tonumber(value.revision)>tonumber(ARGV[1]) then return 0 end end; "
            + "redis.call('SET',KEYS[1],ARGV[2]); return 1", Long.class);
    private final SettingRevisionDao revisionDao;
    private final IpWhitelistDao ipDao;
    private final QuickCodeDao quickCodeDao;
    private final MultiMessageDao messageDao;
    private final LanguageDao languageDao;
    private final StringRedisTemplate redis;

    /** 独立事务避免提交回调的数据库写入悬挂在已提交事务上。 */
    @Transactional(propagation = Propagation.REQUIRES_NEW, isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void publish() {
        publishSnapshot(false);
    }

    /** 启动或人工预热时重建快照，修复缺失或损坏的同版本缓存。 */
    @Transactional(propagation = Propagation.REQUIRES_NEW, isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void forcePublish() {
        publishSnapshot(true);
    }

    /** 构造完整快照后发布；数据库变化或资源超限时拒绝本次发布。 */
    private void publishSnapshot(boolean force) {
        long version = revisionDao.selectVersion();
        if (!force && "PUBLISHED".equals(revisionDao.selectPublishStatus())
                && isCurrent(IpWhitelistPolicy.REDIS_KEY, version)
                && isCurrent(TranslationSnapshot.REDIS_KEY, version)) {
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
        if (version != revisionDao.selectVersion()) {
            throw new IllegalStateException("Settings changed during publication; retry publication");
        }
        String translationJson = JSON.toJSONString(translations);
        if (translationJson.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 2_000_000) {
            throw new IllegalStateException("Translation bundle exceeds publication limit");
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
        redis.convertAndSend("peach:message:websocket:push", JSON.toJSONString(event));
        revisionDao.markPublished(version);
    }

    /** 只在Redis中确有相同发布版本时跳过重建，不把键存在当作版本正确。 */
    private boolean isCurrent(String key, long version) {
        String json = redis.opsForValue().get(key);
        if (json == null) {
            return false;
        }
        try {
            var snapshot = JSON.parseObject(json);
            return snapshot != null && snapshot.getLongValue("revision") == version;
        } catch (com.alibaba.fastjson.JSONException exception) {
            return false;
        }
    }

    /**
     * 从启用语言和可发布资源构造快照，基线或默认语言无效时拒绝发布。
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
