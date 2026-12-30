package com.peach.setting.common.constant;

/**
 * setting 模块常量。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 20:35
 */
public final class SettingConst {

    public static final String IP_WHITELIST_ENABLED_CODE = "GATEWAY_IP_WHITELIST_ENABLED";
    public static final String PUBLISHED = "PUBLISHED";
    public static final String REVISION_FIELD = "revision";
    public static final int MAX_TRANSLATION_ENTRIES = 10_000;
    public static final int MAX_SNAPSHOT_BYTES = 2_000_000;

    private SettingConst() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 设置模块在平台中的编码。
     */
    public static final String MODULE_CODE = "SETTING";

    /**
     * 字典类型的缓存名称。
     */
    public static final String CACHE_DICT_TYPE = "setting:dict:type";

    /**
     * 字典项的缓存名称。
     */
    public static final String CACHE_DICT_ITEM = "setting:dict:item";

    /**
     * 值集定义的缓存名称。
     */
    public static final String CACHE_VALUE_SET = "setting:value:set";

    /**
     * 值集明细的缓存名称。
     */
    public static final String CACHE_VALUE_SET_ITEM = "setting:value:set:item";

    /**
     * 语言配置的缓存名称。
     */
    public static final String CACHE_LANGUAGE = "setting:language";

    /**
     * 多语言消息的缓存名称。
     */
    public static final String CACHE_MESSAGE = "setting:message";

    /**
     * 通知公告的缓存名称。
     */
    public static final String CACHE_NOTICE = "setting:notice";

    /**
     * 网关读取地址白名单的缓存键。
     */
    public static final String GATEWAY_IP_WHITELIST_KEY = "peach:gateway:risk-control:whitelist-ip";

    /**
     * 暂存已读回执的待处理列表。
     */
    public static final String NOTICE_READ_PENDING_LIST = "setting:notice:read:pending:list";

    /**
     * 已读回执去重键前缀。
     */
    public static final String NOTICE_READ_PENDING_KEY_PREFIX = "setting:notice:read:pending:{0}:{1}";

    /**
     * 待处理已读标记的有效秒数。
     */
    public static final long NOTICE_READ_PENDING_EXPIRE_SECONDS = 24 * 60 * 60L;
}
