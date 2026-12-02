import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import { fileURLToPath } from 'node:url';

// 仅生成新库的目录与系统配置，不执行数据库操作，不创建客户、账号或授权成员。
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const source = JSON.parse(fs.readFileSync(path.join(root, 'sql/seeds/catalog-source.json'), 'utf8'));
const now = '2026-12-01 00:00:00';
const id = value => crypto.createHash('md5').update(`peach:saas:v1:${value}`).digest('hex');
const platform = new Set(['F0005', 'F0006', 'F0007', 'F0009', 'F0020', 'F0025', 'F0027', 'F0028', 'F0029', 'F0030', 'F0031', 'F0033', 'F0034']);
const shared = new Set(['F0001', 'F0002', 'F0018', 'F0019', 'F0021', 'F0022', 'F0023', 'F0024', 'F0026', 'F0032']);
const retired = new Set(['F0005', 'F0006', 'F0007', 'F0009', 'F0010', 'F0030']);
const required = new Set(['F0001', 'F0002', 'F0003', 'F0004', 'F0008', 'F0023', 'F0036']);
const scope = code => platform.has(code) ? 'PLATFORM' : shared.has(code) ? 'SHARED' : 'TENANT';
const functions = new Map(source.PEACH_FUNCTION.map(row => [row.FUNC_CODE, { ...row }]));
Object.assign(functions.get('F0003'), { FUNC_NAME: '企业成员', FUNC_URL: '/members' });
for (const [code, name, url] of [['F0033', '平台成员与角色', '/platform-members'], ['F0034', '全局权限目录', '/platform-catalog'], ['F0036', '企业信息', '/tenant-profile']]) {
  functions.set(code, { FUNC_CODE: code, FUNC_NAME: name, FUNC_URL: url });
}

const resources = new Map();
function resource(func, type, code, name = code, privileged = false) {
  if (!functions.has(func) || retired.has(func)) return;
  if (code.includes('/export') || (func === 'F0003' && /user:(?:add|update|delete)|\/auth\/user\/(?:add|update|del)/.test(code))) return;
  const sensitive = privileged || type === 'FIELD' || /reveal|\/sensitive|\/field\/appoint|storageBrowser:manage/.test(code) || func === 'F0019';
  const key = `${type}:${code}`;
  if (resources.has(key)) return;
  resources.set(key, {
    RESOURCE_ID: id(`resource:${key}`), FUNC_ID: id(`function:${func}`), FUNC_CODE: func,
    RESOURCE_TYPE: type, RESOURCE_CODE: code, RESOURCE_NAME: name,
    TENANT_ID: null, RESOURCE_SCOPE: scope(func), IS_GRANTABLE: platform.has(func) ? 0 : 1,
    IS_REQUIRED: required.has(func) && !sensitive ? 1 : 0, IS_PRIVILEGED: sensitive ? 1 : 0,
    IS_DISABLE: 0, VERSION: 0, CREATED_TIME: now, IS_DELETE: 0,
  });
}
for (const row of source.PEACH_RESOURCE) {
  let code = row.RESOURCE_CODE;
  if (row.FUNC_CODE === 'F0025' && row.RESOURCE_TYPE === 'API') code = code.replace('/auth/tenant/', '/auth/platform/tenant/');
  resource(row.FUNC_CODE, row.RESOURCE_TYPE, code, row.RESOURCE_NAME);
}
const api = (func, ...codes) => codes.forEach(code => resource(func, 'API', code));
const buttons = (func, ...codes) => codes.forEach(code => resource(func, 'BUTTON', code));
api('F0003', 'POST:/api/auth/member/pageList', 'GET:/api/auth/member/selectById', 'POST:/api/auth/member/invite',
  'POST:/api/auth/member/administrator', 'POST:/api/auth/member/resend', 'POST:/api/auth/member/accept', 'GET:/api/auth/member/invitations',
  'POST:/api/auth/member/update', 'POST:/api/auth/member/status', 'POST:/api/auth/member/organizations', 'POST:/api/auth/member/reveal');
buttons('F0003', 'member:administrator', 'member:organizations', 'member:view', 'member:invite', 'member:update', 'member:status', 'member:reveal');
api('F0004', 'GET:/api/auth/role/workspace', 'GET:/api/auth/role/members', 'POST:/api/auth/role/saveGrants',
  'POST:/api/auth/role/saveMembers', 'POST:/api/auth/role/saveDefault', 'POST:/api/auth/role/calibrate',
  'GET:/api/auth/role/policies', 'POST:/api/auth/role/savePolicies', 'POST:/api/auth/role/saveAssignments');
buttons('F0004', 'authorization:view', 'authorization:update', 'role:assign', 'role:policy');
api('F0008', 'POST:/api/auth/organization/move/preview', 'POST:/api/auth/organization/move', 'POST:/api/auth/organization/status');
api('F0036', 'GET:/api/auth/tenant/profile/get', 'POST:/api/auth/tenant/profile/update', 'POST:/api/auth/tenant/profile/organizationMode');
buttons('F0036', 'tenantProfile:view', 'tenantProfile:update');
for (const kind of ['function', 'resource', 'menu', 'router']) {
  api('F0034', `POST:/api/auth/platform/catalog/${kind}/pageList`, `GET:/api/auth/platform/catalog/${kind}/selectById`,
    `POST:/api/auth/platform/catalog/${kind}/add`, `POST:/api/auth/platform/catalog/${kind}/update`, `DELETE:/api/auth/platform/catalog/${kind}/delete`);
}
buttons('F0034', 'platformCatalog:view', 'platformCatalog:write');
api('F0033', 'POST:/api/auth/platform/member/pageList', 'POST:/api/auth/platform/member/appoint', 'POST:/api/auth/platform/member/status',
  'POST:/api/auth/platform/role/pageList', 'GET:/api/auth/platform/role/selectById', 'POST:/api/auth/platform/role/save',
  'DELETE:/api/auth/platform/role/delete', 'POST:/api/auth/platform/field/appoint', 'GET:/api/auth/platform/field/workspace', 'POST:/api/auth/platform/capability/appoint');
buttons('F0033', 'platformMember:view', 'platformMember:appoint', 'platformMember:status', 'platformRole:view', 'platformRole:write', 'platformField:appoint');
api('F0025', 'POST:/api/auth/platform/tenant/capability/pageList', 'POST:/api/auth/platform/tenant/capability/status', 'POST:/api/auth/platform/tenant/capability/sensitive');
buttons('F0025', 'tenantCapability:view', 'tenantCapability:write', 'tenantCapability:sensitive');
buttons('F0022', 'userOperLog:view');
buttons('F0019', 'storageBrowser:manage');
for (const field of ['WORK_MOBILE_PHONE', 'WORK_EMAIL']) resource('F0003', 'FIELD', `MEMBER:${field}`);
for (const field of ['CONTACT_PHONE', 'CONTACT_EMAIL']) resource('F0036', 'FIELD', `TENANT_PROFILE:${field}`);

// 注册器中显式资源路径与目录使用同一语义；普通CRUD路径由已有目录保留。
const registry = fs.readFileSync(path.join(root, 'peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/AuthorizationBusinessRegistry.java'), 'utf8');
for (const [, code] of registry.matchAll(/"((?:GET|POST|PUT|DELETE|PATCH):\/api\/[^"\s]+)"/g)) {
  const func = code.includes('/auth/member') ? 'F0003' : code.includes('/auth/tenant/profile') ? 'F0036'
    : code.includes('/file/') ? 'F0017' : code.includes('/message/') ? 'F0012'
      : code.includes('/setting/notice') ? 'F0011' : null;
  if (func) api(func, code);
}

const tables = new Map();
const add = (table, row) => { if (!tables.has(table)) tables.set(table, []); tables.get(table).push(row); };
for (const [code, row] of functions) {
  const parent = row.PARENT_FUNC_CODE && functions.has(row.PARENT_FUNC_CODE) && (scope(row.PARENT_FUNC_CODE) === 'SHARED' || scope(row.PARENT_FUNC_CODE) === scope(code)) ? row.PARENT_FUNC_CODE : null;
  add('PEACH_FUNCTION', { FUNC_ID: id(`function:${code}`), FUNC_CODE: code, PARENT_FUNC_CODE: parent,
    PARENT_FUNC_ID: parent ? id(`function:${parent}`) : null, FUNC_NAME: row.FUNC_NAME, FUNC_DESC: row.FUNC_DESC ?? row.FUNC_NAME,
    FUNC_URL: row.FUNC_URL ?? null, FUNC_SEQ: code, FUNC_TYPE: 'PAGE', IS_MENU: 1, IS_AUTHORIZE: 1,
    TENANT_ID: null, FUNC_SCOPE: scope(code), IS_GRANTABLE: platform.has(code) ? 0 : 1,
    IS_REQUIRED: required.has(code) ? 1 : 0, VERSION: 0, IS_DISABLE: retired.has(code) ? 1 : 0, IS_DELETE: 0, CREATED_TIME: now });
}
for (const row of resources.values()) add('PEACH_RESOURCE', row);
const routes = source.PEACH_ROUTER.filter(row => !retired.has(row.FUNC_CODE));
Object.assign(routes.find(row => row.FUNC_CODE === 'F0003'), { ROUTER_URL: '/members', FILE_PATH: 'system/member', ROUTER_NAME: '企业成员' });
routes.push({ ROUTER_CODE: 'RT0033', ROUTER_NAME: '平台成员与角色', ROUTER_URL: '/platform-members', FUNC_CODE: 'F0033', FILE_PATH: 'system/platform-member' },
  { ROUTER_CODE: 'RT0034', ROUTER_NAME: '全局权限目录', ROUTER_URL: '/platform-catalog', FUNC_CODE: 'F0034', FILE_PATH: 'system/platform-catalog' },
  { ROUTER_CODE: 'RT0036', ROUTER_NAME: '企业信息', ROUTER_URL: '/tenant-profile', FUNC_CODE: 'F0036', FILE_PATH: 'system/tenant-profile' });
let ordinal = 0;
for (const row of routes) {
  add('PEACH_ROUTER', { ROUTER_ID: id(`router:${row.ROUTER_CODE}`), ROUTER_CODE: row.ROUTER_CODE, ROUTER_NAME: row.ROUTER_NAME,
    ROUTER_URL: row.ROUTER_URL, FUNC_ID: id(`function:${row.FUNC_CODE}`), FUNC_CODE: row.FUNC_CODE, FILE_PATH: row.FILE_PATH,
    TENANT_ID: null, IS_AUTH: 1, IS_CACHE: 0, IS_DISABLE: 0, IS_DELETE: 0, VERSION: 0, CREATED_TIME: now,
    MODULE_CODE: row.FUNC_CODE === 'F0002' ? 'system' : row.FILE_PATH.split('/')[0], ROUTER_LEVEL: 2 });
  const menu = source.PEACH_MENU.find(item => item.FUNC_CODE === row.FUNC_CODE);
  add('PEACH_MENU', { MENU_ID: id(`menu:${row.FUNC_CODE}`), MENU_CODE: menu?.MENU_CODE ?? `M${row.FUNC_CODE.slice(1)}`,
    MENU_NAME: row.ROUTER_NAME, MENU_URL: row.ROUTER_URL, PARENT_MENU_ID: null, FUNC_ID: id(`function:${row.FUNC_CODE}`),
    FUNC_CODE: row.FUNC_CODE, TENANT_ID: null, IS_LEAF: 1, IS_SHOW: 1, IS_DISABLE: 0, IS_DELETE: 0,
    SORT_NO: String(++ordinal), MENU_LEVEL: '1', SF_BLANK: 0, VERSION: 0, CREATED_TIME: now });
}
for (const key of ['PLATFORM_SUPER_ADMIN', 'PLATFORM_ADMIN']) {
  add('PEACH_ROLE', { ROLE_ID: id(`role:${key}`), ROLE_CODE: key, ROLE_NAME: key === 'PLATFORM_SUPER_ADMIN' ? '平台超级管理员' : '平台管理员模板',
    TENANT_ID: null, ORG_ID: null, ROLE_KEY: key, ROLE_SCOPE: 'PLATFORM', ROLE_TYPE: 'SYSTEM', STATUS: 'ENABLE', VERSION: 0, IS_DELETE: 0, CREATED_TIME: now });
}
add('PEACH_AUTH_REVISION', { ID: id('revision:GLOBAL'), DOMAIN_KEY: 'GLOBAL', AUTH_VERSION: 0, GENERATION: id('generation:GLOBAL'), STATE: 'PENDING', CREATED_TIME: now, IS_DELETE: 0 });
for (const namespace of ['GLOBAL', 'PLATFORM']) {
  for (const [type, prefix, last] of [['MENU', 'M', 100], ['FUNCTION', 'F', 100], ['ROUTER', 'RT', 100], ['ROLE', 'RL', 0]]) {
    add('PEACH_CODE_RULE', { CODE_NAMESPACE: namespace, TENANT_ID: null, ORG_ID: null, CODE_TYPE: type, CODE_PREFIX: prefix, MAX_CODE_WIDTH: 4, CURRENT_VALUE: last, STATUS: 'ENABLE', CREATED_TIME: now });
  }
}
for (const [table, type, column] of [['PEACH_FUNCTION', 'FUNCTION', 'FUNC_CODE'], ['PEACH_MENU', 'MENU', 'MENU_CODE'],
  ['PEACH_ROUTER', 'ROUTER', 'ROUTER_CODE'], ['PEACH_ROLE', 'ROLE', 'ROLE_CODE']]) {
  for (const row of tables.get(table) ?? []) {
    add('PEACH_CODE_ISSUED', { CODE_NAMESPACE: type === 'ROLE' ? 'PLATFORM' : 'GLOBAL', TENANT_ID: null,
      CODE_TYPE: type, CODE_VALUE: row[column], SEQUENCE_VALUE: Number(row[column].match(/\d+$/)?.[0] ?? 0), CREATED_TIME: now });
  }
}
const configDomain = { AUTH_DOMAIN: 'PLATFORM', DOMAIN_KEY: 'PLATFORM', SCOPE_REF: 'PLATFORM', TENANT_ID: null, ORG_ID: null, IS_DELETE: 0 };
add('PEACH_VALUE_SET', { ID: id('config:AUTH_LOGIN_CONFIG'), VALUE_SET_CODE: 'AUTH_LOGIN_CONFIG', VALUE_SET_NAME: '登录公共展示配置', MODULE_CODE: 'AUTH', SOURCE_TYPE: 'SYSTEM', STATUS: 1, CREATED_TIME: now, ...configDomain });
for (const [key, value] of Object.entries({ SYSTEM_NAME: 'Peach Cloud', SYSTEM_DESCRIPTION: '企业权限与业务协作平台', ENCRYPTION_ALGORITHM: 'RSA-OAEP', CAPTCHA_ENABLED: 'true', CAPTCHA_TYPE: 'blockPuzzle' })) {
  add('PEACH_VALUE_SET_ITEM', { ID: id(`config:AUTH_LOGIN_CONFIG:${key}`), VALUE_SET_CODE: 'AUTH_LOGIN_CONFIG', ITEM_CODE: key, ITEM_VALUE: value,
    SOURCE_TYPE: 'SYSTEM', SORT_ORDER: 0, STATUS: 1, VISIBLE_FLAG: 1, CREATED_TIME: now, ...configDomain });
}
for (const [job, handler, interval] of [['auth_tenant_initialization', 'tenantInitialization', 10], ['auth_avatar_cleanup', 'avatarCleanup', 60],
  ['auth_member_invitation_delivery', 'memberInvitationDelivery', 30], ['auth_login_log_retention', 'loginLogRetention', 86400],
  ['auth_authorization_log_retention', 'authorizationLogRetention', 86400], ['auth_operation_log_retention', 'operationLogRetention', 86400]]) {
  add('PEACH_SCHEDULER_JOB', { JOB_CODE: job, JOB_NAME: job, APPLICATION_NAME: 'peach-auth', HANDLER_NAME: handler,
    SCHEDULE_TYPE: 'FIXED_RATE', INTERVAL_SECONDS: interval, TIME_ZONE: 'Asia/Shanghai', MISFIRE_POLICY: 'FIRE_ONCE_NOW',
    CONCURRENCY_POLICY: 'DISALLOW', TIMEOUT_MS: 300000, MAX_ATTEMPTS: 1, RETRY_INTERVAL_SECONDS: 60,
    PARAMETERS_JSON: '{}', STATE: 'ENABLED', SCHEDULE_VERSION: 1, SYNC_STATUS: 'PENDING', VERSION: 0, CREATED_TIME: now, MODIFY_TIME: now });
}
const literal = value => value == null ? 'NULL' : typeof value === 'number' ? String(value) : `'${String(value).replaceAll('\\', '\\\\').replaceAll("'", "''")}'`;
let sql = '-- SaaS V1 system catalogue. No demo users, customer tenants, credentials or implicit memberships.\nSET NAMES utf8mb4;\n';
for (const [table, rows] of tables) {
  const columns = [...new Set(rows.flatMap(row => Object.keys(row)))];
  sql += `\nINSERT INTO \`${table}\` (${columns.map(column => `\`${column}\``).join(',')}) VALUES\n`;
  sql += rows.map(row => `(${columns.map(column => literal(row[column])).join(',')})`).join(',\n') + ';\n';
}
fs.writeFileSync(path.join(root, 'sql/INIT.sql'), sql, 'utf8');
console.log(`Generated ${functions.size} global functions and ${resources.size} resources; no accounts or customer tenants created.`);
