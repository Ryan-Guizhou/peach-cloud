CREATE TABLE IF NOT EXISTS PEACH_STORAGE_REVISION (
    ORG_ID VARCHAR(32) NOT NULL COMMENT '机构ID',
    REVISION BIGINT NOT NULL COMMENT '存储目录版本',
    PRIMARY KEY (ORG_ID)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='按机构隔离的存储目录版本';

-- Apply after v1_platform_settings and v1_administrator_authorization.
-- Reserve F0034, M0039 and RT0034. Stop on a conflicting allocation.
START TRANSACTION;

INSERT INTO PEACH_FUNCTION (FUNC_ID, FUNC_CODE, PARENT_FUNC_CODE, FUNC_NAME, FUNC_DESC, FUNC_URL, FUNC_SEQ,
                            FUNC_TYPE, IS_MENU, IS_AUTHORIZE, IS_DISABLE, IS_DELETE)
SELECT MD5('setting:login-settings'), 'F0034', 'F0001', '登录设置', '全局登录验证码设置', '/login-settings', '001017',
       'MENU', 1, 1, 0, 0
WHERE NOT EXISTS (SELECT 1 FROM PEACH_FUNCTION WHERE FUNC_CODE = 'F0034' AND FUNC_URL = '/login-settings');

INSERT INTO PEACH_MENU (MENU_ID, MENU_NAME, MENU_CODE, IS_LEAF, MENU_URL, PARENT_MENU_ID, MENU_LEVEL,
                        SORT_NO, MENU_SEQ, OPEN_MODE, SUBCOUNT, FUNC_CODE, IS_DELETE, IS_DISABLE, IS_SHOW, SF_BLANK, MENU_ICON)
SELECT MD5('menu:login-settings'), '登录设置', 'M0039', 1, '/login-settings', parent.MENU_ID, '2',
       '17', '001017', 'SELF', '0', 'F0034', 0, 0, 1, 0, 'Safety'
FROM PEACH_MENU parent WHERE parent.FUNC_CODE = 'F0001' AND COALESCE(parent.IS_DELETE, 0) = 0
AND NOT EXISTS (SELECT 1 FROM PEACH_MENU WHERE MENU_CODE = 'M0039' AND FUNC_CODE = 'F0034' AND MENU_URL = '/login-settings');

INSERT INTO PEACH_ROUTER (ROUTER_ID, ROUTER_CODE, ROUTER_NAME, ROUTER_URL, FUNC_CODE, FILE_PATH,
                          IS_AUTH, IS_CACHE, MODULE_CODE, ROUTER_LEVEL)
SELECT MD5('router:login-settings'), 'RT0034', '登录设置', '/login-settings', 'F0034', 'setting/login-settings', 1, 0, 'setting', 2
WHERE NOT EXISTS (SELECT 1 FROM PEACH_ROUTER WHERE ROUTER_CODE = 'RT0034' AND FUNC_CODE = 'F0034' AND ROUTER_URL = '/login-settings');

INSERT INTO PEACH_CODE_ISSUED (CODE_TYPE, CODE_VALUE, SEQUENCE_VALUE, CREATED_TIME) VALUES
('FUNCTION', 'F0034', 34, NOW()), ('MENU', 'M0039', 39, NOW()), ('ROUTER', 'RT0034', 34, NOW())
ON DUPLICATE KEY UPDATE CODE_VALUE = CODE_VALUE;

UPDATE PEACH_CODE_RULE SET CURRENT_VALUE = GREATEST(CURRENT_VALUE,
    CASE CODE_TYPE WHEN 'FUNCTION' THEN 34 WHEN 'MENU' THEN 39 WHEN 'ROUTER' THEN 34 END)
WHERE CODE_TYPE IN ('FUNCTION', 'MENU', 'ROUTER');

INSERT INTO PEACH_RESOURCE (RESOURCE_ID, FUNC_CODE, RESOURCE_TYPE, RESOURCE_CODE, RESOURCE_NAME, IS_DELETE) VALUES
(MD5('policy:loginSettings:view'), 'F0034', 'BUTTON', 'loginSettings:view', '查看登录设置', 0),
(MD5('policy:loginSettings:update'), 'F0034', 'BUTTON', 'loginSettings:update', '保存登录设置', 0),
(MD5('policy:GET:/api/setting/quickCode/loginPolicy'), 'F0034', 'API', 'GET:/api/setting/quickCode/loginPolicy', '读取登录策略', 0),
(MD5('policy:POST:/api/setting/quickCode/loginPolicy'), 'F0034', 'API', 'POST:/api/setting/quickCode/loginPolicy', '修改登录策略', 0),
(MD5('policy:POST:/api/auth/previewCaptcha'), 'F0034', 'API', 'POST:/api/auth/previewCaptcha', '预览验证码', 0)
ON DUPLICATE KEY UPDATE RESOURCE_ID = RESOURCE_ID;

INSERT INTO PEACH_AUTH_FUNCTION (ID, ORG_ID, PARTY_CODE, PARTY_TYPE, FUNC_CODE, STATE, IS_DELETE)
SELECT MD5(CONCAT('admin-function:', r.ORG_ID, ':RL0001:F0034')), r.ORG_ID, r.ROLE_CODE, 'ROLE', 'F0034', 'ENABLE', 0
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
AND (d.FUNC_CODE = 'F0034')
ON DUPLICATE KEY UPDATE IS_DELETE = 0;

INSERT INTO PEACH_MULTI_MESSAGE (ID, MESSAGE_KEY, LOCALE, MODULE_CODE, MESSAGE_TYPE, USAGE_SCOPE, MESSAGE_CONTENT, STATUS, ORG_ID, IS_DELETE) VALUES
    (MD5('platform-setting:zh_CN:menu.M0039'), 'menu.M0039', 'zh_CN', 'MENU', 'FRONTEND', 'FRONTEND', '登录设置', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:menu.M0039'), 'menu.M0039', 'en_US', 'MENU', 'FRONTEND', 'FRONTEND', 'Login settings', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.login.enable'), 'ui.login.enable', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '启用登录验证码', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.login.enable'), 'ui.login.enable', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Require a captcha at sign-in', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.login.slider'), 'ui.login.slider', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '滑块拼图', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.login.slider'), 'ui.login.slider', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Slider puzzle', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.login.click'), 'ui.login.click', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '文字点选', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.login.click'), 'ui.login.click', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Select characters', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.login.preview'), 'ui.login.preview', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '预览验证码', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.login.preview'), 'ui.login.preview', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Preview captcha', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.login.save'), 'ui.login.save', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '保存配置', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.login.save'), 'ui.login.save', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Save settings', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.login.saved'), 'ui.login.saved', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '登录设置已保存', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.login.saved'), 'ui.login.saved', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Login settings saved', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.login.cancel'), 'ui.login.cancel', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '取消', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.login.cancel'), 'ui.login.cancel', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Cancel', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.login.refresh'), 'ui.login.refresh', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '换一张', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.login.refresh'), 'ui.login.refresh', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Refresh', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.login.verify'), 'ui.login.verify', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '安全验证', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.login.verify'), 'ui.login.verify', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Security check', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.login.remember'), 'ui.login.remember', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '记住账号', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.login.remember'), 'ui.login.remember', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Remember account', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.login.retry'), 'ui.login.retry', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '重新加载', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.login.retry'), 'ui.login.retry', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Reload', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.login.expired'), 'ui.login.expired', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '登录已过期，请重新登录', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.login.expired'), 'ui.login.expired', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Session expired. Please sign in again.', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.login.reset'), 'ui.login.reset', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '重新选择', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.login.reset'), 'ui.login.reset', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Start over', 1, 'PLATFORM', 0)
ON DUPLICATE KEY UPDATE ID = ID;




UPDATE PEACH_SETTING_REVISION
SET REVISION = REVISION + 1, PUBLISH_STATUS = 'PENDING', MODIFY_TIME = DATE_FORMAT(NOW(), '%Y-%m-%d %H:%i:%s')
WHERE ID = 'PLATFORM' AND COALESCE(IS_DELETE, 0) = 0;

COMMIT;
