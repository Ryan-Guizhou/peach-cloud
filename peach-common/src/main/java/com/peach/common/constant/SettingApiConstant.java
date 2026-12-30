package com.peach.common.constant;

/**
 * setting 服务接口路径。
 *
 * @Author Peach
 * @Version 1.0.0
 * @CreateTime 2026/12/29 00:00
 */
public final class SettingApiConstant {

    public static final String ROOT = "/setting";
    public static final String EXTERNAL_PREFIX = ServicePathConstant.SETTING_PATH_SERVICE;
    public static final String HEALTH = "/health";
    public static final String VALUE_SET_SEGMENT = "/valueSet";
    public static final String ITEM_LIST = "/item/list";
    public static final String ITEM_LIST_VALUE_SET_CODE = ITEM_LIST + "/{valueSetCode}";
    public static final String RUNTIME_SEGMENT = "/runtime";
    public static final String VERSION = "/version";
    public static final String MULTI_MESSAGE_PREFIX = ROOT + "/multiMessage";
    public static final String DICT_PREFIX = ROOT + "/dict";
    public static final String TYPE_PAGE_LIST = "/type/pageList";
    public static final String TYPE_SELECT_BY_ID_ID = "/type/selectById/{id}";
    public static final String TYPE_SAVE = "/type/save";
    public static final String TYPE_UPDATE = "/type/update";
    public static final String TYPE_DELETE = "/type/delete";
    public static final String ITEM_PAGE_LIST = "/item/pageList";
    public static final String ITEM_SELECT_BY_ID_ID = "/item/selectById/{id}";
    public static final String ITEM_LIST_DICT_CODE = ITEM_LIST + "/{dictCode}";
    public static final String ITEM_SAVE = "/item/save";
    public static final String ITEM_UPDATE = "/item/update";
    public static final String ITEM_DELETE = "/item/delete";
    public static final String IP_WHITELIST_PREFIX = ROOT + "/ipWhitelist";
    public static final String POLICY = "/policy";
    public static final String PAGE_LIST = "/pageList";
    public static final String SELECT_BY_ID_ID = "/selectById/{id}";
    public static final String SAVE = "/save";
    public static final String UPDATE = "/update";
    public static final String DELETE = "/delete";
    public static final String WARM_UP = "/warmUp";
    public static final String LANGUAGE_PAGE_LIST = "/language/pageList";
    public static final String LANGUAGE_SELECT_BY_ID_ID = "/language/selectById/{id}";
    public static final String LANGUAGE_SAVE = "/language/save";
    public static final String LANGUAGE_UPDATE = "/language/update";
    public static final String LANGUAGE_DELETE = "/language/delete";
    public static final String MESSAGE_PAGE_LIST = "/message/pageList";
    public static final String MESSAGE_SELECT_BY_ID_ID = "/message/selectById/{id}";
    public static final String MESSAGE_LIST_MESSAGE_KEY = "/message/list/{messageKey}";
    public static final String MESSAGE_SAVE = "/message/save";
    public static final String MESSAGE_UPDATE = "/message/update";
    public static final String MESSAGE_DELETE = "/message/delete";
    public static final String NOTICE_PREFIX = ROOT + "/notice";
    public static final String PUBLISH = "/publish";
    public static final String REVOKE_ID = "/revoke/{id}";
    public static final String READ_NOTICE_CODE_USER_ID = "/read/{noticeCode}/{userId}";
    public static final String MESSAGE_READ_ID = "/message/read/{id}";
    public static final String NOTICE_PUBLICATION_PREFIX = NOTICE_PREFIX + "/publication";
    public static final String UNREAD_COUNT = "/unreadCount";
    public static final String HISTORY = "/history";
    public static final String INBOX = "/inbox";
    public static final String DETAIL = "/detail";
    public static final String READ = "/read";
    public static final String RECIPIENTS = "/recipients";
    public static final String AUDIENCE = "/audience";
    public static final String OPTIONS = "/options";
    public static final String OPTION_PAGE = "/optionPage";
    public static final String QUICK_CODE_PREFIX = ROOT + "/quickCode";
    public static final String LOGIN_POLICY = "/loginPolicy";
    public static final String BRAND_POLICY = "/brandPolicy";
    public static final String BRAND_CONFIG = "/brandConfig";
    public static final String SELECT_BY_ID = "/selectById";
    public static final String ADD = "/add";
    public static final String DEL_BY_ID = "/delById";
    public static final String RUNTIME_PREFIX = ROOT + RUNTIME_SEGMENT;
    public static final String FRONTEND = "/frontend";
    public static final String VALUE_SET_PREFIX = ROOT + VALUE_SET_SEGMENT;
    public static final String RESOLVE = "/resolve";

    private SettingApiConstant() {
    }
}
