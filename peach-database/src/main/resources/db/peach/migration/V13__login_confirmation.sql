-- 已有自定义文案保留，发布确认登录提示。
START TRANSACTION;

INSERT INTO PEACH_MULTI_MESSAGE (ID, MESSAGE_KEY, LOCALE, MODULE_CODE, MESSAGE_TYPE, USAGE_SCOPE, MESSAGE_CONTENT, STATUS, ORG_ID, IS_DELETE) VALUES
    (MD5('platform-setting:zh_CN:ui.login.replace.title'), 'ui.login.replace.title', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '确认登录', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.login.replace.title'), 'ui.login.replace.title', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Confirm sign-in', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.login.replace.prompt'), 'ui.login.replace.prompt', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '检测到当前账号正在其他设备登录，继续登录会使对方强制退出，是否继续登录？', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.login.replace.prompt'), 'ui.login.replace.prompt', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'This account is signed in on another device. Continuing will sign out the other device. Continue?', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.login.replace.continue'), 'ui.login.replace.continue', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '继续登录', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.login.replace.continue'), 'ui.login.replace.continue', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Continue', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.login.replace.cancel'), 'ui.login.replace.cancel', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '取消', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.login.replace.cancel'), 'ui.login.replace.cancel', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Cancel', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.login.replace.expired'), 'ui.login.replace.expired', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '登录确认已失效，请重新登录。', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.login.replace.expired'), 'ui.login.replace.expired', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Confirmation expired. Sign in again.', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:Another session is active'), 'Another session is active', 'zh_CN', 'COMMON', 'RESPONSE', 'BACKEND', '当前账号已在其他设备登录，请确认是否继续。', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:Another session is active'), 'Another session is active', 'en_US', 'COMMON', 'RESPONSE', 'BACKEND', 'This account is signed in on another device. Confirm to continue.', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:Login confirmation expired'), 'Login confirmation expired', 'zh_CN', 'COMMON', 'RESPONSE', 'BACKEND', '登录确认已失效，请重新登录。', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:Login confirmation expired'), 'Login confirmation expired', 'en_US', 'COMMON', 'RESPONSE', 'BACKEND', 'Confirmation expired. Sign in again.', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:Login confirmation unavailable'), 'Login confirmation unavailable', 'zh_CN', 'COMMON', 'RESPONSE', 'BACKEND', '暂时无法确认登录，请稍后重试。', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:Login confirmation unavailable'), 'Login confirmation unavailable', 'en_US', 'COMMON', 'RESPONSE', 'BACKEND', 'Sign-in confirmation is unavailable. Try again later.', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:Session replaced'), 'Session replaced', 'zh_CN', 'COMMON', 'RESPONSE', 'BACKEND', '当前账号已在其他设备登录。', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:Session replaced'), 'Session replaced', 'en_US', 'COMMON', 'RESPONSE', 'BACKEND', 'This account has signed in elsewhere.', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:presentation.确认替换已有会话时原样提交的一次性凭证'), 'presentation.确认替换已有会话时原样提交的一次性凭证', 'zh_CN', 'COMMON', 'RESPONSE', 'BACKEND', '确认替换已有会话时原样提交的一次性凭证', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:presentation.确认替换已有会话时原样提交的一次性凭证'), 'presentation.确认替换已有会话时原样提交的一次性凭证', 'en_US', 'COMMON', 'RESPONSE', 'BACKEND', 'One-time confirmation ID to resubmit when replacing the active session.', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:presentation.已有在线会话时返回 LOGIN_CONFIRM_REQUIRED。确认后在 60 秒内携带 confirmationId 和原请求再次提交。'), 'presentation.已有在线会话时返回 LOGIN_CONFIRM_REQUIRED。确认后在 60 秒内携带 confirmationId 和原请求再次提交。', 'zh_CN', 'COMMON', 'RESPONSE', 'BACKEND', '已有在线会话时返回 LOGIN_CONFIRM_REQUIRED。确认后在 60 秒内携带 confirmationId 和原请求再次提交。', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:presentation.已有在线会话时返回 LOGIN_CONFIRM_REQUIRED。确认后在 60 秒内携带 confirmationId 和原请求再次提交。'), 'presentation.已有在线会话时返回 LOGIN_CONFIRM_REQUIRED。确认后在 60 秒内携带 confirmationId 和原请求再次提交。', 'en_US', 'COMMON', 'RESPONSE', 'BACKEND', 'If LOGIN_CONFIRM_REQUIRED is returned, confirm and resend the original request with confirmationId within 60 seconds.', 1, 'PLATFORM', 0)
ON DUPLICATE KEY UPDATE ID = ID;

UPDATE PEACH_SETTING_REVISION
SET REVISION = REVISION + 1, PUBLISH_STATUS = 'PENDING', MODIFY_TIME = DATE_FORMAT(NOW(), '%Y-%m-%d %H:%i:%s')
WHERE ID = 'PLATFORM' AND COALESCE(IS_DELETE, 0) = 0;

COMMIT;
