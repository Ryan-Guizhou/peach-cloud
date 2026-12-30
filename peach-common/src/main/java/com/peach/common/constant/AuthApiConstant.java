package com.peach.common.constant;

/**
 * auth 服务接口路径。
 *
 * @Author Peach
 * @Version 1.0.0
 * @CreateTime 2026/12/29 00:00
 */
public final class AuthApiConstant {

    public static final String ROOT = "/auth";
    public static final String EXTERNAL_PREFIX = ServicePathConstant.AUTH_PATH_SERVICE;
    public static final String ROUTER_ROUTER_ID = "/router/{routerId}";
    public static final String ROLE_ROLE_ID = "/role/{roleId}";
    public static final String HEALTH = "/health";
    public static final String AUTH_FUNCTION_PREFIX = ROOT + "/authFunction";
    public static final String PAGE_LIST = "/pageList";
    public static final String SAVE_ROLE_FUNCTIONS = "/saveRoleFunctions";
    public static final String AUTH_LOG_PREFIX = ROOT + "/authLog";
    public static final String AUTH_PARTY_PREFIX = ROOT + "/authParty";
    public static final String LIST_USER_ROLES = "/listUserRoles";
    public static final String SAVE_USER_ROLES = "/saveUserRoles";
    public static final String AUTH_RESOURCE_PREFIX = ROOT + "/authResource";
    public static final String SAVE_ROLE_RESOURCES = "/saveRoleResources";
    public static final String DASHBOARD_PREFIX = ROOT + "/dashboard";
    public static final String VISIT = "/visit";
    public static final String ORGANIZATION = "/organization";
    public static final String GLOBAL = "/global";
    public static final String FILE_PREFIX = ROOT + "/file";
    public static final String UPLOAD = "/upload";
    public static final String URL = "/url";
    public static final String SHA256 = "/sha256";
    public static final String DELETE = "/delete";
    public static final String FUNCTION_PREFIX = ROOT + "/function";
    public static final String LIST = "/list";
    public static final String SELECT_BY_ID = "/selectById";
    public static final String ADD = "/add";
    public static final String DEL_BY_ID = "/delById";
    public static final String UPDATE = "/update";
    public static final String LOGIN = "/login";
    public static final String SWITCH_CONTEXT = "/switchContext";
    public static final String RSA_PUBLIC_KEY = "/rsa-public-key";
    public static final String LOGOUT = "/logout";
    public static final String FORGET = "/forget";
    public static final String RESET = "/reset";
    public static final String CHANGE_PASSWORD = "/changePassword";
    public static final String CHANGE_INFO = "/changeInfo";
    public static final String CHANGE_AVATAR = "/changeAvatar";
    public static final String INIT = "/init";
    public static final String PREVIEW_CAPTCHA = "/previewCaptcha";
    public static final String GET_CAPTCHA = "/getCaptcha";
    public static final String CHECK_CAPTCHA = "/checkCaptcha";
    public static final String LOGIN_LOG_PREFIX = ROOT + "/loginLog";
    public static final String MENU_PREFIX = ROOT + "/menu";
    public static final String ORGANIZATION_PREFIX = ROOT + "/organization";
    public static final String RESOURCE_PREFIX = ROOT + "/resource";
    public static final String ROLE_PREFIX = ROOT + "/role";
    public static final String WORKSPACE = "/workspace";
    public static final String MEMBERS = "/members";
    public static final String SAVE_GRANTS = "/saveGrants";
    public static final String CALIBRATE = "/calibrate";
    public static final String SAVE_MEMBERS = "/saveMembers";
    public static final String SAVE_DEFAULT = "/saveDefault";
    public static final String ROUTER_PREFIX = ROOT + "/router";
    public static final String UPDATE_RELATIVE = "update";
    public static final String USER_PREFIX = ROOT + "/user";
    public static final String OPER_LOG_PREFIX = ROOT + "/operLog";
    public static final String PROFILE_PREFIX = ROOT + "/profile";
    public static final String BASIC = "/basic";
    public static final String AVATAR = "/avatar";
    public static final String AVATAR_AVATAR_HISTORY_ID_SELECT = "/avatar/{avatarHistoryId}/select";

    private AuthApiConstant() {
    }
}
