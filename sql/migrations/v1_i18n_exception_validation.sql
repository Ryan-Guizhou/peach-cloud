-- 补齐异常与校验文案：源码中已外发但未登记的多语言键。
-- 幂等：ID 由 MESSAGE_KEY 与 LOCALE 决定，重复执行不覆盖已有翻译。
START TRANSACTION;

-- 校验：通用字段范围（调度任务数值边界复用，避免各处自造文案）。
INSERT INTO PEACH_MULTI_MESSAGE (ID, MESSAGE_KEY, LOCALE, MODULE_CODE, MESSAGE_TYPE, USAGE_SCOPE, MESSAGE_CONTENT, STATUS, ORG_ID, IS_DELETE) VALUES
    (MD5('platform-setting:zh_CN:validation.field.range'), 'validation.field.range', 'zh_CN', 'COMMON', 'VALIDATION', 'BACKEND', '数值超出允许范围', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:validation.field.range'), 'validation.field.range', 'en_US', 'COMMON', 'VALIDATION', 'BACKEND', 'Value is outside the allowed range', 1, 'PLATFORM', 0)
ON DUPLICATE KEY UPDATE ID = ID;

-- 认证成功提示：登录、登出与验证码校验通过时由 LoginController 写入响应。
INSERT INTO PEACH_MULTI_MESSAGE (ID, MESSAGE_KEY, LOCALE, MODULE_CODE, MESSAGE_TYPE, USAGE_SCOPE, MESSAGE_CONTENT, STATUS, ORG_ID, IS_DELETE) VALUES
    (MD5('platform-setting:zh_CN:Login succeeded'), 'Login succeeded', 'zh_CN', 'AUTH', 'RESPONSE', 'BACKEND', '登录成功', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:Login succeeded'), 'Login succeeded', 'en_US', 'AUTH', 'RESPONSE', 'BACKEND', 'Login succeeded', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:Logout succeeded'), 'Logout succeeded', 'zh_CN', 'AUTH', 'RESPONSE', 'BACKEND', '退出成功', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:Logout succeeded'), 'Logout succeeded', 'en_US', 'AUTH', 'RESPONSE', 'BACKEND', 'Logout succeeded', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:Captcha verified'), 'Captcha verified', 'zh_CN', 'AUTH', 'RESPONSE', 'BACKEND', '验证通过', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:Captcha verified'), 'Captcha verified', 'en_US', 'AUTH', 'RESPONSE', 'BACKEND', 'Captcha verified', 1, 'PLATFORM', 0)
ON DUPLICATE KEY UPDATE ID = ID;

-- 网关补充提示：状态冲突、通用请求失败与网关自身兜底。
INSERT INTO PEACH_MULTI_MESSAGE (ID, MESSAGE_KEY, LOCALE, MODULE_CODE, MESSAGE_TYPE, USAGE_SCOPE, MESSAGE_CONTENT, STATUS, ORG_ID, IS_DELETE) VALUES
    (MD5('platform-setting:zh_CN:请求状态冲突，请确认后重试'), '请求状态冲突，请确认后重试', 'zh_CN', 'GATEWAY', 'EXCEPTION', 'BACKEND', '请求状态冲突，请确认后重试', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:请求状态冲突，请确认后重试'), '请求状态冲突，请确认后重试', 'en_US', 'GATEWAY', 'EXCEPTION', 'BACKEND', 'Request state conflict, confirm and retry', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:请求处理失败'), '请求处理失败', 'zh_CN', 'GATEWAY', 'EXCEPTION', 'BACKEND', '请求处理失败', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:请求处理失败'), '请求处理失败', 'en_US', 'GATEWAY', 'EXCEPTION', 'BACKEND', 'Request could not be processed', 1, 'PLATFORM', 0)
ON DUPLICATE KEY UPDATE ID = ID;

-- 站内信未登录提示：MessageController 直接写入响应。
INSERT INTO PEACH_MULTI_MESSAGE (ID, MESSAGE_KEY, LOCALE, MODULE_CODE, MESSAGE_TYPE, USAGE_SCOPE, MESSAGE_CONTENT, STATUS, ORG_ID, IS_DELETE) VALUES
    (MD5('platform-setting:zh_CN:当前用户未登录'), '当前用户未登录', 'zh_CN', 'MESSAGE', 'EXCEPTION', 'BACKEND', '当前用户未登录', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:当前用户未登录'), '当前用户未登录', 'en_US', 'MESSAGE', 'EXCEPTION', 'BACKEND', 'The current user is not signed in', 1, 'PLATFORM', 0)
ON DUPLICATE KEY UPDATE ID = ID;

-- 服务间调用降级提示：openfeign 统一异常处理器与 Sentinel 阻断。
INSERT INTO PEACH_MULTI_MESSAGE (ID, MESSAGE_KEY, LOCALE, MODULE_CODE, MESSAGE_TYPE, USAGE_SCOPE, MESSAGE_CONTENT, STATUS, ORG_ID, IS_DELETE) VALUES
    (MD5('platform-setting:zh_CN:服务熔断降级，请稍后重试'), '服务熔断降级，请稍后重试', 'zh_CN', 'COMMON', 'EXCEPTION', 'BACKEND', '服务熔断降级，请稍后重试', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:服务熔断降级，请稍后重试'), '服务熔断降级，请稍后重试', 'en_US', 'COMMON', 'EXCEPTION', 'BACKEND', 'Service is degraded, try again later', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:上传文件过大，请改用直传方案'), '上传文件过大，请改用直传方案', 'zh_CN', 'COMMON', 'EXCEPTION', 'BACKEND', '上传文件过大，请改用直传方案', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:上传文件过大，请改用直传方案'), '上传文件过大，请改用直传方案', 'en_US', 'COMMON', 'EXCEPTION', 'BACKEND', 'Uploaded file is too large, use direct upload instead', 1, 'PLATFORM', 0)
ON DUPLICATE KEY UPDATE ID = ID;

-- 调度租约过期：执行记录错误摘要，前端按原文展示。
INSERT INTO PEACH_MULTI_MESSAGE (ID, MESSAGE_KEY, LOCALE, MODULE_CODE, MESSAGE_TYPE, USAGE_SCOPE, MESSAGE_CONTENT, STATUS, ORG_ID, IS_DELETE) VALUES
    (MD5('platform-setting:zh_CN:Executor lease expired'), 'Executor lease expired', 'zh_CN', 'SCHEDULED', 'EXCEPTION', 'BACKEND', '执行器租约已过期', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:Executor lease expired'), 'Executor lease expired', 'en_US', 'SCHEDULED', 'EXCEPTION', 'BACKEND', 'Executor lease expired', 1, 'PLATFORM', 0)
ON DUPLICATE KEY UPDATE ID = ID;


UPDATE PEACH_SETTING_REVISION
SET REVISION = REVISION + 1, PUBLISH_STATUS = 'PENDING', MODIFY_TIME = DATE_FORMAT(NOW(), '%Y-%m-%d %H:%i:%s')
WHERE ID = 'PLATFORM' AND COALESCE(IS_DELETE, 0) = 0;

COMMIT;
