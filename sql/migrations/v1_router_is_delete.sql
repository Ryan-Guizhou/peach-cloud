-- Add the logical delete flag to PEACH_ROUTER. Idempotent. Result matches the v1 baseline.
SET NAMES utf8mb4;
SET @ROUTER_DDL = (
    SELECT IF(
        NOT EXISTS (
            SELECT 1
            FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'PEACH_ROUTER'
              AND COLUMN_NAME = 'IS_DELETE'
        ),
        'ALTER TABLE PEACH_ROUTER ADD COLUMN IS_DELETE tinyint(1) DEFAULT 0 COMMENT ''是否删除'' AFTER TENANT_ID',
        'SELECT 1'
    )
);
PREPARE ROUTER_STMT FROM @ROUTER_DDL;
EXECUTE ROUTER_STMT;
DEALLOCATE PREPARE ROUTER_STMT;
