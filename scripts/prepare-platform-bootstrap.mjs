import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';

// 只写本地受控 SQL，不连接数据库；密码不进入命令行、源码或控制台输出。
const code = process.env.PEACH_BOOTSTRAP_USER_CODE;
const name = process.env.PEACH_BOOTSTRAP_USER_NAME ?? code;
const password = process.env.PEACH_BOOTSTRAP_PASSWORD;
if (!code || !/^[A-Za-z0-9_.-]{3,32}$/.test(code) || !name || name.length > 50
    || !password || password.length < 12 || Buffer.byteLength(password, 'utf8') > 62) {
  throw new Error('Supply PEACH_BOOTSTRAP_USER_CODE, optional PEACH_BOOTSTRAP_USER_NAME and a 12+ character password of at most 62 UTF-8 bytes.');
}
const output = path.resolve('runtime/bootstrap/platform-account.sql');
fs.mkdirSync(path.dirname(output), { recursive: true });
if (fs.existsSync(output)) throw new Error('Bootstrap artifact already exists; review and remove it explicitly before preparing another.');
const salt = crypto.randomBytes(16);
const hash = `pbkdf2-sha256$600000$${salt.toString('base64')}$${crypto.pbkdf2Sync(password, salt, 600000, 32, 'sha256').toString('base64')}`;
const quoted = value => `'${value.replaceAll('\\', '\\\\').replaceAll("'", "''")}'`;
const uid = crypto.randomUUID().replaceAll('-', '');
const sql = `-- Run only after V1 in a controlled maintenance window. Never commit this generated file.
DROP PROCEDURE IF EXISTS PEACH_CREATE_FIRST_PLATFORM_ACCOUNT;
DELIMITER $$
CREATE PROCEDURE PEACH_CREATE_FIRST_PLATFORM_ACCOUNT()
BEGIN
    DECLARE role_id VARCHAR(32);
    DECLARE member_count INT;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION BEGIN ROLLBACK; RESIGNAL; END;
    START TRANSACTION;
    SELECT ROLE_ID INTO role_id FROM PEACH_ROLE
      WHERE ROLE_KEY = 'PLATFORM_SUPER_ADMIN' AND AUTH_DOMAIN = 'PLATFORM'
        AND STATUS = 'ENABLE' AND IS_DELETE = 0 FOR UPDATE;
    IF role_id IS NULL THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Protected role unavailable'; END IF;
    SELECT COUNT(*) INTO member_count FROM PEACH_PLATFORM_MEMBER;
    IF member_count != 0 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Platform is already initialized'; END IF;
    INSERT INTO PEACH_USER (USER_ID, USER_CODE, USER_NAME, PASSWORD, STATUS, AUTH_MODE, IS_DELETE, IS_MODIFY, AUTH_VERSION, CREATED_TIME)
      VALUES ('${uid}', ${quoted(code.toLowerCase())}, ${quoted(name)}, ${quoted(hash)}, 'ENABLE', 'LOCAL', 0, 1, 0, DATE_FORMAT(NOW(), '%Y-%m-%d %H:%i:%s'));
    INSERT INTO PEACH_PLATFORM_MEMBER (ID, USER_ID, STATUS, JOIN_TIME, CREATED_TIME, IS_DELETE)
      VALUES (REPLACE(UUID(),'-',''), '${uid}', 'ENABLE', DATE_FORMAT(NOW(), '%Y-%m-%d %H:%i:%s'), DATE_FORMAT(NOW(), '%Y-%m-%d %H:%i:%s'), 0);
    INSERT INTO PEACH_AUTH_PARTY (ID, ROLE_ID, USER_ID, ROLE_CODE, ROLE_TYPE, PARTY_CODE, PARTY_TYPE, SCOPE_TYPE, SCOPE_REF, STATUS, CREATED_TIME, IS_DELETE)
      VALUES (REPLACE(UUID(),'-',''), role_id, '${uid}', 'PLATFORM_SUPER_ADMIN', 'SYSTEM', '${uid}', 'USER', 'PLATFORM', 'PLATFORM', 'ENABLE', DATE_FORMAT(NOW(), '%Y-%m-%d %H:%i:%s'), 0);
    UPDATE PEACH_AUTH_REVISION SET AUTH_VERSION = AUTH_VERSION + 1, GENERATION = REPLACE(UUID(),'-',''), STATE = 'PENDING'
      WHERE DOMAIN_KEY = 'GLOBAL';
    COMMIT;
END$$
DELIMITER ;
CALL PEACH_CREATE_FIRST_PLATFORM_ACCOUNT();
DROP PROCEDURE IF EXISTS PEACH_CREATE_FIRST_PLATFORM_ACCOUNT;
`;
fs.writeFileSync(output, sql, { encoding: 'utf8', flag: 'wx', mode: 0o600 });
delete process.env.PEACH_BOOTSTRAP_PASSWORD;
console.log('Prepared runtime/bootstrap/platform-account.sql. No database action was performed.');
