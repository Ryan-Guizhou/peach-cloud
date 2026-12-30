-- 仅向当前有效机构添加未占用的角色。已有同名编码、历史绑定与自定义授权保持原样。
START TRANSACTION;

-- 与角色编码生成器共用号码台账，保留已经发出的编码和更大的序列值。
UPDATE PEACH_CODE_RULE SET CURRENT_VALUE = GREATEST(COALESCE(CURRENT_VALUE, 0), 4)
WHERE CODE_TYPE = 'ROLE';

INSERT INTO PEACH_CODE_ISSUED (CODE_TYPE, CODE_VALUE, SEQUENCE_VALUE, CREATED_TIME) VALUES
    ('ROLE', 'RL0002', 2, NOW()),
    ('ROLE', 'RL0003', 3, NOW()),
    ('ROLE', 'RL0004', 4, NOW())
ON DUPLICATE KEY UPDATE CODE_VALUE = CODE_VALUE;

INSERT INTO PEACH_ROLE (ROLE_ID, ORG_ID, ROLE_CODE, ROLE_NAME, ROLE_DESC, ROLE_SCOPE, ROLE_TYPE, IS_DELETE, SKIP_URL)
SELECT MD5(CONCAT('console-role:', o.ORG_ID, ':', seed.code)), o.ORG_ID, seed.code, seed.title,
       seed.description, 'ORG', 'SYSTEM', 0, '/workspace'
FROM PEACH_ORGANIZATION o
CROSS JOIN (
    SELECT 'RL0002' AS code, '只读用户' AS title, '查看本机构工作台及维护本人资料' AS description
    UNION ALL SELECT 'RL0003', '运维人员', '查看调度任务、执行记录和处理器'
    UNION ALL SELECT 'RL0004', '审计人员', '只读查看本机构授权、操作和登录日志'
) seed
LEFT JOIN PEACH_ROLE existing_role ON existing_role.ORG_ID = o.ORG_ID AND existing_role.ROLE_CODE = seed.code
WHERE COALESCE(o.IS_DELETE, 0) = 0 AND existing_role.ROLE_ID IS NULL
  AND NOT EXISTS (SELECT 1 FROM PEACH_AUTH_PARTY a WHERE a.ORG_ID = o.ORG_ID AND a.ROLE_CODE = seed.code)
  AND NOT EXISTS (SELECT 1 FROM PEACH_AUTH_FUNCTION a WHERE a.ORG_ID = o.ORG_ID AND a.PARTY_CODE = seed.code)
  AND NOT EXISTS (SELECT 1 FROM PEACH_AUTH_RESOURCE a WHERE a.ORG_ID = o.ORG_ID AND a.PARTY_CODE = seed.code);

INSERT INTO PEACH_AUTH_FUNCTION (ID, ORG_ID, PARTY_CODE, PARTY_TYPE, FUNC_CODE, STATE, IS_DELETE)
SELECT MD5(CONCAT('console-function:', r.ROLE_ID, ':', f.FUNC_CODE)), r.ORG_ID, r.ROLE_CODE, 'ROLE',
       f.FUNC_CODE, 'ENABLE', 0
FROM PEACH_ROLE r JOIN PEACH_FUNCTION f
  ON f.FUNC_CODE IN ('F0030', 'F0001', 'F0002', 'F0023')
  OR (r.ROLE_CODE = 'RL0003' AND f.FUNC_CODE IN ('F0031', 'F0027', 'F0028', 'F0029'))
  OR (r.ROLE_CODE = 'RL0004' AND f.FUNC_CODE IN ('F0032', 'F0021', 'F0022', 'F0024'))
WHERE r.ROLE_CODE IN ('RL0002', 'RL0003', 'RL0004')
  AND r.ROLE_ID = MD5(CONCAT('console-role:', r.ORG_ID, ':', r.ROLE_CODE))
  AND r.IS_DELETE = 0 AND COALESCE(f.IS_DELETE, 0) = 0 AND COALESCE(f.IS_DISABLE, 0) = 0;

-- 仅按明细授权，避免以后新增资源自动扩大预置权限。
INSERT INTO PEACH_AUTH_RESOURCE (RESOURCE_ID, ORG_ID, PARTY_CODE, FUNC_CODE, OP_TYPE, RESOURCE_CODE, RESOURCE_NAME, IS_DELETE)
SELECT MD5(CONCAT('console-resource:', a.ID, ':', d.RESOURCE_CODE)), a.ORG_ID, a.PARTY_CODE, a.FUNC_CODE,
       d.RESOURCE_TYPE, d.RESOURCE_CODE, d.RESOURCE_NAME, 0
FROM PEACH_AUTH_FUNCTION a
JOIN PEACH_ROLE r ON r.ORG_ID = a.ORG_ID AND r.ROLE_CODE = a.PARTY_CODE
JOIN PEACH_RESOURCE d ON d.FUNC_CODE = a.FUNC_CODE AND COALESCE(d.IS_DELETE, 0) = 0
WHERE a.ID = MD5(CONCAT('console-function:', r.ROLE_ID, ':', a.FUNC_CODE))
  AND a.PARTY_CODE IN ('RL0002', 'RL0003', 'RL0004')
  AND ((d.RESOURCE_TYPE = 'API' AND d.RESOURCE_CODE IN (
      'POST:/api/auth/dashboard/visit', 'GET:/api/auth/dashboard/organization',
      'GET:/api/auth/profile', 'POST:/api/auth/profile/basic', 'POST:/api/auth/changePassword',
      'POST:/api/auth/profile/avatar', 'POST:/api/auth/profile/avatar/*/select', 'POST:/api/auth/switchContext',
      'GET:/api/scheduler/jobs', 'GET:/api/scheduler/jobs/*', 'GET:/api/scheduler/executions',
      'GET:/api/scheduler/executions/*', 'GET:/api/scheduler/handlers',
      'POST:/api/auth/authLog/pageList', 'POST:/api/auth/operLog/pageList',
      'POST:/api/auth/loginLog/pageList', 'GET:/api/auth/loginLog/selectById'))
    OR (d.RESOURCE_TYPE = 'BUTTON' AND d.RESOURCE_CODE IN ('authLog:view', 'operationLog:view', 'loginLog:view')));

INSERT INTO PEACH_MULTI_MESSAGE (ID, MESSAGE_KEY, LOCALE, MODULE_CODE, MESSAGE_TYPE, USAGE_SCOPE, MESSAGE_CONTENT, STATUS, ORG_ID, IS_DELETE) VALUES
    (MD5('platform-setting:zh_CN:ui.profile.password.title'), 'ui.profile.password.title', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '修改密码', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.profile.password.title'), 'ui.profile.password.title', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Change password', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.profile.password.current'), 'ui.profile.password.current', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '当前密码', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.profile.password.current'), 'ui.profile.password.current', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Current password', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.profile.password.new'), 'ui.profile.password.new', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '新密码', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.profile.password.new'), 'ui.profile.password.new', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'New password', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.profile.password.confirm'), 'ui.profile.password.confirm', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '确认新密码', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.profile.password.confirm'), 'ui.profile.password.confirm', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Confirm new password', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.profile.password.rule'), 'ui.profile.password.rule', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '请输入 6 至 64 个字符', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.profile.password.rule'), 'ui.profile.password.rule', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Use 6 to 64 characters', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.profile.password.notice'), 'ui.profile.password.notice', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '修改成功后，所有设备都需要重新登录。', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.profile.password.notice'), 'ui.profile.password.notice', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'You will be signed out on all devices.', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.profile.password.changed'), 'ui.profile.password.changed', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '密码已修改，请重新登录', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.profile.password.changed'), 'ui.profile.password.changed', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Password changed. Sign in again.', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.profile.password.failed'), 'ui.profile.password.failed', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '修改密码失败', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.profile.password.failed'), 'ui.profile.password.failed', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Could not change password', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.profile.password.mismatch'), 'ui.profile.password.mismatch', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '两次输入的新密码不一致', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.profile.password.mismatch'), 'ui.profile.password.mismatch', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'New passwords do not match', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.profile.password.same'), 'ui.profile.password.same', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '新密码不能与当前密码相同', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.profile.password.same'), 'ui.profile.password.same', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Choose a different password', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:presentation.当前密码'), 'presentation.当前密码', 'zh_CN', 'COMMON', 'RESPONSE', 'BACKEND', '当前密码', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:presentation.当前密码'), 'presentation.当前密码', 'en_US', 'COMMON', 'RESPONSE', 'BACKEND', 'Current password', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:presentation.新密码'), 'presentation.新密码', 'zh_CN', 'COMMON', 'RESPONSE', 'BACKEND', '新密码', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:presentation.新密码'), 'presentation.新密码', 'en_US', 'COMMON', 'RESPONSE', 'BACKEND', 'New password', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:Current password is incorrect'), 'Current password is incorrect', 'zh_CN', 'COMMON', 'RESPONSE', 'BACKEND', '当前密码不正确', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:Current password is incorrect'), 'Current password is incorrect', 'en_US', 'COMMON', 'RESPONSE', 'BACKEND', 'Current password is incorrect', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:New password must contain 6 to 64 characters'), 'New password must contain 6 to 64 characters', 'zh_CN', 'COMMON', 'RESPONSE', 'BACKEND', '新密码须为 6 至 64 个字符', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:New password must contain 6 to 64 characters'), 'New password must contain 6 to 64 characters', 'en_US', 'COMMON', 'RESPONSE', 'BACKEND', 'New password must contain 6 to 64 characters', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:New password must differ from the current password'), 'New password must differ from the current password', 'zh_CN', 'COMMON', 'RESPONSE', 'BACKEND', '新密码不能与当前密码相同', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:New password must differ from the current password'), 'New password must differ from the current password', 'en_US', 'COMMON', 'RESPONSE', 'BACKEND', 'New password must differ from the current password', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.scheduler.awaiting.previous'), 'ui.scheduler.awaiting.previous', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '等待分发。若任务禁止并发，请查看同一任务较早的未结束记录。', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.scheduler.awaiting.previous'), 'ui.scheduler.awaiting.previous', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Waiting for dispatch. If overlap is disabled, check earlier unfinished executions of this job.', 1, 'PLATFORM', 0),
    (MD5('platform-setting:zh_CN:ui.scheduler.awaiting.claim'), 'ui.scheduler.awaiting.claim', 'zh_CN', 'UI', 'FRONTEND', 'FRONTEND', '等待执行节点领取。连续 5 分钟未领取时，系统将按原执行 ID 补发。', 1, 'PLATFORM', 0),
    (MD5('platform-setting:en_US:ui.scheduler.awaiting.claim'), 'ui.scheduler.awaiting.claim', 'en_US', 'UI', 'FRONTEND', 'FRONTEND', 'Waiting for an executor. After five minutes without a claim, the command is reissued with the same execution ID.', 1, 'PLATFORM', 0)
ON DUPLICATE KEY UPDATE ID = ID;

UPDATE PEACH_SETTING_REVISION
SET REVISION = REVISION + 1, PUBLISH_STATUS = 'PENDING', MODIFY_TIME = DATE_FORMAT(NOW(), '%Y-%m-%d %H:%i:%s')
WHERE ID = 'PLATFORM' AND COALESCE(IS_DELETE, 0) = 0;

COMMIT;
