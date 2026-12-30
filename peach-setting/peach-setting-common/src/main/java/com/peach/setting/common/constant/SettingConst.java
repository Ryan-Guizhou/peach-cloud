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
