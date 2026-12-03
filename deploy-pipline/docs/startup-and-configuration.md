# 从零启动 Peach Cloud（Docker Desktop 单机）

## 0. 准备工作

本方案只管理容器服务和配置，不调整 Windows、WSL2、磁盘。已有镜像版本、容器名称、外部 Volume 及挂载路径保持不变（旧独立 Registry/Registry UI 停用，历史数据保留）。使用能运行 Docker Compose、Git、Node.js 22、curl、POSIX sh 的终端；以下 Shell 命令均从仓库根目录执行，Harbor 官方安装命令除外。Docker Desktop 应已运行 Linux containers。已有部署先做一致性备份，不删除数据卷。

```sh
docker version
docker compose version
node --version
git --version
```

## 1. 准备私有配置

Windows PowerShell（仓库根目录）：

```powershell
Copy-Item .\deploy-pipline\env\deploy.env.example .\deploy-pipline\env\deploy.env
```

Linux/Git Bash（仓库根目录）：

```sh
cp deploy-pipline/env/deploy.env.example deploy-pipline/env/deploy.env
```

打开 deploy.env，逐项填写：

| 参数 | 用途 |
| --- | --- |
| PEACH_RUNTIME_ROOT、PEACH_LOG_ROOT | Docker Engine 可访问的原运行和日志目录 |
| MYSQL_ROOT_PASSWORD | MySQL root 密码 |
| REDIS_PASSWORD | Redis 密码 |
| MONGO_ROOT_PASSWORD、MONGO_APP_PASSWORD | Mongo 管理及业务账号密码 |
| MAVEN_NEXUS_USERNAME、MAVEN_NEXUS_PASSWORD | Nexus 制品读写账号 |
| GRAFANA_ADMIN_PASSWORD | Grafana 管理员密码 |
| SONAR_DB_PASSWORD | 新增 Sonar PostgreSQL 密码 |
| HARBOR_INSTALL_DIR | 官方安装器生成 Compose 的目录 |
| HARBOR_REGISTRY、HARBOR_PROJECT | Docker Engine 镜像仓库地址、项目名称 |
| HARBOR_USERNAME、HARBOR_PASSWORD | 第 2 步创建的 Robot Account |
| OBSERVABILITY_MODE | BASIC（默认）、FULL、OFF |
| MINIO_ENABLED | 默认 false；按第 4 步开启 |
| SONAR_ENABLED、SONAR_TOKEN | 初次 false，创建 Token 后启用 |

沿用已有环境的密码和目录，不在已存在的数据库上随意修改初始化密码。Windows 原有目录格式例如：

```dotenv
PEACH_RUNTIME_ROOT=/host_mnt/d/Coding/mine/new-mine/peach-cloud/deploy-pipline/runtime
PEACH_LOG_ROOT=/host_mnt/d/Coding/mine/new-mine/peach-cloud/deploy-pipline/runtime/logs
```

实际路径根据本机填写，不直接使用示例路径。所有私有配置和证书应有独立安全副本，禁止提交真实 deploy.env。

## 2. 先准备 Harbor（只做一次）

Harbor 使用官方安装器生成完整 Compose，不手工拼装其内部组件。本仓库 compose/harbor/docker-compose.yml 是资源限制覆盖文件，不可单独启动。

1. 到 https://github.com/goharbor/harbor/releases 下载受支持的固定 2.14.x 官方安装器（例如 v2.14.6），记录精确版本。按照 https://goharbor.io/docs/2.14.0/install-config/ 解压、配置及安装。
2. 在安装器目录复制 harbor.yml.tmpl 为 harbor.yml。设置 hostname=harbor.peachsoft.com，https.port=8443，certificate/private_key 指向有效证书与私钥，设置 harbor_admin_password、data_volume。external_url 设置为 https://harbor.peachsoft.com:8443。与统一 Nginx 的 80 端口分开，保留 Harbor 自己的代理、token 服务和内部网络。
3. 确保 Windows、Docker Engine 能解析该域名并信任证书。不要将内网容器名作为镜像地址；不建议关闭 TLS 校验。证书配置请参照 Harbor 官方 HTTPS 文档。
4. 在 Harbor 安装器目录执行 `./install.sh`，初期不加 --with-trivy。HARBOR_INSTALL_DIR 填这个目录的绝对路径（操作者终端可访问）。
5. 浏览器访问 https://harbor.peachsoft.com:8443，管理员登录 → Projects → New Project，创建私有项目 peach-cloud → Robot Accounts，创建有 Push Repository、Pull Repository 权限的账号。保存用户名和 Token 至 deploy.env。用户名中若有美元符号，保留原值，不在 Shell 中展开。
6. 验证 Docker Engine 推拉镜像（以实际仓库及用户名为准）：

```sh
docker login harbor.peachsoft.com:8443
docker pull alpine:3.22
docker tag alpine:3.22 harbor.peachsoft.com:8443/peach-cloud/connection-test:1
docker push harbor.peachsoft.com:8443/peach-cloud/connection-test:1
docker pull harbor.peachsoft.com:8443/peach-cloud/connection-test:1
```

如有旧 Registry 中需保留的镜像，在停用前逐一 pull、tag、push 至 Harbor 并验证。bootstrap 会停用旧 Registry 容器及自动重启策略，但不删除它们或原卷。

## 3. 启动全部常驻基础设施

通过自己的 DNS 或 hosts 解析以下域名至 Docker 主机（原有域名不变）：gitlab.peachsoft.com、jenkins.peachsoft.com、nexus.peachsoft.com、sonar.peachsoft.com、nacos.peachsoft.com、grafana.peachsoft.com、prometheus.peachsoft.com、peach_cloud.peachsoft.com、minio.peachsoft.com、harbor.peachsoft.com。

```sh
sh deploy-pipline/scripts/ops/peach.sh bootstrap
sh deploy-pipline/scripts/ops/peach.sh status
sh deploy-pipline/scripts/ops/peach.sh health
```

bootstrap 创建缺失网络、持久化卷，同步配置，启动 Harbor、GitLab、Nexus、Jenkins、Nginx、SonarQube/PostgreSQL，随后预启动 MySQL、Redis、Nacos、MongoDB、RocketMQ、可选 MinIO 以及默认轻量监控。最后执行已有 SQL/用户/Nacos/Topic 初始化。它不会构建业务应用。SonarQube 搜索引擎的宿主机前置要求请参考官方文档，本工程不修改系统配置。若容器归属其他 Compose 项目，先核对其挂载，不自动删除。

已有 GitLab/Jenkins/Nexus 默认保留其容器；备份并检查同名卷后在维护窗口执行以下命令，应用新资源限制及关闭重复的 GitLab 内置监控/Registry：

```sh
PEACH_RECREATE_DEVOPS=true sh deploy-pipline/scripts/ops/peach.sh bootstrap
```

该操作可能重建 DevOps 容器，不得在 CI 执行期间运行。

## 4. 可选 MinIO

官方社区版发布 https://github.com/minio/minio/releases/tag/RELEASE.2025-10-15T17-29-55Z 提供源码构建方式。按官方发布说明在具备构建工具的终端执行：

```sh
git clone https://github.com/minio/minio
cd minio
git checkout RELEASE.2025-10-15T17-29-55Z
TAG=peach-minio:RELEASE.2025-10-15T17-29-55Z make docker
```

返回 Peach Cloud 根目录。确认上述镜像存在；若使用其他已验证镜像，覆盖 MINIO_IMAGE。准备固定版本 mc 镜像（MINIO_MC_IMAGE）。

设置 MINIO_ENABLED=true、MINIO_ROOT_USER、MINIO_ROOT_PASSWORD、MINIO_ACCESS_KEY、MINIO_SECRET_KEY（应用账号不同于管理员）、MINIO_BUCKET=peach-cloud。要作为默认存储设置 PEACH_STORAGE_PRIMARY=minio，重新执行 bootstrap。脚本负责创建 Bucket、应用账号和最小访问策略。已有 Nacos Data ID 默认保留，切换存储将在下一次配置发布生效；已有文件不会自动迁移。
管理控制台 http://127.0.0.1:9001，API http://127.0.0.1:9000，后端内部 endpoint http://minio:9000。浏览器预签名直传需要一个浏览器和容器均能访问的相同 endpoint；不能直接替换签名 URL 主机名。先验收服务端文件上传下载。

## 5. 逐一配置 DevOps 产品

### 5.1 GitLab

访问 http://gitlab.peachsoft.com。全新安装 root 的初始密码可通过 `docker exec gitlab cat /etc/gitlab/initial_root_password` 查看（仅初始阶段存在）。登录后修改密码，创建项目或导入仓库。Personal Access Tokens 创建 Git 读取凭据，Jenkins 使用独立账号/Token。确保 Jenkins 容器可以使用实际 GitLab Clone URL。

### 5.2 Nexus

访问 http://nexus.peachsoft.com。全新安装 admin 初始密码：

```sh
docker exec nexus cat /nexus-data/admin.password
```

登录并完成初始化。Settings → Repositories：检查 maven-central（proxy）、maven-releases（hosted，Release）、maven-snapshots（hosted，Snapshot）、maven-public（group，包含前述仓库）。需要第三方仓库时，在 Nexus 配置代理并加入 group。Settings → Security → Roles/Users：创建有上述仓库读取和发布权限的用户，写入 deploy.env。项目 Maven server ID 沿用 nexus-public、peach-releases、peach-snapshots；POM 的 hosted URL 为 /repository/maven-releases/、/repository/maven-snapshots/，CI 统一访问 http://nexus:8081。若采用已有 Nexus，原有仓库、权限和凭据优先保留。

### 5.3 Jenkins

访问 http://jenkins.peachsoft.com，全新安装解锁：

```sh
docker exec jenkins cat /var/jenkins_home/secrets/initialAdminPassword
```

按向导创建管理员，确认 Pipeline、Git、Credentials Binding、GitLab 插件可用。Manage Jenkins → Nodes → Built-In Node → Configure，Number of executors=1。Manage Jenkins → Credentials → System → Global → Add Credentials：

- Username with password：GitLab 账号及 Token，保存 ID 并在 Job SCM 中选择。
- Secret file：上传完整私有 deploy.env，ID 必须为 peach-deploy-env。

凭据更新后需重新上传 Secret file；不得将密码写入 Jenkinsfile。

### 5.4 SonarQube

访问 http://sonar.peachsoft.com 或 http://127.0.0.1:9002，首次 admin/admin 后修改密码。创建本地项目，Project key=peach-cloud，生成 project analysis token。私有文件设置 SONAR_ENABLED=true、SONAR_TOKEN=生成值，重新上传 Jenkins Secret file。Community Build 只分析目标主分支；默认关闭扫描是为了完成首次连接测试，正常使用应开启。当前后端 Maven 执行质量门禁，前端执行 npm 构建。

### 5.5 其他控制台

Nacos http://nacos.peachsoft.com（namespace peach-cloud，group PEACH-CLOUD）；Grafana http://grafana.peachsoft.com（私有文件中的管理员密码）；Prometheus http://prometheus.peachsoft.com；RocketMQ Dashboard http://127.0.0.1:18088。已有 MySQL 3307、Redis 6380、Nacos 8849/9850、MongoDB 27017 的宿主机映射保持不变；业务服务内部使用 Docker DNS。

## 6. 创建 Job、Webhook 并完成首次发布

按照 [代码提交到自动部署](ci-cd.md) 完成。先执行 ALL 验证全量发布，再执行一次代码修改验证 AUTO 增量发布。普通应用 CI 不重启基础设施。

## 7. 监控管理

```sh
sh deploy-pipline/scripts/ops/peach.sh monitor BASIC
sh deploy-pipline/scripts/ops/peach.sh monitor FULL
sh deploy-pipline/scripts/ops/peach.sh monitor OFF
```

BASIC 启动 Prometheus/Grafana，FULL 增加 Alloy/Loki/Tempo，OFF 停止监控但保留卷。已有旧 OTel Collector 停用。Grafana 预置 Loki/Tempo 数据源，仅 FULL 可用。同步更新私有 OBSERVABILITY_MODE 并重新上传 Jenkins Secret file；FULL 才开启业务应用的 OTLP 导出，应用下次发布时生效。切回 BASIC/OFF 时应先通过应用发布关闭 OTLP，避免发送失败日志。

其他操作：`sh deploy-pipline/scripts/ops/peach.sh resources` 查看资源；`sh deploy-pipline/scripts/ops/peach.sh harbor ps` 查看 Harbor 状态。
