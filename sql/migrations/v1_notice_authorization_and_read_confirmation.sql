-- Review-only MySQL 5.7 migration. No historical reads or recipients are inferred.
-- Retire application instances that write the legacy tenantless Redis notice-read queue
-- before applying the new service. Existing queued keys require explicit offline review;
-- they cannot be trusted as authenticated cross-tenant read confirmations.
SET @PEACH_DDL = (SELECT IF(EXISTS (
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'PEACH_NOTICE' AND COLUMN_NAME = 'IS_DELETE'
), 'SELECT 1', 'ALTER TABLE PEACH_NOTICE ADD COLUMN IS_DELETE TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''Logical deletion'''));
PREPARE PEACH_STMT FROM @PEACH_DDL;
EXECUTE PEACH_STMT;
DEALLOCATE PREPARE PEACH_STMT;

ALTER TABLE PEACH_NOTICE MODIFY ORG_ID VARCHAR(32) DEFAULT NULL COMMENT 'Business organization; null means tenant notice';
ALTER TABLE PEACH_NOTICE_READ_RECORD MODIFY ORG_ID VARCHAR(32) DEFAULT NULL COMMENT 'Notice business organization';
