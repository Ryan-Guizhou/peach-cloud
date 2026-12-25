-- v1 administrator and resource authorization seed repair.
-- Requires the existing admin account; never changes credentials or other users' grants.
-- Widen existing columns for the current UTF-8/Base64 credential and encrypted contact formats.
-- MySQL ALTER TABLE commits independently; the following seed changes use their own transaction.
ALTER TABLE PEACH_USER
    MODIFY COLUMN PASSWORD varchar(512) DEFAULT NULL COMMENT '用户密码',
    MODIFY COLUMN MOBILE_PHONE varchar(256) DEFAULT NULL COMMENT '手机号',
    MODIFY COLUMN EMAIL varchar(1024) DEFAULT NULL COMMENT '邮箱',
    MODIFY COLUMN IDENTITY_CODE varchar(256) DEFAULT NULL COMMENT '用户身份证号';

START TRANSACTION;

INSERT INTO PEACH_ORGANIZATION (ORG_ID, ORG_CODE, ORG_NAME, STATUS, IS_DELETE)
SELECT '1b9f4e6a8d3c4f2b9a7e5d1c0b8f6a4e', 'DEFAULT', '默认机构', 'ENABLE', 0
WHERE NOT EXISTS (SELECT 1 FROM PEACH_ORGANIZATION WHERE ORG_CODE = 'DEFAULT')
ON DUPLICATE KEY UPDATE IS_DELETE = 0;

SET @DEFAULT_ORG_ID = (SELECT ORG_ID FROM PEACH_ORGANIZATION WHERE ORG_CODE = 'DEFAULT' LIMIT 1);
SET @ADMIN_USER_ID = (SELECT USER_ID FROM PEACH_USER WHERE USER_CODE = 'admin' AND COALESCE(IS_DELETE, 0) = 0 LIMIT 1);
UPDATE PEACH_ORGANIZATION SET IS_DELETE = 0, STATUS = 'ENABLE' WHERE ORG_ID = @DEFAULT_ORG_ID;
UPDATE PEACH_USER SET DEFAULT_ORG_ID = @DEFAULT_ORG_ID WHERE USER_ID = @ADMIN_USER_ID;

-- Resource definitions follow the existing functional URLs; no fixed function code assumption.
INSERT INTO PEACH_RESOURCE (
    RESOURCE_ID, FUNC_CODE, RESOURCE_TYPE, RESOURCE_CODE,
    RESOURCE_NAME, IS_DELETE
)
SELECT MD5(CONCAT(f.FUNC_CODE, ':', d.RESOURCE_TYPE, ':', d.RESOURCE_CODE)),
       f.FUNC_CODE, d.RESOURCE_TYPE, d.RESOURCE_CODE,
       d.RESOURCE_NAME, 0
FROM PEACH_FUNCTION f
JOIN (
    SELECT '/user' AS FUNC_URL, 'BUTTON' AS RESOURCE_TYPE, 'user:view' AS RESOURCE_CODE, 'user:view' AS RESOURCE_NAME
    UNION ALL SELECT '/user', 'BUTTON', 'user:add', 'user:add'
    UNION ALL SELECT '/user', 'BUTTON', 'user:update', 'user:update'
    UNION ALL SELECT '/user', 'BUTTON', 'user:delete', 'user:delete'
    UNION ALL SELECT '/role', 'BUTTON', 'role:view', 'role:view'
    UNION ALL SELECT '/role', 'BUTTON', 'role:add', 'role:add'
    UNION ALL SELECT '/role', 'BUTTON', 'role:update', 'role:update'
    UNION ALL SELECT '/role', 'BUTTON', 'role:delete', 'role:delete'
    UNION ALL SELECT '/menu', 'BUTTON', 'menu:view', 'menu:view'
    UNION ALL SELECT '/menu', 'BUTTON', 'menu:add', 'menu:add'
    UNION ALL SELECT '/menu', 'BUTTON', 'menu:update', 'menu:update'
    UNION ALL SELECT '/menu', 'BUTTON', 'menu:delete', 'menu:delete'
    UNION ALL SELECT '/function', 'BUTTON', 'function:view', 'function:view'
    UNION ALL SELECT '/function', 'BUTTON', 'function:add', 'function:add'
    UNION ALL SELECT '/function', 'BUTTON', 'function:update', 'function:update'
    UNION ALL SELECT '/function', 'BUTTON', 'function:delete', 'function:delete'
    UNION ALL SELECT '/router', 'BUTTON', 'router:view', 'router:view'
    UNION ALL SELECT '/router', 'BUTTON', 'router:add', 'router:add'
    UNION ALL SELECT '/router', 'BUTTON', 'router:update', 'router:update'
    UNION ALL SELECT '/router', 'BUTTON', 'router:delete', 'router:delete'
    UNION ALL SELECT '/organization', 'BUTTON', 'organization:view', 'organization:view'
    UNION ALL SELECT '/organization', 'BUTTON', 'organization:add', 'organization:add'
    UNION ALL SELECT '/organization', 'BUTTON', 'organization:update', 'organization:update'
    UNION ALL SELECT '/organization', 'BUTTON', 'organization:delete', 'organization:delete'
    UNION ALL SELECT '/resource', 'BUTTON', 'resource:view', 'resource:view'
    UNION ALL SELECT '/resource', 'BUTTON', 'resource:add', 'resource:add'
    UNION ALL SELECT '/resource', 'BUTTON', 'resource:update', 'resource:update'
    UNION ALL SELECT '/resource', 'BUTTON', 'resource:delete', 'resource:delete'
    UNION ALL SELECT '/authorization', 'BUTTON', 'authorization:view', 'authorization:view'
    UNION ALL SELECT '/authorization', 'BUTTON', 'authorization:update', 'authorization:update'
    UNION ALL SELECT '/user', 'API', 'POST:/api/auth/user/pageList', 'POST pageList'
    UNION ALL SELECT '/user', 'API', 'GET:/api/auth/user/selectById', 'GET selectById'
    UNION ALL SELECT '/user', 'API', 'POST:/api/auth/user/add', 'POST add'
    UNION ALL SELECT '/user', 'API', 'POST:/api/auth/user/update', 'POST update'
    UNION ALL SELECT '/user', 'API', 'DELETE:/api/auth/user/delById', 'DELETE delById'
    UNION ALL SELECT '/role', 'API', 'POST:/api/auth/role/pageList', 'POST pageList'
    UNION ALL SELECT '/role', 'API', 'GET:/api/auth/role/selectById', 'GET selectById'
    UNION ALL SELECT '/role', 'API', 'POST:/api/auth/role/add', 'POST add'
    UNION ALL SELECT '/role', 'API', 'POST:/api/auth/role/update', 'POST update'
    UNION ALL SELECT '/role', 'API', 'DELETE:/api/auth/role/delById', 'DELETE delById'
    UNION ALL SELECT '/role', 'API', 'GET:/api/auth/role/workspace', 'GET workspace'
    UNION ALL SELECT '/role', 'API', 'GET:/api/auth/role/members', 'GET members'
    UNION ALL SELECT '/role', 'API', 'POST:/api/auth/role/saveGrants', 'POST saveGrants'
    UNION ALL SELECT '/role', 'API', 'POST:/api/auth/role/saveMembers', 'POST saveMembers'
    UNION ALL SELECT '/role', 'API', 'POST:/api/auth/role/saveDefault', 'POST saveDefault'
    UNION ALL SELECT '/role', 'API', 'POST:/api/auth/role/calibrate', 'POST calibrate'
    UNION ALL SELECT '/menu', 'API', 'POST:/api/auth/menu/pageList', 'POST pageList'
    UNION ALL SELECT '/menu', 'API', 'GET:/api/auth/menu/selectById', 'GET selectById'
    UNION ALL SELECT '/menu', 'API', 'POST:/api/auth/menu/add', 'POST add'
    UNION ALL SELECT '/menu', 'API', 'POST:/api/auth/menu/update', 'POST update'
    UNION ALL SELECT '/menu', 'API', 'DELETE:/api/auth/menu/delById', 'DELETE delById'
    UNION ALL SELECT '/function', 'API', 'POST:/api/auth/function/pageList', 'POST pageList'
    UNION ALL SELECT '/function', 'API', 'GET:/api/auth/function/selectById', 'GET selectById'
    UNION ALL SELECT '/function', 'API', 'POST:/api/auth/function/add', 'POST add'
    UNION ALL SELECT '/function', 'API', 'POST:/api/auth/function/update', 'POST update'
    UNION ALL SELECT '/function', 'API', 'DELETE:/api/auth/function/delById', 'DELETE delById'
    UNION ALL SELECT '/function', 'API', 'POST:/api/auth/function/list', 'POST list'
    UNION ALL SELECT '/router', 'API', 'POST:/api/auth/router/pageList', 'POST pageList'
    UNION ALL SELECT '/router', 'API', 'GET:/api/auth/router/selectById', 'GET selectById'
    UNION ALL SELECT '/router', 'API', 'POST:/api/auth/router/add', 'POST add'
    UNION ALL SELECT '/router', 'API', 'POST:/api/auth/router/update', 'POST update'
    UNION ALL SELECT '/router', 'API', 'DELETE:/api/auth/router/delById', 'DELETE delById'
    UNION ALL SELECT '/organization', 'API', 'POST:/api/auth/organization/pageList', 'POST pageList'
    UNION ALL SELECT '/organization', 'API', 'GET:/api/auth/organization/selectById', 'GET selectById'
    UNION ALL SELECT '/organization', 'API', 'POST:/api/auth/organization/add', 'POST add'
    UNION ALL SELECT '/organization', 'API', 'POST:/api/auth/organization/update', 'POST update'
    UNION ALL SELECT '/organization', 'API', 'DELETE:/api/auth/organization/delById', 'DELETE delById'
    UNION ALL SELECT '/resource', 'API', 'POST:/api/auth/resource/pageList', 'POST pageList'
    UNION ALL SELECT '/resource', 'API', 'GET:/api/auth/resource/selectById', 'GET selectById'
    UNION ALL SELECT '/resource', 'API', 'POST:/api/auth/resource/add', 'POST add'
    UNION ALL SELECT '/resource', 'API', 'POST:/api/auth/resource/update', 'POST update'
    UNION ALL SELECT '/resource', 'API', 'DELETE:/api/auth/resource/delById', 'DELETE delById'
    UNION ALL SELECT '/authorization', 'API', 'POST:/api/auth/authFunction/pageList', 'pageList'
    UNION ALL SELECT '/authorization', 'API', 'POST:/api/auth/authResource/pageList', 'pageList'
    UNION ALL SELECT '/authorization', 'API', 'POST:/api/auth/authParty/listUserRoles', 'listUserRoles'
    UNION ALL SELECT '/authorization', 'API', 'POST:/api/auth/authFunction/saveRoleFunctions', 'saveRoleFunctions'
    UNION ALL SELECT '/authorization', 'API', 'POST:/api/auth/authResource/saveRoleResources', 'saveRoleResources'
    UNION ALL SELECT '/authorization', 'API', 'POST:/api/auth/authParty/saveUserRoles', 'saveUserRoles'
 ) d ON d.FUNC_URL = f.FUNC_URL
WHERE COALESCE(f.IS_DELETE, 0) = 0
ON DUPLICATE KEY UPDATE IS_DELETE = 0;

INSERT INTO PEACH_ROLE (
    ROLE_ID, ORG_ID, ROLE_CODE, ROLE_NAME,
    ROLE_DESC, ROLE_SCOPE, ROLE_TYPE, IS_DELETE,
    SKIP_URL
)
SELECT MD5(CONCAT('admin-role:', o.ORG_ID)), o.ORG_ID, 'RL0001', '系统管理员',
       '预制完整权限角色', 'ORG', 'SYSTEM', 0,
       '/workspace'
FROM PEACH_ORGANIZATION o WHERE COALESCE(o.IS_DELETE, 0) = 0 AND @ADMIN_USER_ID IS NOT NULL
ON DUPLICATE KEY UPDATE IS_DELETE = 0, ROLE_TYPE = 'SYSTEM';

INSERT INTO PEACH_USER_ORG (
    ID, USER_ID, ORG_ID, IS_DEFAULT,
    STATUS, IS_DELETE
)
SELECT MD5(CONCAT('admin-user-org:', @ADMIN_USER_ID, ':', o.ORG_ID)), @ADMIN_USER_ID, o.ORG_ID, IF(o.ORG_ID = @DEFAULT_ORG_ID, 1, 0),
       'ENABLE', 0
FROM PEACH_ORGANIZATION o WHERE COALESCE(o.IS_DELETE, 0) = 0 AND @ADMIN_USER_ID IS NOT NULL
ON DUPLICATE KEY UPDATE IS_DELETE = 0, STATUS = 'ENABLE', IS_DEFAULT = VALUES(IS_DEFAULT);

INSERT INTO PEACH_AUTH_PARTY (
    ID, ORG_ID, ROLE_CODE, ROLE_TYPE,
    PARTY_CODE, PARTY_TYPE, IS_DELETE
)
SELECT MD5(CONCAT('admin-membership:', o.ORG_ID, ':RL0001:admin')), o.ORG_ID, 'RL0001', 'SYSTEM',
       'admin', 'USER', 0
FROM PEACH_ORGANIZATION o WHERE COALESCE(o.IS_DELETE, 0) = 0 AND @ADMIN_USER_ID IS NOT NULL
ON DUPLICATE KEY UPDATE IS_DELETE = 0;

INSERT INTO PEACH_AUTH_FUNCTION (
ID,                                               ORG_ID,                                           PARTY_CODE,                                       PARTY_TYPE,
FUNC_CODE,                                        STATE,                                            IS_DELETE,                                        CREATED_TIME,
CREATOR_ID
)
SELECT MD5(CONCAT('admin-function:', r.ORG_ID, ':', r.ROLE_CODE, ':', f.FUNC_CODE)), r.ORG_ID, r.ROLE_CODE, 'ROLE',
       f.FUNC_CODE, 'ENABLE', 0, DATE_FORMAT(NOW(), '%Y-%m-%d %H:%i:%s'),
       @ADMIN_USER_ID
FROM PEACH_ROLE r CROSS JOIN PEACH_FUNCTION f
WHERE r.ROLE_CODE = 'RL0001' AND r.ROLE_TYPE = 'SYSTEM'
AND COALESCE(r.IS_DELETE, 0) = 0
AND EXISTS (SELECT 1 FROM PEACH_ORGANIZATION o
            WHERE o.ORG_ID = r.ORG_ID AND COALESCE(o.IS_DELETE, 0) = 0)
  AND COALESCE(f.IS_DELETE, 0) = 0 AND COALESCE(f.IS_DISABLE, 0) = 0
ON DUPLICATE KEY UPDATE IS_DELETE = 0, STATE = 'ENABLE';

INSERT INTO PEACH_AUTH_RESOURCE (
RESOURCE_ID,                                      ORG_ID,                                           PARTY_CODE,                                       FUNC_CODE,
OP_TYPE,                                          RESOURCE_CODE,                                    RESOURCE_NAME,                                    IS_DELETE,
CREATED_TIME,                                     CREATOR_ID
)
SELECT MD5(CONCAT('admin-resource:', r.ORG_ID, ':', r.ROLE_CODE, ':', d.FUNC_CODE, ':', d.RESOURCE_TYPE, ':', d.RESOURCE_CODE)),
       r.ORG_ID, r.ROLE_CODE, d.FUNC_CODE,
       d.RESOURCE_TYPE, d.RESOURCE_CODE, d.RESOURCE_NAME, 0,
       DATE_FORMAT(NOW(), '%Y-%m-%d %H:%i:%s'), @ADMIN_USER_ID
FROM PEACH_ROLE r CROSS JOIN PEACH_RESOURCE d
JOIN PEACH_FUNCTION f ON f.FUNC_CODE = d.FUNC_CODE
WHERE r.ROLE_CODE = 'RL0001' AND r.ROLE_TYPE = 'SYSTEM'
AND COALESCE(r.IS_DELETE, 0) = 0
AND EXISTS (SELECT 1 FROM PEACH_ORGANIZATION o
            WHERE o.ORG_ID = r.ORG_ID AND COALESCE(o.IS_DELETE, 0) = 0)
  AND COALESCE(d.IS_DELETE, 0) = 0
  AND COALESCE(f.IS_DELETE, 0) = 0 AND COALESCE(f.IS_DISABLE, 0) = 0
ON DUPLICATE KEY UPDATE IS_DELETE = 0, RESOURCE_NAME = VALUES(RESOURCE_NAME), OP_TYPE = VALUES(OP_TYPE);

COMMIT;
