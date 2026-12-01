-- Add the durable account authorization version without promoting any existing account.
-- Existing installations require an explicitly approved migration and full session invalidation.
SET @PEACH_DDL = (
    SELECT IF(
        EXISTS (
            SELECT 1
            FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'PEACH_USER'
              AND COLUMN_NAME = 'AUTH_VERSION'
        ),
        'SELECT 1',
        'ALTER TABLE PEACH_USER ADD COLUMN AUTH_VERSION BIGINT NOT NULL DEFAULT 0 COMMENT ''全局身份授权版本'' AFTER PASSWD_MODIFY_TIME'
    )
);
PREPARE PEACH_STMT FROM @PEACH_DDL;
EXECUTE PEACH_STMT;
DEALLOCATE PREPARE PEACH_STMT;
