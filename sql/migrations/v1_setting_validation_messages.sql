-- 补齐设置模块校验文案：新增格式校验与集合容量两条通用键。
-- 幂等：ID 由 MESSAGE_KEY 与 LOCALE 决定，重复执行不覆盖已有翻译。
START TRANSACTION;

INSERT INTO PEACH_MULTI_MESSAGE (ID, MESSAGE_KEY, LOCALE, MODULE_CODE, MESSAGE_TYPE, USAGE_SCOPE, MESSAGE_CONTENT, STATUS, ORG_ID, IS_DELETE) VALUES
    (MD5('platform-setting:zh_CN:validation.field.pattern'), 'validation.field.pattern', 'zh_CN', 'COMMON', 'VALIDATION', 'BACKEND', '字段格式不符合要求', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:validation.field.pattern'), 'validation.field.pattern', 'en_US', 'COMMON', 'VALIDATION', 'BACKEND', 'Field format is not supported', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:validation.collection.size'), 'validation.collection.size', 'zh_CN', 'COMMON', 'VALIDATION', 'BACKEND', '提交的条目数量超出允许范围', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:validation.collection.size'), 'validation.collection.size', 'en_US', 'COMMON', 'VALIDATION', 'BACKEND', 'Too many items were submitted', 1, 'PLATFORM', 0)
ON DUPLICATE KEY UPDATE ID = ID;

UPDATE PEACH_SETTING_REVISION
SET REVISION = REVISION + 1, PUBLISH_STATUS = 'PENDING', MODIFY_TIME = DATE_FORMAT(NOW(), '%Y-%m-%d %H:%i:%s')
WHERE ID = 'PLATFORM' AND COALESCE(IS_DELETE, 0) = 0;

COMMIT;
