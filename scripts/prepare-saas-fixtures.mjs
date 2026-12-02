import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';

// 生成隔离验收租户的待开通记录；不连接数据库、不创建密码、不跳过本人接受与真实开通步骤。
const ownerA = process.env.PEACH_FIXTURE_OWNER_A_ID;
const ownerB = process.env.PEACH_FIXTURE_OWNER_B_ID;
const operator = process.env.PEACH_FIXTURE_OPERATOR_ID;
if ([ownerA, ownerB, operator].some(value => !value || !/^[a-fA-F0-9]{32}$/.test(value))) {
  throw new Error('Supply PEACH_FIXTURE_OWNER_A_ID, PEACH_FIXTURE_OWNER_B_ID and PEACH_FIXTURE_OPERATOR_ID as existing account IDs.');
}
if (ownerA === operator || ownerB === operator) throw new Error('Fixture owners must be independent from the platform operator.');
const output = path.resolve('runtime/bootstrap/saas-fixtures.sql');
fs.mkdirSync(path.dirname(output), { recursive: true });
if (fs.existsSync(output)) throw new Error('Fixture artifact already exists; review it before preparing another.');
const uuid = () => crypto.randomUUID().replaceAll('-', '');
const steps = ['AUTH_ROOT', 'AUTH_ROLE', 'AUTH_OWNER', 'ENTITLEMENT', 'SETTING', 'CODE_RULE', 'MODULE_CHECK', 'ACTIVATE'];
let sql = `-- Isolated development database only. Execute manually after schema and catalogue initialization.
-- Owners must sign in and accept their invitations. No tenant is pre-activated.
DROP PROCEDURE IF EXISTS PEACH_PREPARE_SAAS_FIXTURES;
DELIMITER $$
CREATE PROCEDURE PEACH_PREPARE_SAAS_FIXTURES()
BEGIN
  DECLARE account_count INT;
  DECLARE EXIT HANDLER FOR SQLEXCEPTION BEGIN ROLLBACK; RESIGNAL; END;
  START TRANSACTION;
  SELECT COUNT(*) INTO account_count FROM PEACH_PLATFORM_MEMBER m
    JOIN PEACH_AUTH_PARTY p ON p.USER_ID=m.USER_ID AND p.AUTH_DOMAIN='PLATFORM'
    JOIN PEACH_ROLE r ON r.ROLE_ID=p.ROLE_ID AND r.ROLE_KEY='PLATFORM_SUPER_ADMIN'
    WHERE m.USER_ID='${operator}' AND m.STATUS='ENABLE' AND m.IS_DELETE=0
      AND p.STATUS='ENABLE' AND p.IS_DELETE=0 AND r.STATUS='ENABLE' AND r.IS_DELETE=0;
  IF account_count=0 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Platform operator unavailable'; END IF;
  SELECT COUNT(*) INTO account_count FROM PEACH_USER WHERE USER_ID IN ('${ownerA}','${ownerB}')
    AND STATUS IN ('ENABLE','1') AND COALESCE(IS_DELETE,0)=0;
  IF account_count!=${ownerA === ownerB ? 1 : 2} THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Fixture owners unavailable'; END IF;
`;
for (const [suffix, mode, owner] of [['A', 'NONE', ownerA], ['B', 'TREE', ownerB]]) {
  const tenant = uuid();
  sql += `  INSERT INTO PEACH_TENANT (ID,TENANT_ID,TENANT_CODE,TENANT_NAME,STATUS,INIT_STATUS,ORG_MODE,CREATE_TIME,CREATOR_ID)
    VALUES ('${uuid()}','${tenant}','SAAS_FIXTURE_${suffix}','SaaS fixture ${suffix}','PENDING','PENDING','${mode}',DATE_FORMAT(NOW(),'%Y-%m-%d %H:%i:%s'),'${operator}');
  INSERT INTO PEACH_TENANT_MEMBER (ID,MEMBER_ID,TENANT_ID,USER_ID,MEMBER_TYPE,STATUS,CREATED_TIME,CREATOR_ID)
    VALUES ('${uuid()}','${uuid()}','${tenant}','${owner}','OWNER','PENDING',DATE_FORMAT(NOW(),'%Y-%m-%d %H:%i:%s'),'${operator}');
`;
  steps.forEach((step, index) => {
    sql += `  INSERT INTO PEACH_TENANT_INIT_TASK (ID,TENANT_ID,TASK_CODE,TASK_NAME,TASK_SEQ,CREATED_TIME,CREATOR_ID)
    VALUES ('${uuid()}','${tenant}','${step}','${step}',${index + 1},DATE_FORMAT(NOW(),'%Y-%m-%d %H:%i:%s'),'${operator}');
`;
  });
}
sql += `  COMMIT;
END$$
DELIMITER ;
CALL PEACH_PREPARE_SAAS_FIXTURES();
DROP PROCEDURE PEACH_PREPARE_SAAS_FIXTURES;
`;
fs.writeFileSync(output, sql, { encoding: 'utf8', mode: 0o600 });
console.log('Prepared runtime/bootstrap/saas-fixtures.sql; no database operation performed.');
