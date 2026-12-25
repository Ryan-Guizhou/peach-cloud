-- 复用 F0020 的授权，保留原入口作为 Server 监控。
START TRANSACTION;

UPDATE PEACH_MENU SET IS_LEAF = 0, MENU_URL = NULL, SUBCOUNT = '6'
WHERE MENU_CODE = 'M0021' AND FUNC_CODE = 'F0020';

UPDATE PEACH_ROUTER SET ROUTER_NAME = 'Server监控'
WHERE ROUTER_CODE = 'RT0019' AND FUNC_CODE = 'F0020' AND ROUTER_URL = '/runtime-monitor';

INSERT INTO PEACH_MENU (MENU_ID, MENU_NAME, MENU_CODE, IS_LEAF, MENU_URL, PARENT_MENU_ID, MENU_LEVEL,
                        SORT_NO, MENU_SEQ, OPEN_MODE, SUBCOUNT, FUNC_CODE, IS_DELETE, IS_DISABLE, IS_SHOW, SF_BLANK, MENU_ICON)
SELECT MD5(CONCAT('menu:monitor:', s.path)), s.title, s.code, 1, s.path, p.MENU_ID, '2',
       s.pos, CONCAT('00500', s.pos), 'SELF', '0', p.FUNC_CODE, 0, 0, 1, 0, 'Monitor'
FROM PEACH_MENU p CROSS JOIN (
    SELECT 'Server监控' AS title, 'M0033' AS code, '/runtime-monitor' AS path, '1' AS pos
    UNION ALL
    SELECT 'Redis监控' AS title, 'M0034' AS code, '/runtime-monitor/redis' AS path, '2' AS pos
    UNION ALL
    SELECT '数据库监控' AS title, 'M0035' AS code, '/runtime-monitor/database' AS path, '3' AS pos
    UNION ALL
    SELECT 'RocketMQ监控' AS title, 'M0036' AS code, '/runtime-monitor/rocketmq' AS path, '4' AS pos
    UNION ALL
    SELECT 'JVM监控' AS title, 'M0037' AS code, '/runtime-monitor/jvm' AS path, '5' AS pos
    UNION ALL
    SELECT 'Nacos监控' AS title, 'M0038' AS code, '/runtime-monitor/nacos' AS path, '6' AS pos
) s
WHERE p.MENU_CODE = 'M0021' AND p.FUNC_CODE = 'F0020'
  AND NOT EXISTS (SELECT 1 FROM PEACH_MENU m WHERE m.MENU_ID = MD5(CONCAT('menu:monitor:', s.path)));

INSERT INTO PEACH_ROUTER (ROUTER_ID, ROUTER_CODE, ROUTER_NAME, ROUTER_URL, FUNC_CODE, FILE_PATH,
                          IS_AUTH, IS_CACHE, MODULE_CODE, ROUTER_LEVEL)
SELECT MD5(CONCAT('router:', m.MENU_URL)), CONCAT('RT', LPAD(27 + m.SORT_NO, 4, '0')), m.MENU_NAME,
       m.MENU_URL, m.FUNC_CODE, 'monitor/runtime', 1, 0, 'monitor', 2
FROM PEACH_MENU m
WHERE m.FUNC_CODE = 'F0020' AND m.MENU_ID = MD5(CONCAT('menu:monitor:', m.MENU_URL))
  AND m.MENU_URL <> '/runtime-monitor'
  AND NOT EXISTS (SELECT 1 FROM PEACH_ROUTER r WHERE r.ROUTER_ID = MD5(CONCAT('router:', m.MENU_URL)));

INSERT INTO PEACH_CODE_ISSUED (CODE_TYPE, CODE_VALUE, SEQUENCE_VALUE, CREATED_TIME) VALUES
('MENU', 'M0033', 33, NOW()),
('MENU', 'M0034', 34, NOW()),
('MENU', 'M0035', 35, NOW()),
('MENU', 'M0036', 36, NOW()),
('MENU', 'M0037', 37, NOW()),
('MENU', 'M0038', 38, NOW()),
('ROUTER', 'RT0029', 29, NOW()),
('ROUTER', 'RT0030', 30, NOW()),
('ROUTER', 'RT0031', 31, NOW()),
('ROUTER', 'RT0032', 32, NOW()),
('ROUTER', 'RT0033', 33, NOW())
ON DUPLICATE KEY UPDATE CODE_VALUE = CODE_VALUE;

UPDATE PEACH_CODE_RULE SET CURRENT_VALUE = GREATEST(CURRENT_VALUE, CASE CODE_TYPE WHEN 'MENU' THEN 38 ELSE 33 END)
WHERE CODE_TYPE IN ('MENU', 'ROUTER');

COMMIT;
