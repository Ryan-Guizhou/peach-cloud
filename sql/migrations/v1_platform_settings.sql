-- v1 platform settings, immutable notice publications and dual-stack IP policy.
-- No credentials are read or changed. Duplicate catalog codes abort the merge transaction.
-- For an old Flyway V1 database, run on an offline source COPY only; then transfer
-- into a fresh current-V1 schema using v1_platform_settings_transfer.sql.
-- Do not start the new application against this source copy or repair its history.
CREATE TABLE IF NOT EXISTS `PEACH_SETTING_REVISION` (
  `ID` varchar(32) NOT NULL COMMENT '作用域ID',
  `REVISION` bigint NOT NULL DEFAULT 1 COMMENT '已提交配置版本',
  `PUBLISH_STATUS` varchar(20) NOT NULL DEFAULT 'PENDING' COMMENT '发布状态',
  `CREATED_TIME` varchar(20) DEFAULT NULL COMMENT '创建时间',
  `CREATOR_ID` varchar(32) DEFAULT NULL COMMENT '创建人ID',
  `MODIFY_TIME` varchar(20) DEFAULT NULL COMMENT '修改时间',
  `MODIFIER_ID` varchar(32) DEFAULT NULL COMMENT '修改人ID',
  `IS_DELETE` tinyint(1) DEFAULT '0' COMMENT '是否删除',
  PRIMARY KEY (`ID`)
) ENGINE=InnoDB COMMENT='平台配置发布版本';

CREATE TABLE IF NOT EXISTS `PEACH_QUICK_CODE` (
  `ID` varchar(64) NOT NULL COMMENT '主键ID',
  `CODE` varchar(64) NOT NULL COMMENT '业务参数编码',
  `NAME` varchar(128) NOT NULL COMMENT '参数名称',
  `MODULE_CODE` varchar(64) DEFAULT NULL COMMENT '模块分类',
  `VALUE_TYPE` varchar(20) NOT NULL COMMENT '值类型',
  `PARAM_VALUE` varchar(2000) DEFAULT NULL COMMENT '参数值',
  `DEFAULT_VALUE` varchar(2000) DEFAULT NULL COMMENT '默认值',
  `MIN_VALUE` decimal(30,10) DEFAULT NULL COMMENT '最小值',
  `MAX_VALUE` decimal(30,10) DEFAULT NULL COMMENT '最大值',
  `PUBLIC_FLAG` tinyint NOT NULL DEFAULT 0 COMMENT '是否允许公开读取',
  `STATUS` tinyint NOT NULL DEFAULT 1 COMMENT '启用状态',
  `CREATED_TIME` varchar(20) DEFAULT NULL COMMENT '创建时间',
  `CREATOR_ID` varchar(32) DEFAULT NULL COMMENT '创建人ID',
  `MODIFY_TIME` varchar(20) DEFAULT NULL COMMENT '修改时间',
  `MODIFIER_ID` varchar(32) DEFAULT NULL COMMENT '修改人ID',
  `IS_DELETE` tinyint(1) DEFAULT '0' COMMENT '是否删除',
  PRIMARY KEY (`ID`),
  UNIQUE KEY `UK_QUICK_CODE` (`CODE`),
  KEY `IDX_QUICK_CODE_MODULE` (`MODULE_CODE`, `STATUS`)
) ENGINE=InnoDB COMMENT='平台快码业务参数';

CREATE TABLE IF NOT EXISTS `PEACH_NOTICE_PUBLICATION` (
  `ID` varchar(64) NOT NULL COMMENT '发布ID',
  `NOTICE_ID` varchar(64) NOT NULL COMMENT '公告ID',
  `ORG_ID` varchar(32) NOT NULL COMMENT '发布机构ID',
  `VERSION` int NOT NULL COMMENT '发布版本',
  `PUBLISH_STATUS` varchar(20) NOT NULL COMMENT '发布状态',
  `TITLE_JSON` text NOT NULL COMMENT '标题翻译快照',
  `CONTENT_JSON` mediumtext NOT NULL COMMENT '正文翻译快照',
  `TARGET_TYPE` varchar(20) NOT NULL COMMENT '受众类型',
  `TARGET_JSON` text NOT NULL COMMENT '受众规则快照',
  `EFFECTIVE_FROM` varchar(20) DEFAULT NULL COMMENT '生效开始时间',
  `EFFECTIVE_TO` varchar(20) DEFAULT NULL COMMENT '生效结束时间',
  `CREATED_TIME` varchar(20) DEFAULT NULL COMMENT '创建时间',
  `CREATOR_ID` varchar(32) DEFAULT NULL COMMENT '创建人ID',
  `MODIFY_TIME` varchar(20) DEFAULT NULL COMMENT '修改时间',
  `MODIFIER_ID` varchar(32) DEFAULT NULL COMMENT '修改人ID',
  `IS_DELETE` tinyint(1) DEFAULT '0' COMMENT '是否删除',
  PRIMARY KEY (`ID`),
  UNIQUE KEY `UK_NOTICE_PUBLICATION_VERSION` (`NOTICE_ID`, `VERSION`),
  KEY `IDX_NOTICE_PUBLICATION_ORG` (`ORG_ID`, `PUBLISH_STATUS`)
) ENGINE=InnoDB COMMENT='公告发布版本与内容快照';

CREATE TABLE IF NOT EXISTS `PEACH_NOTICE_RECIPIENT` (
  `PUBLICATION_ID` varchar(64) NOT NULL COMMENT '发布ID',
  `ORG_ID` varchar(32) NOT NULL COMMENT '接收机构ID',
  `USER_ID` varchar(32) NOT NULL COMMENT '接收用户ID',
  `READ_TIME` varchar(20) DEFAULT NULL COMMENT '首次阅读时间',
  `DELIVERY_STATUS` varchar(20) NOT NULL DEFAULT 'PENDING' COMMENT '通知触达状态',
  `DELIVERY_ATTEMPTS` int NOT NULL DEFAULT 0 COMMENT '通知尝试次数',
  `NEXT_DELIVERY_TIME` varchar(20) DEFAULT NULL COMMENT '下次重试时间',
  `CREATED_TIME` varchar(20) DEFAULT NULL COMMENT '创建时间',
  `CREATOR_ID` varchar(32) DEFAULT NULL COMMENT '创建人ID',
  `MODIFY_TIME` varchar(20) DEFAULT NULL COMMENT '修改时间',
  `MODIFIER_ID` varchar(32) DEFAULT NULL COMMENT '修改人ID',
  `IS_DELETE` tinyint(1) DEFAULT '0' COMMENT '是否删除',
  PRIMARY KEY (`PUBLICATION_ID`, `ORG_ID`, `USER_ID`),
  KEY `IDX_NOTICE_RECIPIENT_INBOX` (`ORG_ID`, `USER_ID`, `READ_TIME`),
  KEY `IDX_NOTICE_RECIPIENT_DELIVERY` (`DELIVERY_STATUS`, `NEXT_DELIVERY_TIME`)
) ENGINE=InnoDB COMMENT='公告接收快照与阅读触达状态';

DROP PROCEDURE IF EXISTS PEACH_MIGRATE_PLATFORM_SETTINGS;
SET @peach_delete_column_0 = (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'PEACH_DICT_TYPE' AND COLUMN_NAME = 'IS_DELETE');
SET @peach_delete_ddl_0 = IF(@peach_delete_column_0 = 0,
    'ALTER TABLE PEACH_DICT_TYPE ADD COLUMN IS_DELETE tinyint(1) DEFAULT 0 COMMENT ''是否删除''', 'SELECT 1');
PREPARE peach_delete_statement FROM @peach_delete_ddl_0;
EXECUTE peach_delete_statement;
DEALLOCATE PREPARE peach_delete_statement;

SET @peach_delete_column_1 = (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'PEACH_DICT_ITEM' AND COLUMN_NAME = 'IS_DELETE');
SET @peach_delete_ddl_1 = IF(@peach_delete_column_1 = 0,
    'ALTER TABLE PEACH_DICT_ITEM ADD COLUMN IS_DELETE tinyint(1) DEFAULT 0 COMMENT ''是否删除''', 'SELECT 1');
PREPARE peach_delete_statement FROM @peach_delete_ddl_1;
EXECUTE peach_delete_statement;
DEALLOCATE PREPARE peach_delete_statement;

SET @peach_delete_column_2 = (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'PEACH_VALUE_SET' AND COLUMN_NAME = 'IS_DELETE');
SET @peach_delete_ddl_2 = IF(@peach_delete_column_2 = 0,
    'ALTER TABLE PEACH_VALUE_SET ADD COLUMN IS_DELETE tinyint(1) DEFAULT 0 COMMENT ''是否删除''', 'SELECT 1');
PREPARE peach_delete_statement FROM @peach_delete_ddl_2;
EXECUTE peach_delete_statement;
DEALLOCATE PREPARE peach_delete_statement;

SET @peach_delete_column_3 = (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'PEACH_VALUE_SET_ITEM' AND COLUMN_NAME = 'IS_DELETE');
SET @peach_delete_ddl_3 = IF(@peach_delete_column_3 = 0,
    'ALTER TABLE PEACH_VALUE_SET_ITEM ADD COLUMN IS_DELETE tinyint(1) DEFAULT 0 COMMENT ''是否删除''', 'SELECT 1');
PREPARE peach_delete_statement FROM @peach_delete_ddl_3;
EXECUTE peach_delete_statement;
DEALLOCATE PREPARE peach_delete_statement;

SET @peach_delete_column_4 = (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'PEACH_LANGUAGE' AND COLUMN_NAME = 'IS_DELETE');
SET @peach_delete_ddl_4 = IF(@peach_delete_column_4 = 0,
    'ALTER TABLE PEACH_LANGUAGE ADD COLUMN IS_DELETE tinyint(1) DEFAULT 0 COMMENT ''是否删除''', 'SELECT 1');
PREPARE peach_delete_statement FROM @peach_delete_ddl_4;
EXECUTE peach_delete_statement;
DEALLOCATE PREPARE peach_delete_statement;

SET @peach_delete_column_5 = (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'PEACH_MULTI_MESSAGE' AND COLUMN_NAME = 'IS_DELETE');
SET @peach_delete_ddl_5 = IF(@peach_delete_column_5 = 0,
    'ALTER TABLE PEACH_MULTI_MESSAGE ADD COLUMN IS_DELETE tinyint(1) DEFAULT 0 COMMENT ''是否删除''', 'SELECT 1');
PREPARE peach_delete_statement FROM @peach_delete_ddl_5;
EXECUTE peach_delete_statement;
DEALLOCATE PREPARE peach_delete_statement;

SET @peach_delete_column_6 = (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'PEACH_IP_WHITELIST' AND COLUMN_NAME = 'IS_DELETE');
SET @peach_delete_ddl_6 = IF(@peach_delete_column_6 = 0,
    'ALTER TABLE PEACH_IP_WHITELIST ADD COLUMN IS_DELETE tinyint(1) DEFAULT 0 COMMENT ''是否删除''', 'SELECT 1');
PREPARE peach_delete_statement FROM @peach_delete_ddl_6;
EXECUTE peach_delete_statement;
DEALLOCATE PREPARE peach_delete_statement;

SET @peach_delete_column_7 = (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'PEACH_NOTICE' AND COLUMN_NAME = 'IS_DELETE');
SET @peach_delete_ddl_7 = IF(@peach_delete_column_7 = 0,
    'ALTER TABLE PEACH_NOTICE ADD COLUMN IS_DELETE tinyint(1) DEFAULT 0 COMMENT ''是否删除''', 'SELECT 1');
PREPARE peach_delete_statement FROM @peach_delete_ddl_7;
EXECUTE peach_delete_statement;
DEALLOCATE PREPARE peach_delete_statement;
SET @peach_source_column = (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'PEACH_VALUE_SET' AND COLUMN_NAME = 'SOURCE_CODE');
SET @peach_source_ddl = IF(@peach_source_column = 0,
    'ALTER TABLE PEACH_VALUE_SET ADD COLUMN SOURCE_CODE varchar(64) DEFAULT NULL COMMENT ''引用字典编码或受控动态来源'' AFTER SOURCE_TYPE',
    'SELECT 1');
PREPARE peach_source_statement FROM @peach_source_ddl;
EXECUTE peach_source_statement;
DEALLOCATE PREPARE peach_source_statement;
DELIMITER $$
CREATE PROCEDURE PEACH_MIGRATE_PLATFORM_SETTINGS()
BEGIN
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;
    START TRANSACTION;
    UPDATE PEACH_DICT_TYPE SET ORG_ID = 'PLATFORM' WHERE ORG_ID != 'PLATFORM';
    UPDATE PEACH_DICT_ITEM SET ORG_ID = 'PLATFORM' WHERE ORG_ID != 'PLATFORM';
    UPDATE PEACH_VALUE_SET SET ORG_ID = 'PLATFORM' WHERE ORG_ID != 'PLATFORM';
    UPDATE PEACH_VALUE_SET_ITEM SET ORG_ID = 'PLATFORM' WHERE ORG_ID != 'PLATFORM';
    UPDATE PEACH_LANGUAGE SET ORG_ID = 'PLATFORM' WHERE ORG_ID != 'PLATFORM';
    UPDATE PEACH_MULTI_MESSAGE SET ORG_ID = 'PLATFORM' WHERE ORG_ID != 'PLATFORM';
    UPDATE PEACH_IP_WHITELIST SET ORG_ID = 'PLATFORM' WHERE ORG_ID != 'PLATFORM';
    INSERT INTO PEACH_SETTING_REVISION (ID, REVISION, PUBLISH_STATUS, IS_DELETE)
    VALUES ('PLATFORM', 1, 'PENDING', 0)
    ON DUPLICATE KEY UPDATE ID = ID;

    INSERT INTO PEACH_QUICK_CODE (ID, CODE, NAME, MODULE_CODE, VALUE_TYPE, PARAM_VALUE, DEFAULT_VALUE, PUBLIC_FLAG, STATUS, IS_DELETE)
    VALUES
    ('setting-ip-policy-enabled', 'GATEWAY_IP_WHITELIST_ENABLED', '启用网关IP白名单', 'GATEWAY', 'BOOLEAN', 'false', 'false', 0, 1, 0),
    ('setting-login-name', 'AUTH_LOGIN.SYSTEM_NAME', '系统名称', 'AUTH_LOGIN_CONFIG', 'STRING', 'Peach Cloud', 'Peach Cloud', 1, 1, 0),
    ('setting-login-description', 'AUTH_LOGIN.SYSTEM_DESCRIPTION', '系统描述', 'AUTH_LOGIN_CONFIG', 'STRING', '统一管理平台', '统一管理平台', 1, 1, 0),
    ('setting-login-captcha', 'AUTH_LOGIN.CAPTCHA_ENABLED', '启用验证码', 'AUTH_LOGIN_CONFIG', 'BOOLEAN', 'true', 'true', 1, 1, 0),
    ('setting-login-captcha-type', 'AUTH_LOGIN.CAPTCHA_TYPE', '验证码类型', 'AUTH_LOGIN_CONFIG', 'STRING', 'BLOCKPUZZLE', 'BLOCKPUZZLE', 1, 1, 0),
    ('setting-login-encryption', 'AUTH_LOGIN.ENCRYPTION_ALGORITHM', '登录加密算法', 'AUTH_LOGIN_CONFIG', 'STRING', 'RSA-OAEP', 'RSA-OAEP', 1, 1, 0)
    ON DUPLICATE KEY UPDATE CODE = CODE;
    UPDATE PEACH_QUICK_CODE q JOIN PEACH_VALUE_SET_ITEM v
      ON q.CODE = CONCAT('AUTH_LOGIN.', v.ITEM_CODE)
    SET q.PARAM_VALUE = CASE WHEN q.VALUE_TYPE = 'BOOLEAN' THEN
        CASE WHEN LOWER(v.ITEM_VALUE) IN ('1', 'true', 'yes', 'on') THEN 'true' ELSE 'false' END ELSE v.ITEM_VALUE END
    WHERE v.VALUE_SET_CODE = 'AUTH_LOGIN_CONFIG' AND v.ORG_ID = 'PLATFORM' AND v.STATUS = 1
      AND q.MODIFY_TIME IS NULL;
    UPDATE PEACH_QUICK_CODE SET PARAM_VALUE = 'true'
    WHERE CODE = 'GATEWAY_IP_WHITELIST_ENABLED' AND MODIFY_TIME IS NULL
      AND EXISTS (SELECT 1 FROM PEACH_IP_WHITELIST WHERE STATUS = 1 AND ORG_ID = 'PLATFORM');

    COMMIT;
END$$
DELIMITER ;
CALL PEACH_MIGRATE_PLATFORM_SETTINGS();
DROP PROCEDURE PEACH_MIGRATE_PLATFORM_SETTINGS;

INSERT INTO PEACH_RESOURCE (RESOURCE_ID, FUNC_CODE, RESOURCE_TYPE, RESOURCE_CODE, RESOURCE_NAME, IS_DELETE)
SELECT MD5(CONCAT('setting-runtime:', d.RESOURCE_CODE)), f.FUNC_CODE, 'API', d.RESOURCE_CODE, '平台配置接口', 0
FROM PEACH_FUNCTION f JOIN (
    SELECT '/value-set' AS FUNC_URL, 'POST:/api/setting/quickCode/pageList' AS RESOURCE_CODE
    UNION ALL SELECT '/value-set' AS FUNC_URL, 'GET:/api/setting/quickCode/selectById' AS RESOURCE_CODE
    UNION ALL SELECT '/value-set' AS FUNC_URL, 'POST:/api/setting/quickCode/add' AS RESOURCE_CODE
    UNION ALL SELECT '/value-set' AS FUNC_URL, 'POST:/api/setting/quickCode/update' AS RESOURCE_CODE
    UNION ALL SELECT '/value-set' AS FUNC_URL, 'DELETE:/api/setting/quickCode/delById' AS RESOURCE_CODE
    UNION ALL SELECT '/value-set' AS FUNC_URL, 'POST:/api/setting/valueSet/resolve' AS RESOURCE_CODE
    UNION ALL SELECT '/notice' AS FUNC_URL, 'POST:/api/setting/notice/publication/history' AS RESOURCE_CODE
    UNION ALL SELECT '/notice' AS FUNC_URL, 'POST:/api/setting/notice/publication/recipients' AS RESOURCE_CODE
    UNION ALL SELECT '/notice' AS FUNC_URL, 'GET:/api/setting/notice/publication/audience' AS RESOURCE_CODE
    UNION ALL SELECT '/notice' AS FUNC_URL, 'GET:/api/setting/notice/publication/options' AS RESOURCE_CODE
    UNION ALL SELECT '/notice' AS FUNC_URL, 'POST:/api/setting/notice/publication/optionPage' AS RESOURCE_CODE
    UNION ALL SELECT '/message-center' AS FUNC_URL, 'POST:/api/setting/notice/publication/inbox' AS RESOURCE_CODE
    UNION ALL SELECT '/message-center' AS FUNC_URL, 'GET:/api/setting/notice/publication/detail' AS RESOURCE_CODE
    UNION ALL SELECT '/message-center' AS FUNC_URL, 'POST:/api/setting/notice/publication/read' AS RESOURCE_CODE
) d ON d.FUNC_URL = f.FUNC_URL
WHERE COALESCE(f.IS_DELETE, 0) = 0
ON DUPLICATE KEY UPDATE IS_DELETE = 0;



INSERT INTO PEACH_RESOURCE (RESOURCE_ID, FUNC_CODE, RESOURCE_TYPE, RESOURCE_CODE, RESOURCE_NAME, IS_DELETE)
SELECT MD5(CONCAT('setting-runtime-extra:', f.FUNC_CODE, ':', d.RESOURCE_CODE)), f.FUNC_CODE, 'API', d.RESOURCE_CODE, '平台配置接口', 0
FROM PEACH_FUNCTION f JOIN (
    SELECT '/notice' AS FUNC_URL, 'POST:/api/setting/valueSet/resolve' AS RESOURCE_CODE
    UNION ALL SELECT '/message-center', 'GET:/api/setting/notice/publication/unreadCount'
) d ON d.FUNC_URL = f.FUNC_URL
WHERE COALESCE(f.IS_DELETE, 0) = 0
ON DUPLICATE KEY UPDATE IS_DELETE = 0;



INSERT INTO PEACH_VALUE_SET (ID, VALUE_SET_CODE, VALUE_SET_NAME, MODULE_CODE, SOURCE_TYPE, SOURCE_CODE, DESCRIPTION, STATUS, ORG_ID, IS_DELETE)
VALUES
('setting-notice-type-options', 'NOTICE_TYPE_OPTIONS', '公告类型候选', 'SETTING', 'DICT', 'NOTICE_TYPE', '公告表单引用字典', 1, 'PLATFORM', 0),
('setting-organization-options', 'ORGANIZATION_OPTIONS', '当前用户机构候选', 'AUTH', 'DYNAMIC', 'ORGANIZATION', '按当前身份查询机构', 1, 'PLATFORM', 0),
('setting-role-options', 'ROLE_OPTIONS', '当前机构角色候选', 'AUTH', 'DYNAMIC', 'ROLE', '按当前机构查询角色', 1, 'PLATFORM', 0),
('setting-user-options', 'USER_OPTIONS', '当前机构用户候选', 'AUTH', 'DYNAMIC', 'USER', '按当前机构查询用户', 1, 'PLATFORM', 0)
ON DUPLICATE KEY UPDATE ID = ID;

INSERT INTO PEACH_DICT_ITEM (ID, DICT_CODE, ITEM_CODE, ITEM_VALUE, MESSAGE_KEY, SORT_ORDER, STATUS, ORG_ID, IS_DELETE)
VALUES
('setting-notice-maintenance', 'NOTICE_TYPE', 'MAINTENANCE', '维护公告', 'notice.type.maintenance', 3, 1, 'PLATFORM', 0),
('setting-notice-promotion', 'NOTICE_TYPE', 'PROMOTION', '活动公告', 'notice.type.promotion', 4, 1, 'PLATFORM', 0)
ON DUPLICATE KEY UPDATE ID = ID;

INSERT INTO PEACH_MULTI_MESSAGE (ID, MESSAGE_KEY, LOCALE, MODULE_CODE, MESSAGE_TYPE, USAGE_SCOPE, MESSAGE_CONTENT, STATUS, ORG_ID, IS_DELETE)
VALUES
(MD5('setting-option:zh_CN:dict.boolean.no'), 'dict.boolean.no', 'zh_CN', 'SETTING', 'FRONTEND', 'FRONTEND', '否', 1, 'PLATFORM', 0),
(MD5('setting-option:en_US:dict.boolean.no'), 'dict.boolean.no', 'en_US', 'SETTING', 'FRONTEND', 'FRONTEND', 'No', 1, 'PLATFORM', 0),
(MD5('setting-option:zh_CN:dict.boolean.yes'), 'dict.boolean.yes', 'zh_CN', 'SETTING', 'FRONTEND', 'FRONTEND', '是', 1, 'PLATFORM', 0),
(MD5('setting-option:en_US:dict.boolean.yes'), 'dict.boolean.yes', 'en_US', 'SETTING', 'FRONTEND', 'FRONTEND', 'Yes', 1, 'PLATFORM', 0),
(MD5('setting-option:zh_CN:notice.type.info'), 'notice.type.info', 'zh_CN', 'SETTING', 'FRONTEND', 'FRONTEND', '普通公告', 1, 'PLATFORM', 0),
(MD5('setting-option:en_US:notice.type.info'), 'notice.type.info', 'en_US', 'SETTING', 'FRONTEND', 'FRONTEND', 'Information', 1, 'PLATFORM', 0),
(MD5('setting-option:zh_CN:notice.type.warning'), 'notice.type.warning', 'zh_CN', 'SETTING', 'FRONTEND', 'FRONTEND', '警告公告', 1, 'PLATFORM', 0),
(MD5('setting-option:en_US:notice.type.warning'), 'notice.type.warning', 'en_US', 'SETTING', 'FRONTEND', 'FRONTEND', 'Warning', 1, 'PLATFORM', 0),
(MD5('setting-option:zh_CN:notice.type.maintenance'), 'notice.type.maintenance', 'zh_CN', 'SETTING', 'FRONTEND', 'FRONTEND', '维护公告', 1, 'PLATFORM', 0),
(MD5('setting-option:en_US:notice.type.maintenance'), 'notice.type.maintenance', 'en_US', 'SETTING', 'FRONTEND', 'FRONTEND', 'Maintenance', 1, 'PLATFORM', 0),
(MD5('setting-option:zh_CN:notice.type.promotion'), 'notice.type.promotion', 'zh_CN', 'SETTING', 'FRONTEND', 'FRONTEND', '活动公告', 1, 'PLATFORM', 0),
(MD5('setting-option:en_US:notice.type.promotion'), 'notice.type.promotion', 'en_US', 'SETTING', 'FRONTEND', 'FRONTEND', 'Promotion', 1, 'PLATFORM', 0),
(MD5('setting-option:zh_CN:notice.publish.draft'), 'notice.publish.draft', 'zh_CN', 'SETTING', 'FRONTEND', 'FRONTEND', '草稿', 1, 'PLATFORM', 0),
(MD5('setting-option:en_US:notice.publish.draft'), 'notice.publish.draft', 'en_US', 'SETTING', 'FRONTEND', 'FRONTEND', 'Draft', 1, 'PLATFORM', 0),
(MD5('setting-option:zh_CN:notice.publish.published'), 'notice.publish.published', 'zh_CN', 'SETTING', 'FRONTEND', 'FRONTEND', '已发布', 1, 'PLATFORM', 0),
(MD5('setting-option:en_US:notice.publish.published'), 'notice.publish.published', 'en_US', 'SETTING', 'FRONTEND', 'FRONTEND', 'Published', 1, 'PLATFORM', 0),
(MD5('setting-option:zh_CN:file.status.active'), 'file.status.active', 'zh_CN', 'SETTING', 'FRONTEND', 'FRONTEND', '已生效', 1, 'PLATFORM', 0),
(MD5('setting-option:en_US:file.status.active'), 'file.status.active', 'en_US', 'SETTING', 'FRONTEND', 'FRONTEND', 'Active', 1, 'PLATFORM', 0),
(MD5('setting-option:zh_CN:message.type.notice'), 'message.type.notice', 'zh_CN', 'SETTING', 'FRONTEND', 'FRONTEND', '通知', 1, 'PLATFORM', 0),
(MD5('setting-option:en_US:message.type.notice'), 'message.type.notice', 'en_US', 'SETTING', 'FRONTEND', 'FRONTEND', 'Notification', 1, 'PLATFORM', 0),
(MD5('setting-option:zh_CN:value.set.notice.priority.low'), 'value.set.notice.priority.low', 'zh_CN', 'SETTING', 'FRONTEND', 'FRONTEND', '低', 1, 'PLATFORM', 0),
(MD5('setting-option:en_US:value.set.notice.priority.low'), 'value.set.notice.priority.low', 'en_US', 'SETTING', 'FRONTEND', 'FRONTEND', 'Low', 1, 'PLATFORM', 0),
(MD5('setting-option:zh_CN:value.set.notice.priority.medium'), 'value.set.notice.priority.medium', 'zh_CN', 'SETTING', 'FRONTEND', 'FRONTEND', '中', 1, 'PLATFORM', 0),
(MD5('setting-option:en_US:value.set.notice.priority.medium'), 'value.set.notice.priority.medium', 'en_US', 'SETTING', 'FRONTEND', 'FRONTEND', 'Medium', 1, 'PLATFORM', 0),
(MD5('setting-option:zh_CN:value.set.notice.priority.high'), 'value.set.notice.priority.high', 'zh_CN', 'SETTING', 'FRONTEND', 'FRONTEND', '高', 1, 'PLATFORM', 0),
(MD5('setting-option:en_US:value.set.notice.priority.high'), 'value.set.notice.priority.high', 'en_US', 'SETTING', 'FRONTEND', 'FRONTEND', 'High', 1, 'PLATFORM', 0),
(MD5('setting-option:zh_CN:value.set.file.storage.local'), 'value.set.file.storage.local', 'zh_CN', 'SETTING', 'FRONTEND', 'FRONTEND', '本地存储', 1, 'PLATFORM', 0),
(MD5('setting-option:en_US:value.set.file.storage.local'), 'value.set.file.storage.local', 'en_US', 'SETTING', 'FRONTEND', 'FRONTEND', 'Local storage', 1, 'PLATFORM', 0),
(MD5('setting-option:zh_CN:value.set.file.storage.minio'), 'value.set.file.storage.minio', 'zh_CN', 'SETTING', 'FRONTEND', 'FRONTEND', 'MinIO', 1, 'PLATFORM', 0),
(MD5('setting-option:en_US:value.set.file.storage.minio'), 'value.set.file.storage.minio', 'en_US', 'SETTING', 'FRONTEND', 'FRONTEND', 'MinIO', 1, 'PLATFORM', 0)
ON DUPLICATE KEY UPDATE ID = ID;

INSERT INTO PEACH_MULTI_MESSAGE (ID, MESSAGE_KEY, LOCALE, MODULE_CODE, MESSAGE_TYPE, USAGE_SCOPE, MESSAGE_CONTENT, STATUS, ORG_ID, IS_DELETE)
VALUES
(MD5('platform-setting:zh_CN:response.200'), 'response.200', 'zh_CN', 'SETTING', 'RESPONSE', 'BACKEND', '成功', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:response.200'), 'response.200', 'en_US', 'SETTING', 'RESPONSE', 'BACKEND', 'Success', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:response.500'), 'response.500', 'zh_CN', 'SETTING', 'RESPONSE', 'BACKEND', '服务器内部错误', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:response.500'), 'response.500', 'en_US', 'SETTING', 'RESPONSE', 'BACKEND', 'Internal server error', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:Parameter was not found'), 'Parameter was not found', 'zh_CN', 'SETTING', 'ERROR', 'BACKEND', '参数不存在', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:Parameter was not found'), 'Parameter was not found', 'en_US', 'SETTING', 'ERROR', 'BACKEND', 'Parameter was not found', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:Parameter code already exists'), 'Parameter code already exists', 'zh_CN', 'SETTING', 'ERROR', 'BACKEND', '参数编码已存在', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:Parameter code already exists'), 'Parameter code already exists', 'en_US', 'SETTING', 'ERROR', 'BACKEND', 'Parameter code already exists', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:Parameter is unavailable'), 'Parameter is unavailable', 'zh_CN', 'SETTING', 'ERROR', 'BACKEND', '参数不可用', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:Parameter is unavailable'), 'Parameter is unavailable', 'en_US', 'SETTING', 'ERROR', 'BACKEND', 'Parameter is unavailable', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:Platform setting was not found'), 'Platform setting was not found', 'zh_CN', 'SETTING', 'ERROR', 'BACKEND', '公共配置不存在', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:Platform setting was not found'), 'Platform setting was not found', 'en_US', 'SETTING', 'ERROR', 'BACKEND', 'Platform setting was not found', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:Notice was not found'), 'Notice was not found', 'zh_CN', 'SETTING', 'ERROR', 'BACKEND', '公告不存在', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:Notice was not found'), 'Notice was not found', 'en_US', 'SETTING', 'ERROR', 'BACKEND', 'Notice was not found', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:Notice is unavailable'), 'Notice is unavailable', 'zh_CN', 'SETTING', 'ERROR', 'BACKEND', '公告不可用或已撤回', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:Notice is unavailable'), 'Notice is unavailable', 'en_US', 'SETTING', 'ERROR', 'BACKEND', 'Notice is unavailable or has been revoked', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:Notice audience is empty or outside the authorized scope'), 'Notice audience is empty or outside the authorized scope', 'zh_CN', 'SETTING', 'ERROR', 'BACKEND', '受众为空或超出授权范围', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:Notice audience is empty or outside the authorized scope'), 'Notice audience is empty or outside the authorized scope', 'en_US', 'SETTING', 'ERROR', 'BACKEND', 'Notice audience is empty or outside the authorized scope', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:Revoke the published notice before publishing a new version'), 'Revoke the published notice before publishing a new version', 'zh_CN', 'SETTING', 'ERROR', 'BACKEND', '请先撤回已发布公告', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:Revoke the published notice before publishing a new version'), 'Revoke the published notice before publishing a new version', 'en_US', 'SETTING', 'ERROR', 'BACKEND', 'Revoke the published notice before publishing a new version', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:Notice statistics are unavailable'), 'Notice statistics are unavailable', 'zh_CN', 'SETTING', 'ERROR', 'BACKEND', '无权查看公告统计', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:Notice statistics are unavailable'), 'Notice statistics are unavailable', 'en_US', 'SETTING', 'ERROR', 'BACKEND', 'Notice statistics are unavailable', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:Invalid notice effective period'), 'Invalid notice effective period', 'zh_CN', 'SETTING', 'ERROR', 'BACKEND', '公告生效时间不合法', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:Invalid notice effective period'), 'Invalid notice effective period', 'en_US', 'SETTING', 'ERROR', 'BACKEND', 'Invalid notice effective period', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:Value set is unavailable'), 'Value set is unavailable', 'zh_CN', 'SETTING', 'ERROR', 'BACKEND', '值集不可用', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:Value set is unavailable'), 'Value set is unavailable', 'en_US', 'SETTING', 'ERROR', 'BACKEND', 'Value set is unavailable', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:Invalid option page'), 'Invalid option page', 'zh_CN', 'SETTING', 'ERROR', 'BACKEND', '候选查询分页不合法', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:Invalid option page'), 'Invalid option page', 'en_US', 'SETTING', 'ERROR', 'BACKEND', 'Invalid option page', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:Built-in dictionary codes cannot be removed'), 'Built-in dictionary codes cannot be removed', 'zh_CN', 'SETTING', 'ERROR', 'BACKEND', '内置字典编码不能删除', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:Built-in dictionary codes cannot be removed'), 'Built-in dictionary codes cannot be removed', 'en_US', 'SETTING', 'ERROR', 'BACKEND', 'Built-in dictionary codes cannot be removed', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:Built-in parameter cannot be deleted'), 'Built-in parameter cannot be deleted', 'zh_CN', 'SETTING', 'ERROR', 'BACKEND', '内置业务参数不能删除', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:Built-in parameter cannot be deleted'), 'Built-in parameter cannot be deleted', 'en_US', 'SETTING', 'ERROR', 'BACKEND', 'Built-in parameter cannot be deleted', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:notice.manage'), 'notice.manage', 'zh_CN', 'SETTING', 'TEXT', 'FRONTEND', '公告管理', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:notice.manage'), 'notice.manage', 'en_US', 'SETTING', 'TEXT', 'FRONTEND', 'Announcements', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:notice.required'), 'notice.required', 'zh_CN', 'SETTING', 'TEXT', 'FRONTEND', '请填写公告编码、中文标题和正文', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:notice.required'), 'notice.required', 'en_US', 'SETTING', 'TEXT', 'FRONTEND', 'Enter an announcement code, Chinese title and content', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:notice.code'), 'notice.code', 'zh_CN', 'SETTING', 'TEXT', 'FRONTEND', '公告编码', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:notice.code'), 'notice.code', 'en_US', 'SETTING', 'TEXT', 'FRONTEND', 'Announcement code', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:notice.unique'), 'notice.unique', 'zh_CN', 'SETTING', 'TEXT', 'FRONTEND', '去重用户', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:notice.unique'), 'notice.unique', 'en_US', 'SETTING', 'TEXT', 'FRONTEND', 'Unique users', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:notice.roleHint'), 'notice.roleHint', 'zh_CN', 'SETTING', 'TEXT', 'FRONTEND', '所选角色编码在每个目标机构内匹配，接收人按机构去重。', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:notice.roleHint'), 'notice.roleHint', 'en_US', 'SETTING', 'TEXT', 'FRONTEND', 'Selected role codes apply within each target organization. Recipients are deduplicated per organization.', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:ip.enabled'), 'ip.enabled', 'zh_CN', 'SETTING', 'TEXT', 'FRONTEND', 'IP白名单已启用，空规则会拒绝访问', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:ip.enabled'), 'ip.enabled', 'en_US', 'SETTING', 'TEXT', 'FRONTEND', 'IP allowlist is enabled. Empty rules deny access.', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:ip.disabled'), 'ip.disabled', 'zh_CN', 'SETTING', 'TEXT', 'FRONTEND', 'IP白名单未启用', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:ip.disabled'), 'ip.disabled', 'en_US', 'SETTING', 'TEXT', 'FRONTEND', 'IP allowlist is disabled', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:ip.enable'), 'ip.enable', 'zh_CN', 'SETTING', 'TEXT', 'FRONTEND', '启用', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:ip.enable'), 'ip.enable', 'en_US', 'SETTING', 'TEXT', 'FRONTEND', 'Enable', 1, 'PLATFORM', 0),
(MD5('platform-setting:zh_CN:ip.disable'), 'ip.disable', 'zh_CN', 'SETTING', 'TEXT', 'FRONTEND', '停用', 1, 'PLATFORM', 0),
(MD5('platform-setting:en_US:ip.disable'), 'ip.disable', 'en_US', 'SETTING', 'TEXT', 'FRONTEND', 'Disable', 1, 'PLATFORM', 0)
ON DUPLICATE KEY UPDATE ID = ID;

INSERT INTO PEACH_RESOURCE (RESOURCE_ID, FUNC_CODE, RESOURCE_TYPE, RESOURCE_CODE, RESOURCE_NAME, IS_DELETE)
SELECT MD5(CONCAT('setting-runtime:', d.RESOURCE_CODE)), f.FUNC_CODE, 'API', d.RESOURCE_CODE, '平台配置接口', 0
FROM PEACH_FUNCTION f JOIN (
    SELECT 'GET:/api/setting/ipWhitelist/policy' AS RESOURCE_CODE
    UNION ALL SELECT 'POST:/api/setting/ipWhitelist/policy'
) d
WHERE f.FUNC_URL = '/ip-whitelist' AND COALESCE(f.IS_DELETE, 0) = 0
ON DUPLICATE KEY UPDATE IS_DELETE = 0;

INSERT INTO PEACH_AUTH_RESOURCE (RESOURCE_ID, ORG_ID, PARTY_CODE, FUNC_CODE, OP_TYPE, RESOURCE_CODE, RESOURCE_NAME, IS_DELETE)
SELECT MD5(CONCAT('setting-runtime:', af.ORG_ID, ':', af.PARTY_CODE, ':', r.RESOURCE_ID)),
       af.ORG_ID, af.PARTY_CODE, r.FUNC_CODE, 'API', r.RESOURCE_CODE, '平台配置接口', 0
FROM PEACH_AUTH_FUNCTION af
JOIN PEACH_RESOURCE r ON r.FUNC_CODE = af.FUNC_CODE
JOIN PEACH_ROLE roleInfo ON roleInfo.ORG_ID = af.ORG_ID AND roleInfo.ROLE_CODE = af.PARTY_CODE
  AND roleInfo.ROLE_CODE = 'RL0001' AND roleInfo.ROLE_TYPE = 'SYSTEM'
WHERE r.RESOURCE_NAME = '平台配置接口' AND af.STATE IN ('ENABLE', 'ENABLED') AND af.PARTY_TYPE = 'ROLE'
  AND COALESCE(af.IS_DELETE, 0) = 0 AND COALESCE(r.IS_DELETE, 0) = 0
  AND COALESCE(roleInfo.IS_DELETE, 0) = 0
ON DUPLICATE KEY UPDATE IS_DELETE = 0;

INSERT INTO PEACH_MULTI_MESSAGE (ID, MESSAGE_KEY, LOCALE, MODULE_CODE, MESSAGE_TYPE, USAGE_SCOPE, MESSAGE_CONTENT, STATUS, ORG_ID, IS_DELETE)
VALUES
(MD5('gateway.ip.denied:zh_CN'), 'gateway.ip.denied', 'zh_CN', 'GATEWAY', 'EXCEPTION', 'BACKEND', '当前IP不在允许范围内', 1, 'PLATFORM', 0),
(MD5('gateway.ip.denied:en_US'), 'gateway.ip.denied', 'en_US', 'GATEWAY', 'EXCEPTION', 'BACKEND', 'IP access is denied', 1, 'PLATFORM', 0),
(MD5('gateway.ip.unavailable:zh_CN'), 'gateway.ip.unavailable', 'zh_CN', 'GATEWAY', 'EXCEPTION', 'BACKEND', '入口策略暂不可用，请稍后重试', 1, 'PLATFORM', 0),
(MD5('gateway.ip.unavailable:en_US'), 'gateway.ip.unavailable', 'en_US', 'GATEWAY', 'EXCEPTION', 'BACKEND', 'IP policy is unavailable', 1, 'PLATFORM', 0)
ON DUPLICATE KEY UPDATE ID = ID;
