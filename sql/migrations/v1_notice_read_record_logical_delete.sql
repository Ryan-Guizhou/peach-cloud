-- Preserve historical rows while adding logical deletion for legacy notice reads.
-- Run against an offline current-organization-model copy before the current V1 transfer.
SET @peach_notice_read_delete_ddl = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'PEACH_NOTICE_READ_RECORD'
              AND COLUMN_NAME = 'IS_DELETE'),
    'SELECT 1',
    'ALTER TABLE PEACH_NOTICE_READ_RECORD ADD COLUMN IS_DELETE tinyint(1) DEFAULT 0 COMMENT ''是否删除'' AFTER MODIFIER_ID'
);
PREPARE peach_notice_read_delete_stmt FROM @peach_notice_read_delete_ddl;
EXECUTE peach_notice_read_delete_stmt;
DEALLOCATE PREPARE peach_notice_read_delete_stmt;
SET @peach_notice_read_delete_ddl = NULL;
