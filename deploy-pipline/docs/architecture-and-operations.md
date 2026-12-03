# 架构、资源与数据迁移

## 生命周期与组件去重

- 人工 bootstrap：公共 Nginx、GitLab、Jenkins、Nexus、Registry/Registry UI、SonarQube/PostgreSQL、MySQL、Redis、Nacos、MongoDB、RocketMQ、可选 MinIO 和监控全部准备就绪。
- Jenkins 日常：只检查常驻依赖，构建 Maven/Node，推送 Registry，拉取镜像，同步 Nacos，更新业务应用。
- 公共 Nginx 提供统一 Web 域名；Registry API 5000、轻量 UI 5001，仅作为本机可信研发入口；GitLab 和前端保留必要内部代理。GitLab 内置镜像仓库/监控关闭，不再部署 Harbor 或 Dockery。
- GitLab、SonarQube 内部数据库隔离，不强制共享。
- BASIC 监控 Prometheus + Grafana，FULL 增加 Alloy、Loki、Tempo，OFF 停止监控。Alloy 合并原独立 OTel Collector 的采集职责。

## 资源

现有版本和挂载保持原样。Compose 配置 CPU/内存限制，8 个后端按服务分配 JVM。Jenkins Executor=1、Maven 临时容器 6 GB/6 vCPU、前端 3 GB/4 vCPU。预算是初始值，不是实测：需要观察 GitLab、Sonar、Registry 和 CI 峰值。资源不足优先关闭完整监控，避免并行构建，不改系统配置。

## 数据挂载清单

| 服务 | 持久化标识 |
| --- | --- |
| Registry | peach-registry-data（/var/lib/registry） |
| GitLab | peach-gitlab-config、peach-gitlab-data |
| Jenkins | peach-jenkins-data |
| Nexus | peach-nexus-data |
| MySQL | peach-mysql-data |
| Redis | peach-redis-data |
| MongoDB | peach-mongo-data |
| Nacos | peach-nacos-data |
| RocketMQ | peach-rocketmq-store |
| 应用 | 原各服务 config 卷及 peach-fileservice-upload |
| 监控 | peach-prometheus-data、peach-grafana-data、peach-loki-data、peach-tempo-data、peach-alloy-data |
| Sonar 新增 | peach-sonar-db、peach-sonar-data、peach-sonar-extensions、peach-sonar-logs |
| MinIO 新增 | peach-minio-data |

PEACH_RUNTIME_ROOT、PEACH_LOG_ROOT 沿用原配置。peach-registry-data 继续原路径挂载，与业务 MinIO 独立。

## 更换机器

1. 停止构建、停止业务写入，按各产品官方方式制作一致性备份，记录实际镜像版本、运行应用 tag、卷名称、域名、证书及私有配置。GitLab 需包含原版本仓库、配置、secrets；Jenkins Home 需包含凭据解密密钥；Registry 停止写入后备份 peach-registry-data；Nexus 备份数据库和 Blob Store。
2. MySQL/PostgreSQL 使用逻辑备份，MongoDB 使用 mongodump，Redis 保存一致性 RDB/AOF，Nacos 导出配置及数据，RocketMQ 停写后保存消息与消费进度，MinIO 备份对象、账号与策略。监控历史数据按需备份。不能直接复制运行中的数据库目录。
3. 新机器先按记录准备兼容版本、同名外部卷。恢复数据、配置及证书后修改实际路径和域名解析，再运行 bootstrap。不可先初始化空数据库然后覆盖原数据。已有版本为 latest 的组件需记录实际镜像 digest/版本。
4. 按已知可用的应用镜像 tag 恢复对应服务，确认 Registry 镜像可拉取、Nacos 配置、业务数据及前端登录。首次迁移建议先在测试环境验证。

本阶段提供稳定挂载和手工迁移指引，不引入自动备份恢复平台、基础设施升级平台或统一版本锁定的新需求。
