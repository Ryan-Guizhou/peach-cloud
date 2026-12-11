CREATE TABLE `PEACH_LOGIN_LOG` (
  `LOG_ID` varchar(32) NOT NULL COMMENT '登录审计日志ID',
  `OCCURRED_AT` varchar(19) NOT NULL COMMENT '事件发生时间，格式 yyyy-MM-dd HH:mm:ss',
  `EVENT_TYPE` varchar(16) NOT NULL COMMENT '事件类型：LOGIN 登录、LOGOUT 主动登出、CAPTCHA 验证码校验',
  `RESULT` varchar(16) NOT NULL COMMENT '事件结果：SUCCESS 成功、FAILED 失败',
  `REASON_CODE` varchar(40) NOT NULL COMMENT '服务端固定结果原因码',
  `ACCOUNT` varchar(16) DEFAULT NULL COMMENT '脱敏后的登录账号',
  `ACCOUNT_HASH` char(64) DEFAULT NULL COMMENT '标准化账号的 SHA-256 摘要，仅用于精确查询',
  `USER_ID` varchar(32) DEFAULT NULL COMMENT '已确认身份的用户ID，失败或未归属事件可为空',
  `ORG_ID` varchar(32) DEFAULT NULL COMMENT '已确认身份的机构ID，未归属事件为空',
  `IP_ADDRESS` varchar(45) NOT NULL COMMENT '可信来源IP或直连对端IP',
  `BROWSER` varchar(48) NOT NULL COMMENT '浏览器和操作系统类别，不保存原始 User-Agent',
  `DURATION_MS` bigint(20) NOT NULL COMMENT '请求处理耗时，单位毫秒',
  `TRACE_ID` varchar(32) NOT NULL COMMENT '服务端链路追踪ID',
  PRIMARY KEY (`LOG_ID`),
  KEY `IDX_LOGIN_LOG_ORG_TIME` (`ORG_ID`,`OCCURRED_AT`,`LOG_ID`),
  KEY `IDX_LOGIN_LOG_ACCOUNT_TIME` (`ACCOUNT_HASH`,`OCCURRED_AT`),
  KEY `IDX_LOGIN_LOG_IP_TIME` (`IP_ADDRESS`,`OCCURRED_AT`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='登录审计，只读查询与保留期清理';
