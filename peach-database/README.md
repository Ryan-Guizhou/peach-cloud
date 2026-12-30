# Peach Database

[English](README.en-US.md)

JDBC 应用共享的 MySQL 初始化模块。Flyway V1 从 `src/main/resources/db/peach/baseline/` 读取冻结的 SQL，后续迁移位于 `src/main/resources/db/peach/migration/`。仓库 `sql/` 和部署目录的全量脚本用于新库初始化。

[V11](src/main/resources/db/peach/migration/V11__presentation_translations.sql) 补齐 OpenAPI 和操作审计中英文资源。升级后由设置中心发布语言快照，详见 [Guide](../docs/platform-settings-guide.md)。

V13 增加品牌与版权参数及管理入口。

V14 增加账号异地登录确认和凭证过期的中英文提示，保留已有自定义文案并触发语言包发布。

V15 创建 PEACH_CACHE_INVALIDATION 和 PEACH_SETTING_PUBLICATION，移除配置与存储目录旧版本表。迁移前停止旧写入节点，按新快照契约统一部署消费端。

V12 为已有有效机构预置只读、运维查看、日志审计角色和个人改密文案。角色编码或授权已存在时跳过，不写入用户与角色的关联。升级后请在设置中心确认语言包发布成功。

## 开发库启动

已应用的 V1 资源保持不变。Flyway 依次执行 `V2__setting_catalog.sql` 增加业务参数和字典选项，执行 `V3__console_navigation.sql` 修正调度菜单层级并显示个人中心。`V4__dashboard.sql` 增加每日浏览量及独立的上报、本机构和全局接口授权。`V5__system_monitor.sql` 将系统监控移至一级菜单并保留原有授权。`V6__monitor_sections.sql` 将系统监控拆为六个二级菜单，沿用同一套授权。`V7__platform_translations.sql` 补齐前端、响应、通用、异常和校验五类文案，使新库无需额外手工脚本即可提供完整语言包。`V8__query_indexes.sql` 为秒传摘要、公告内容键补齐查询索引。`V9__login_settings.sql` 增加登录设置页面、权限、中英文文案以及按机构维护的存储目录版本表。`V10__complete_platform_translations.sql` 补齐中英文校验、业务提示和登录设置菜单资源，保留既有翻译与停用、逻辑删除状态。新库迁移后共有 33 个页面路由和 282 个有效资源。升级前检查 F0034、M0039、RT0034 是否与自定义定义冲突。

配置新的空开发 schema，字符集使用 `utf8mb4`，按现有数据源配置启动应用。V1 创建完整表结构、26 个页面路由、菜单与功能关联、管理员授权及 M/F/RT/RL 四位编码。移除租户管理功能并补齐平台配置接口后，资源共有 264 项，包含控制台资源，以及保留的平台登录日志和路由删除权限。四种编码规则与签发账本均初始化；新库没有历史编码映射表。

登录日志的 `OCCURRED_AT` 直接使用 `VARCHAR(19)`，格式为 `yyyy-MM-dd HH:mm:ss`。V1 同时包含操作日志 `(CREATE_TIME, ID)`、授权日志 `(OPERAT_TIME, LOG_ID)` 的清理索引；登录日志复用已有时间索引。全部建表脚本的表和字段均提供 `COMMENT`。

种子仅来自隔离空库执行仓库系统脚本的结果，不复制实际业务库记录。现有开发默认账号契约保留，暴露开发环境之前应修改默认凭据；文档不展示凭据值。

## 现有开发数据库

已执行相同 V1 的数据库可以直接升级。旧开发历史和此前临时 V2/V3 不作为原库启动升级路径。保留历史业务数据时，使用离线副本补齐结构，将数据迁入由当前 V1 初始化的新 schema，保留目标的当前迁移历史。不要通过修改历史校验和、自动 clean、repair 或重新 baseline 绕过检查。修改仓库文件不会重建现有数据库。详见 [Guide](../docs/platform-settings-guide.md)。

无版本的非空库、旧 BASELINE，以及缺少成功 JDBC V1 的已执行历史会在迁移前拒绝；其余历史和校验和交给 Flyway 校验。迁移失败阻止启动。MySQL DDL 可能隐式提交，首次初始化失败可能留下部分结构，应检查原因后使用新的空开发 schema。

MySQL 命名锁串行化多应用初始化。Hikari `maximumPoolSize` 至少为3。无待执行迁移时，重复启动只校验版本，不覆盖用户修改。自动 clean、repair 均被禁用。

## 首版维护

未正式发布前，可在明确接受开发库重建的前提下调整 `sql/` 单表脚本与系统种子。修改后在仓库根运行：

```bash
node scripts/verify-changes.mjs
```

SQL 同步脚本已移除；修改单表脚本或种子时，需人工同步并核对 `sql/ALL_TABLE_CREATE.sql`、`deploy-pipline/init/mysql/schema/ALL_TABLE_CREATE.sql` 和 `deploy-pipline/init/mysql/data/INIT.sql`，另核对数据库模块实际打包的 V1 资源。`sql/migrations/` 中的手工脚本不是启动迁移；仅按对应Guide在受控离线迁移中显式执行。V1 已冻结，后续结构和系统数据变更必须新增版本迁移。

日志清理由管理员在数据库初始化和 Nacos 配置导入完成后启用 auth 的三个草稿任务，见 日志保留策略。数据库初始化本身不执行日志清理。

验证入口使用 JDK21 与隔离 MySQL schema，覆盖完整初始化、引用与 API 授权、四位发号及耗尽、重复和并发启动、校验和与 SQL 失败保护、旧历史拒绝和 Boot 装配。集成测试只清理自身生成的 schema。

本地可通过受控进程环境提供 `PEACH_FLYWAY_JDBC_URL`、`PEACH_FLYWAY_USERNAME`、`PEACH_FLYWAY_PASSWORD`，使用现有 MySQL 执行隔离 schema 验证；凭据不写入命令参数或仓库文件。管理员授权回归逐项匹配各机构角色与有效资源定义，检查缺失授权和资源类型错配。
