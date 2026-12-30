-- 品牌与版权配置。
-- 仅新增快码参数与专用管理入口，不新增表，沿用现有 PEACH_QUICK_CODE 与发布版本链路。
-- 参数允许匿名读取，供登录页与控制台渲染标识和页脚；不存放图片二进制或任何凭据。
-- Apply after V9 (login settings). Reserve F0035, M0040 and RT0035. Stop on a conflicting allocation.
START TRANSACTION;

INSERT INTO PEACH_QUICK_CODE (ID, CODE, NAME, MODULE_CODE, VALUE_TYPE, PARAM_VALUE, DEFAULT_VALUE, PUBLIC_FLAG, STATUS, IS_DELETE)
VALUES
('setting-brand-logo', 'BRAND_CONFIG.LOGO_URL', '品牌标识', 'BRAND_CONFIG', 'STRING', '', '', 1, 1, 0),
('setting-brand-logo-dark', 'BRAND_CONFIG.LOGO_DARK_URL', '深色主题品牌标识', 'BRAND_CONFIG', 'STRING', '', '', 1, 1, 0),
('setting-brand-favicon', 'BRAND_CONFIG.FAVICON_URL', '浏览器页签图标', 'BRAND_CONFIG', 'STRING', '', '', 1, 1, 0),
('setting-brand-copyright', 'BRAND_CONFIG.COPYRIGHT_TEXT', '版权信息', 'BRAND_CONFIG', 'STRING', '', '', 1, 1, 0),
('setting-brand-icp', 'BRAND_CONFIG.ICP_LICENSE', '备案号', 'BRAND_CONFIG', 'STRING', '', '', 1, 1, 0)
ON DUPLICATE KEY UPDATE CODE = CODE;

INSERT INTO PEACH_FUNCTION (FUNC_ID, FUNC_CODE, PARENT_FUNC_CODE, FUNC_NAME, FUNC_DESC, FUNC_URL, FUNC_SEQ,
                            FUNC_TYPE, IS_MENU, IS_AUTHORIZE, IS_DISABLE, IS_DELETE)
SELECT MD5('setting:brand-settings'), 'F0035', 'F0001', '品牌设置', '全平台标识与版权配置', '/brand-settings', '001018',
       'MENU', 1, 1, 0, 0
WHERE NOT EXISTS (SELECT 1 FROM PEACH_FUNCTION WHERE FUNC_CODE = 'F0035' AND FUNC_URL = '/brand-settings');

INSERT INTO PEACH_MENU (MENU_ID, MENU_NAME, MENU_CODE, IS_LEAF, MENU_URL, PARENT_MENU_ID, MENU_LEVEL,
                        SORT_NO, MENU_SEQ, OPEN_MODE, SUBCOUNT, FUNC_CODE, IS_DELETE, IS_DISABLE, IS_SHOW, SF_BLANK, MENU_ICON)
SELECT MD5('menu:brand-settings'), '品牌设置', 'M0040', 1, '/brand-settings', parent.MENU_ID, '2',
       '18', '001018', 'SELF', '0', 'F0035', 0, 0, 1, 0, 'BgColors'
FROM PEACH_MENU parent WHERE parent.FUNC_CODE = 'F0001' AND COALESCE(parent.IS_DELETE, 0) = 0
AND NOT EXISTS (SELECT 1 FROM PEACH_MENU WHERE MENU_CODE = 'M0040' AND FUNC_CODE = 'F0035' AND MENU_URL = '/brand-settings');

INSERT INTO PEACH_ROUTER (ROUTER_ID, ROUTER_CODE, ROUTER_NAME, ROUTER_URL, FUNC_CODE, FILE_PATH,
                          IS_AUTH, IS_CACHE, MODULE_CODE, ROUTER_LEVEL)
SELECT MD5('router:brand-settings'), 'RT0035', '品牌设置', '/brand-settings', 'F0035', 'setting/brand-settings', 1, 0, 'setting', 2
WHERE NOT EXISTS (SELECT 1 FROM PEACH_ROUTER WHERE ROUTER_CODE = 'RT0035' AND FUNC_CODE = 'F0035' AND ROUTER_URL = '/brand-settings');

INSERT INTO PEACH_CODE_ISSUED (CODE_TYPE, CODE_VALUE, SEQUENCE_VALUE, CREATED_TIME) VALUES
('FUNCTION', 'F0035', 35, NOW()), ('MENU', 'M0040', 40, NOW()), ('ROUTER', 'RT0035', 35, NOW())
ON DUPLICATE KEY UPDATE CODE_VALUE = CODE_VALUE;

UPDATE PEACH_CODE_RULE SET CURRENT_VALUE = GREATEST(CURRENT_VALUE,
    CASE CODE_TYPE WHEN 'FUNCTION' THEN 35 WHEN 'MENU' THEN 40 WHEN 'ROUTER' THEN 35 END)
WHERE CODE_TYPE IN ('FUNCTION', 'MENU', 'ROUTER');

INSERT INTO PEACH_RESOURCE (RESOURCE_ID, FUNC_CODE, RESOURCE_TYPE, RESOURCE_CODE, RESOURCE_NAME, IS_DELETE) VALUES
(MD5('policy:brandSettings:view'), 'F0035', 'BUTTON', 'brandSettings:view', '查看品牌设置', 0),
(MD5('policy:brandSettings:update'), 'F0035', 'BUTTON', 'brandSettings:update', '保存品牌设置', 0),
(MD5('policy:GET:/api/setting/quickCode/brandPolicy'), 'F0035', 'API', 'GET:/api/setting/quickCode/brandPolicy', '读取品牌配置', 0),
(MD5('policy:POST:/api/setting/quickCode/brandPolicy'), 'F0035', 'API', 'POST:/api/setting/quickCode/brandPolicy', '修改品牌配置', 0)
ON DUPLICATE KEY UPDATE RESOURCE_ID = RESOURCE_ID;

-- 品牌配置允许匿名读取，因此单独登记公开读取接口，供登录页在未认证状态下调用。
INSERT INTO PEACH_RESOURCE (RESOURCE_ID, FUNC_CODE, RESOURCE_TYPE, RESOURCE_CODE, RESOURCE_NAME, IS_DELETE)
SELECT MD5('policy:GET:/api/setting/runtime/brandConfig'), 'F0035', 'API',
       'GET:/api/setting/runtime/brandConfig', '公开读取品牌配置', 0
WHERE NOT EXISTS (SELECT 1 FROM PEACH_RESOURCE WHERE RESOURCE_CODE = 'GET:/api/setting/runtime/brandConfig')
ON DUPLICATE KEY UPDATE RESOURCE_ID = RESOURCE_ID;

INSERT INTO PEACH_AUTH_FUNCTION (ID, ORG_ID, PARTY_CODE, PARTY_TYPE, FUNC_CODE, STATE, IS_DELETE)
SELECT MD5(CONCAT('admin-function:', r.ORG_ID, ':RL0001:F0035')), r.ORG_ID, r.ROLE_CODE, 'ROLE', 'F0035', 'ENABLE', 0
FROM PEACH_ROLE r JOIN PEACH_ORGANIZATION o ON o.ORG_ID = r.ORG_ID
WHERE r.ROLE_CODE = 'RL0001' AND r.ROLE_TYPE = 'SYSTEM'
AND COALESCE(r.IS_DELETE, 0) = 0 AND COALESCE(o.IS_DELETE, 0) = 0
ON DUPLICATE KEY UPDATE STATE = 'ENABLE', IS_DELETE = 0;

INSERT INTO PEACH_AUTH_RESOURCE (RESOURCE_ID, ORG_ID, PARTY_CODE, FUNC_CODE, OP_TYPE, RESOURCE_CODE, RESOURCE_NAME, IS_DELETE)
SELECT MD5(CONCAT('admin-resource:', af.ORG_ID, ':', af.PARTY_CODE, ':', d.FUNC_CODE, ':', d.RESOURCE_TYPE, ':', d.RESOURCE_CODE)),
       af.ORG_ID, af.PARTY_CODE, d.FUNC_CODE, d.RESOURCE_TYPE, d.RESOURCE_CODE, d.RESOURCE_NAME, 0
FROM PEACH_AUTH_FUNCTION af
JOIN PEACH_ROLE r ON r.ORG_ID = af.ORG_ID AND r.ROLE_CODE = af.PARTY_CODE
JOIN PEACH_RESOURCE d ON d.FUNC_CODE = af.FUNC_CODE
WHERE r.ROLE_CODE = 'RL0001' AND r.ROLE_TYPE = 'SYSTEM' AND af.PARTY_TYPE = 'ROLE'
AND af.STATE IN ('ENABLE', 'ENABLED') AND COALESCE(af.IS_DELETE, 0) = 0
AND COALESCE(r.IS_DELETE, 0) = 0 AND COALESCE(d.IS_DELETE, 0) = 0
AND (d.FUNC_CODE = 'F0035')
ON DUPLICATE KEY UPDATE IS_DELETE = 0;

INSERT INTO PEACH_MULTI_MESSAGE (ID, MESSAGE_KEY, LOCALE, MODULE_CODE, MESSAGE_TYPE, USAGE_SCOPE, MESSAGE_CONTENT, STATUS, ORG_ID, IS_DELETE) VALUES
    (MD5('platform-setting:zh_CN:menu.M0040'), 'menu.M0040', 'zh_CN', 'MENU', 'FRONTEND', 'FRONTEND', '品牌设置', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:menu.M0040'), 'menu.M0040', 'en_US', 'MENU', 'FRONTEND', 'FRONTEND', 'Brand settings', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.brand.logo'), 'ui.brand.logo', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '品牌标识', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.brand.logo'), 'ui.brand.logo', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Brand logo', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.brand.logoDark'), 'ui.brand.logoDark', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '深色主题标识', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.brand.logoDark'), 'ui.brand.logoDark', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Dark theme logo', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.brand.favicon'), 'ui.brand.favicon', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '页签图标', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.brand.favicon'), 'ui.brand.favicon', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Favicon', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.brand.copyright'), 'ui.brand.copyright', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '版权信息', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.brand.copyright'), 'ui.brand.copyright', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Copyright', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.brand.icp'), 'ui.brand.icp', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '备案号', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.brand.icp'), 'ui.brand.icp', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'License number', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.brand.hint'), 'ui.brand.hint', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '留空表示不展示该项', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.brand.hint'), 'ui.brand.hint', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Leave blank to hide this item', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.brand.saved'), 'ui.brand.saved', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '品牌设置已保存', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.brand.saved'), 'ui.brand.saved', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Brand settings saved', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.brand.save'), 'ui.brand.save', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '保存', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.brand.save'), 'ui.brand.save', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Save', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.brand.reset'), 'ui.brand.reset', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '还原', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.brand.reset'), 'ui.brand.reset', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Reset', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.brand.retry'), 'ui.brand.retry', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '重新加载', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.brand.retry'), 'ui.brand.retry', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Reload', 1, 'PLATFORM', 0)
ON DUPLICATE KEY UPDATE ID = ID;

UPDATE PEACH_SETTING_REVISION
SET REVISION = REVISION + 1, PUBLISH_STATUS = 'PENDING', MODIFY_TIME = DATE_FORMAT(NOW(), '%Y-%m-%d %H:%i:%s')
WHERE ID = 'PLATFORM' AND COALESCE(IS_DELETE, 0) = 0;

COMMIT;
