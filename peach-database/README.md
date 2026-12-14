# Peach Database

[English](README.en-US.md)

JDBC 应用共享的 MySQL 初始化模块。项目尚未上线，本次将日志最终结构与完整注释直接整理到 Flyway V1：执行打包的 `ALL_TABLE_CREATE.sql` 与 `INIT.sql`，不重放开发期间的 V2/V3 临时升级。

## 开发库启动

配置新的空开发 schema，字符集使用 `utf8mb4`，按现有数据源配置启动应用。V1 创建完整表结构、26 个页面路由、菜单与功能关联、管理员授权及 M/F/RT/RL 四位编码。移除租户管理功能后，资源共有 246 项，包含 244 项控制台资源，以及保留的平台登录日志和路由删除权限。四种编码规则与签发账本均初始化；新库没有历史编码映射表。

登录日志的 `OCCURRED_AT` 直接使用 `VARCHAR(19)`，格式为 `yyyy-MM-dd HH:mm:ss`。V1 同时包含操作日志 `(CREATE_TIME, ID)`、授权日志 `(OPERAT_TIME, LOG_ID)` 的清理索引；登录日志复用已有时间索引。全部建表脚本的表和字段均提供 `COMMENT`。

种子仅来自隔离空库执行仓库系统脚本的结果，不复制实际业务库记录。现有开发默认账号契约保留，暴露开发环境之前应修改默认凭据；文档不展示凭据值。

## 现有开发数据库

本次允许重整尚未发布的 V1，旧 V1 的校验和因此变化；旧开发历史和此前临时 V2/V3 不作为升级路径。先备份需要保留的数据，再配置新的空 schema，仅重新录入经过核对的开发数据。不要通过修改历史校验和、自动 clean、repair 或重新 baseline 绕过检查。修改仓库文件不会重建现有数据库。

无版本的非空库、旧 BASELINE，以及缺少成功 JDBC V1 的已执行历史会在迁移前拒绝；其余历史和校验和交给 Flyway 校验。迁移失败阻止启动。MySQL DDL 可能隐式提交，首次初始化失败可能留下部分结构，应检查原因后使用新的空开发 schema。

MySQL 命名锁串行化多应用初始化。Hikari `maximumPoolSize` 至少为3。无待执行迁移时，重复启动只校验版本，不覆盖用户修改。自动 clean、repair 均被禁用。

## 首版维护

未正式发布前，可在明确接受开发库重建的前提下调整 `sql/` 单表脚本与系统种子。修改后在仓库根运行：

```bash
node scripts/verify-changes.mjs
```

SQL 同步脚本已移除；修改单表脚本或种子时，需人工同步并核对 `sql/ALL_TABLE_CREATE.sql`、`deploy-pipline/init/mysql/schema/ALL_TABLE_CREATE.sql` 和 `deploy-pipline/init/mysql/data/INIT.sql`，另核对数据库模块实际打包的 V1 资源。`sql/migrations/` 中的手工脚本仅作历史参考，不是启动步骤。第一次正式发布后冻结 V1，后续结构和系统数据变更必须新增版本迁移。

日志清理由管理员在数据库初始化和 Nacos 配置导入完成后启用 auth 的三个草稿任务，见 日志保留策略。数据库初始化本身不执行日志清理。

验证入口使用 JDK21 与隔离 MySQL schema，覆盖完整初始化、引用与 API 授权、四位发号及耗尽、重复和并发启动、校验和与 SQL 失败保护、旧历史拒绝和 Boot 装配。集成测试只清理自身生成的 schema。
