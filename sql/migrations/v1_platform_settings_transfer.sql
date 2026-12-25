-- Install in a fresh target schema initialized by the CURRENT packaged Flyway V1.
-- Upgrade an OFFLINE COPY of the old schema with v1_platform_settings.sql first.
-- Stop all writers and scheduler/message consumers for both schemas before CALL.
-- This file only installs the procedure. It does not transfer data automatically.
-- CALL PEACH_TRANSFER_PLATFORM_SETTINGS('upgraded_source_copy', 'fresh_target_schema');
-- The second argument must match DATABASE(). Never use an existing business schema as target.
-- Source data/history are read only. Target Flyway history is never copied or repaired.
DELIMITER $$
DROP PROCEDURE IF EXISTS PEACH_TRANSFER_PLATFORM_SETTINGS$$
CREATE PROCEDURE PEACH_TRANSFER_PLATFORM_SETTINGS(IN source_schema varchar(64), IN confirm_target varchar(64))
BEGIN
    DECLARE target_schema varchar(64);
    DECLARE current_table varchar(64);
    DECLARE column_list longtext;
    DECLARE next_counter bigint unsigned;
    DECLARE copied_rows bigint;
    DECLARE v_dependency_level int DEFAULT 0;
    DECLARE ordered_tables int DEFAULT 0;
    DECLARE finished boolean DEFAULT false;
    DECLARE data_committed boolean DEFAULT false;
    DECLARE previous_concat_limit bigint unsigned;
    DECLARE previous_sql_mode text;
    DECLARE delete_tables CURSOR FOR
        SELECT TABLE_NAME FROM PEACH_TRANSFER_ORDER ORDER BY DEPENDENCY_LEVEL DESC, TABLE_NAME DESC;
    DECLARE insert_tables CURSOR FOR
        SELECT TABLE_NAME FROM PEACH_TRANSFER_ORDER ORDER BY DEPENDENCY_LEVEL, TABLE_NAME;
    DECLARE counters CURSOR FOR
        SELECT TABLE_NAME, AUTO_INCREMENT FROM information_schema.TABLES
        WHERE TABLE_SCHEMA = source_schema AND TABLE_NAME != 'PEACH_FLYWAY_HISTORY'
          AND TABLE_TYPE = 'BASE TABLE' AND AUTO_INCREMENT IS NOT NULL ORDER BY TABLE_NAME;
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET finished = true;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        DROP TEMPORARY TABLE IF EXISTS PEACH_TRANSFER_DONE;
        DROP TEMPORARY TABLE IF EXISTS PEACH_TRANSFER_ORDER;
        IF previous_concat_limit IS NOT NULL THEN
            SET SESSION group_concat_max_len = previous_concat_limit;
        END IF;
        IF previous_sql_mode IS NOT NULL THEN
            SET SESSION sql_mode = previous_sql_mode;
        END IF;
        SET @peach_transfer_sql = NULL;
        SET @peach_transfer_count = NULL;
        IF data_committed THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Data transfer committed; counter restoration failed. Keep services stopped and rerun the transfer.';
        ELSE
            RESIGNAL;
        END IF;
    END;

    SET target_schema = DATABASE();
    SET previous_concat_limit = @@SESSION.group_concat_max_len;
    SET previous_sql_mode = @@SESSION.sql_mode;
    IF target_schema IS NULL OR source_schema IS NULL OR confirm_target IS NULL
        OR BINARY confirm_target != BINARY target_schema OR LOWER(source_schema) = LOWER(target_schema)
        OR LOWER(target_schema) IN ('mysql', 'sys', 'information_schema', 'performance_schema')
        OR LOWER(source_schema) IN ('mysql', 'sys', 'information_schema', 'performance_schema') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Select a distinct fresh target and explicitly confirm its schema name.';
    END IF;
    IF @@SESSION.autocommit != 1 OR @@SESSION.foreign_key_checks != 1 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Use a dedicated autocommit session with foreign key checks enabled.';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.SCHEMATA WHERE SCHEMA_NAME = source_schema) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'The upgraded source copy does not exist.';
    END IF;
    IF (SELECT COUNT(*) FROM PEACH_FLYWAY_HISTORY WHERE SUCCESS = 1 AND VERSION = '1' AND TYPE = 'JDBC') != 1
        OR (SELECT COUNT(*) FROM PEACH_FLYWAY_HISTORY WHERE VERSION IS NOT NULL) != 1
        OR EXISTS (SELECT 1 FROM PEACH_FLYWAY_HISTORY WHERE SUCCESS != 1 OR TYPE = 'BASELINE') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Initialize the target using the current packaged Flyway V1 before transfer.';
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.TABLES
        WHERE TABLE_SCHEMA IN (source_schema, target_schema) AND TABLE_NAME != 'PEACH_FLYWAY_HISTORY'
          AND (TABLE_TYPE != 'BASE TABLE' OR COALESCE(ENGINE, '') != 'InnoDB'))
        OR EXISTS (SELECT 1 FROM information_schema.TRIGGERS WHERE TRIGGER_SCHEMA IN (source_schema, target_schema)) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Transfer requires InnoDB tables without views or triggers in both schemas.';
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.TABLES s
        LEFT JOIN information_schema.TABLES t ON t.TABLE_SCHEMA = target_schema AND t.TABLE_NAME = s.TABLE_NAME
        WHERE s.TABLE_SCHEMA = source_schema AND s.TABLE_NAME != 'PEACH_FLYWAY_HISTORY' AND t.TABLE_NAME IS NULL)
        OR EXISTS (SELECT 1 FROM information_schema.TABLES t
        LEFT JOIN information_schema.TABLES s ON s.TABLE_SCHEMA = source_schema AND s.TABLE_NAME = t.TABLE_NAME
        WHERE t.TABLE_SCHEMA = target_schema AND t.TABLE_NAME != 'PEACH_FLYWAY_HISTORY' AND s.TABLE_NAME IS NULL) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Source and target table sets differ. Complete reviewed schema migrations on the source copy first.';
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.COLUMNS s
        LEFT JOIN information_schema.COLUMNS t ON t.TABLE_SCHEMA = target_schema AND t.TABLE_NAME = s.TABLE_NAME AND t.COLUMN_NAME = s.COLUMN_NAME
        WHERE s.TABLE_SCHEMA = source_schema AND s.TABLE_NAME != 'PEACH_FLYWAY_HISTORY'
          AND (t.COLUMN_NAME IS NULL OR s.COLUMN_TYPE != t.COLUMN_TYPE OR s.IS_NULLABLE != t.IS_NULLABLE
            OR NOT (s.CHARACTER_SET_NAME <=> t.CHARACTER_SET_NAME) OR NOT (s.COLLATION_NAME <=> t.COLLATION_NAME)
            OR s.EXTRA != t.EXTRA OR s.GENERATION_EXPRESSION != t.GENERATION_EXPRESSION))
        OR EXISTS (SELECT 1 FROM information_schema.COLUMNS t
        LEFT JOIN information_schema.COLUMNS s ON s.TABLE_SCHEMA = source_schema AND s.TABLE_NAME = t.TABLE_NAME AND s.COLUMN_NAME = t.COLUMN_NAME
        WHERE t.TABLE_SCHEMA = target_schema AND t.TABLE_NAME != 'PEACH_FLYWAY_HISTORY' AND s.COLUMN_NAME IS NULL)
        OR EXISTS (SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA IN (source_schema, target_schema) AND TABLE_NAME != 'PEACH_FLYWAY_HISTORY' AND GENERATION_EXPRESSION != '') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Column types, nullability or collation differ, or generated columns exist. Resolve them before transfer.';
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.KEY_COLUMN_USAGE
        WHERE TABLE_SCHEMA IN (source_schema, target_schema) AND REFERENCED_TABLE_NAME IS NOT NULL
          AND (REFERENCED_TABLE_SCHEMA != TABLE_SCHEMA OR TABLE_NAME = REFERENCED_TABLE_NAME
            OR REFERENCED_TABLE_NAME = 'PEACH_FLYWAY_HISTORY')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Cross-schema, self-referencing or history foreign keys require a separate reviewed transfer.';
    END IF;

    DROP TEMPORARY TABLE IF EXISTS PEACH_TRANSFER_DONE;
    DROP TEMPORARY TABLE IF EXISTS PEACH_TRANSFER_ORDER;
    CREATE TEMPORARY TABLE PEACH_TRANSFER_ORDER (
        TABLE_NAME varchar(64) NOT NULL PRIMARY KEY,
        DEPENDENCY_LEVEL int DEFAULT NULL
    ) ENGINE=InnoDB;
    CREATE TEMPORARY TABLE PEACH_TRANSFER_DONE (TABLE_NAME varchar(64) NOT NULL PRIMARY KEY) ENGINE=InnoDB;
    INSERT INTO PEACH_TRANSFER_ORDER (TABLE_NAME)
    SELECT TABLE_NAME FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = target_schema AND TABLE_TYPE = 'BASE TABLE' AND TABLE_NAME != 'PEACH_FLYWAY_HISTORY';
    WHILE EXISTS (SELECT 1 FROM PEACH_TRANSFER_ORDER WHERE DEPENDENCY_LEVEL IS NULL) DO
        UPDATE PEACH_TRANSFER_ORDER o SET DEPENDENCY_LEVEL = v_dependency_level
        WHERE o.DEPENDENCY_LEVEL IS NULL AND NOT EXISTS (
            SELECT 1 FROM information_schema.KEY_COLUMN_USAGE k
            LEFT JOIN PEACH_TRANSFER_DONE d ON d.TABLE_NAME = k.REFERENCED_TABLE_NAME
            WHERE k.TABLE_SCHEMA = target_schema AND k.TABLE_NAME = o.TABLE_NAME
              AND k.REFERENCED_TABLE_NAME IS NOT NULL AND d.TABLE_NAME IS NULL);
        SET ordered_tables = ROW_COUNT();
        IF ordered_tables = 0 THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Cyclic target foreign keys require a separate reviewed transfer.';
        END IF;
        INSERT INTO PEACH_TRANSFER_DONE (TABLE_NAME)
        SELECT TABLE_NAME FROM PEACH_TRANSFER_ORDER WHERE DEPENDENCY_LEVEL = v_dependency_level;
        SET v_dependency_level = v_dependency_level + 1;
    END WHILE;

    SET SESSION group_concat_max_len = 1048576;
    IF FIND_IN_SET('NO_AUTO_VALUE_ON_ZERO', previous_sql_mode) = 0 THEN
        SET SESSION sql_mode = CONCAT_WS(',', NULLIF(previous_sql_mode, ''), 'NO_AUTO_VALUE_ON_ZERO');
    END IF;
    START TRANSACTION;
    SET finished = false;
    OPEN delete_tables;
    delete_loop: LOOP
        FETCH delete_tables INTO current_table;
        IF finished THEN LEAVE delete_loop; END IF;
        SET @peach_transfer_sql = CONCAT('DELETE FROM `', REPLACE(target_schema, '`', '``'), '`.`', REPLACE(current_table, '`', '``'), '`');
        PREPARE peach_transfer_statement FROM @peach_transfer_sql;
        EXECUTE peach_transfer_statement;
        DEALLOCATE PREPARE peach_transfer_statement;
    END LOOP;
    CLOSE delete_tables;

    SET finished = false;
    OPEN insert_tables;
    insert_loop: LOOP
        FETCH insert_tables INTO current_table;
        IF finished THEN LEAVE insert_loop; END IF;
        SELECT GROUP_CONCAT(CONCAT('`', REPLACE(COLUMN_NAME, '`', '``'), '`') ORDER BY ORDINAL_POSITION SEPARATOR ',')
        INTO column_list FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = target_schema AND TABLE_NAME = current_table;
        SET @peach_transfer_sql = CONCAT('INSERT INTO `', REPLACE(target_schema, '`', '``'), '`.`', REPLACE(current_table, '`', '``'), '` (', column_list,
            ') SELECT ', column_list, ' FROM `', REPLACE(source_schema, '`', '``'), '`.`', REPLACE(current_table, '`', '``'), '`');
        PREPARE peach_transfer_statement FROM @peach_transfer_sql;
        EXECUTE peach_transfer_statement;
        SET copied_rows = ROW_COUNT();
        DEALLOCATE PREPARE peach_transfer_statement;
        SET @peach_transfer_sql = CONCAT('SELECT COUNT(*) INTO @peach_transfer_count FROM `', REPLACE(source_schema, '`', '``'), '`.`', REPLACE(current_table, '`', '``'), '`');
        PREPARE peach_transfer_statement FROM @peach_transfer_sql;
        EXECUTE peach_transfer_statement;
        DEALLOCATE PREPARE peach_transfer_statement;
        IF copied_rows != @peach_transfer_count THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Source changed or row count differed. Data transfer rolled back.';
        END IF;
    END LOOP;
    CLOSE insert_tables;
    COMMIT;
    SET data_committed = true;

    -- AUTO_INCREMENT is DDL: restore counters after the atomic data copy, preserving consumed IDs.
    -- On failure, keep both schemas offline and rerun this idempotent transfer before switching over.
    SET finished = false;
    OPEN counters;
    counter_loop: LOOP
        FETCH counters INTO current_table, next_counter;
        IF finished THEN LEAVE counter_loop; END IF;
        SET @peach_transfer_sql = CONCAT('ALTER TABLE `', REPLACE(target_schema, '`', '``'), '`.`', REPLACE(current_table, '`', '``'), '` AUTO_INCREMENT = ', next_counter);
        PREPARE peach_transfer_statement FROM @peach_transfer_sql;
        EXECUTE peach_transfer_statement;
        DEALLOCATE PREPARE peach_transfer_statement;
    END LOOP;
    CLOSE counters;
    DROP TEMPORARY TABLE PEACH_TRANSFER_DONE;
    DROP TEMPORARY TABLE PEACH_TRANSFER_ORDER;
    SET SESSION group_concat_max_len = previous_concat_limit;
    SET SESSION sql_mode = previous_sql_mode;
    SET @peach_transfer_sql = NULL;
    SET @peach_transfer_count = NULL;
END$$
DELIMITER ;
