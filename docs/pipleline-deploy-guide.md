# Deploy Pipeline

入口和日常边界见 [deploy-pipline/README.md](../deploy-pipline/README.md)。本文说明拓扑、冷启动、日常发布和排障。私有密码只放在本机 `deploy.env` 或 Jenkins Secret file，不写入 Git。

## 1. 拓扑与数据保护

```mermaid
flowchart TB
    subgraph ProtectedDevOps[Protected DevOps]
        GitLab
        Jenkins
        Nexus
        Registry
    end
    subgraph ReconciledRuntime[Reconciled Runtime]
        MySQL
        Redis
        Nacos
        MongoDB
        RocketMQ
        Observability
    end
    subgraph Application[Application]
        Services[Selected Peach Services]
    end
    GitLab --> Jenkins
    Jenkins --> ReconciledRuntime
    Jenkins --> Services
    Services --> ReconciledRuntime
```

已经跑通的 GitLab、Jenkins、Nexus、Registry 及其 external volume 是受保护资产。日常 Pipeline 不重建它们。`preflight.sh` 要求已有 `peach-devops` 网络，以及可访问的 `local-registry`、`nexus` 和 `jenkins`；缺失时失败退出。

Runtime 对账使用当前 Compose 定义执行 `up -d`。属于当前 Compose project 的容器按新镜像、环境变量和挂载更新。external volume 随容器替换继续保留。一次性冷启动里的 Runtime 也走同一套 `start-runtime.sh`。

| 组件 | 固定容器 / Volume |
| --- | --- |
| GitLab | `gitlab` / `peach-gitlab-config` / `peach-gitlab-data` |
| Jenkins | `jenkins` / `peach-jenkins-data` |
| Nexus | `nexus` / `peach-nexus-data` |
| Registry | `local-registry` / `peach-registry-data` |

MySQL、Redis、Nacos、MongoDB、RocketMQ、Observability 和应用继续使用各自的 external volume。保护的是数据卷，不是永不更新的旧 Runtime 容器定义。

网络：

- `peach-devops`：Jenkins、Nexus、Registry、GitLab、DevOps Nginx 与部分 Observability。
- `peach-cloud-runtime`：应用、Runtime 中间件、Jenkins、DevOps Nginx 与部分 Observability。

Jenkins 只在需要时附加到 runtime 网络，不会因此重建 Jenkins 容器。

## 2. 初始化边界

`reconcile-runtime.sh` 依次确保网络和 volume、同步配置、对账 Middleware/Observability、验证、执行 MySQL / Mongo 用户 / Nacos / RocketMQ 的幂等初始化，然后再次验证。

- MySQL：按 baseline schema 的预期表集合补建缺失表，执行幂等 seed，并在 `PEACH_DEPLOY_SCHEMA_HISTORY` 记录 `baseline-v1` 和 checksum。这能补上中断后的半初始化库，不是通用版本化迁移。
- MongoDB：只确保业务用户存在并授予目标库 `readWrite`。不创建 collection、index 或 seed，也不轮换已有用户密码。
- Nacos：缺少的 namespace 会创建，缺少的 DataId 会发布，已有 DataId 默认保留。只有显式执行 `init-nacos.sh --sync` 才覆盖同名配置。当前默认 `NACOS_AUTH_ENABLE=false`。在客户端认证参数完整验证前，不要只改 Secret 就打开认证。
- RocketMQ：`config/rocketmq/topics.json` 是声明式 catalog。`ensure` 创建缺失 Topic，`verify` 只检查，`off` 不治理。

文件存储默认 `PEACH_STORAGE_PRIMARY=local`，数据写入 `peach-fileservice-upload` volume 的 `/app/upload/peach-storage`。OSS、COS、BOS、OBS 只有 AccessKey 和 SecretKey 同时配置才写入 Nacos；半组凭据在渲染阶段失败。

Runtime env、Maven settings、Nacos 渲染文件和初始化临时文件在正常、失败和中断路径中清理。Secret、token 和密码不得进入日志、报告或 Git。

当前不自动处理：全新 Nexus/GitLab/Jenkins 的产品级首次管理员和 Job、volume 备份恢复、Mongo 密码轮换、发布失败后的自动镜像回滚、前端 HTTP 健康检查，以及通用数据库版本迁移。

非业务镜像的兼容基线在 `../deploy-pipline/config/compatibility-baseline.json`，默认版本在 `deploy-pipline/env/defaults.env`。

## 3. 冷启动与已有环境

工作目录是仓库根目录。本地执行需要 Docker、Docker Compose、Node.js 和 Git。Windows 使用 Docker Desktop Linux containers，并用 Git Bash 执行 `.sh`。路径写成容器内可见的形式，不要写 `D:\...`。

从 `../deploy-pipline/env/deploy.env.example` 复制私有文件。非敏感默认值在 `deploy-pipline/env/defaults.env`。同名私有值覆盖默认值。至少填写 MySQL、Redis、Mongo、Nexus 和 Grafana 的密码，且不能保留 `change_me` 占位。

已有 Jenkins/GitLab 时不要重新 bootstrap DevOps，也不要删除原 external volume。生成 Runtime env 后做只读检查，再对账 Runtime：

```bash
node deploy-pipline/scripts/config/render-runtime-env.mjs \
  --secrets deploy-pipline/env/deploy.env \
  --output deploy-pipline/runtime/generated/deploy.env
PEACH_ENV_FILE="$PWD/deploy-pipline/runtime/generated/deploy.env" \
  sh deploy-pipline/scripts/ci/preflight.sh
PEACH_ENV_FILE="$PWD/deploy-pipline/runtime/generated/deploy.env" \
  sh deploy-pipline/scripts/bootstrap/reconcile-runtime.sh
```

全新主机还没有 Jenkins 时，冷启动命令见模块 README。它会创建缺失的 network/volume、启动或保留已有 DevOps、对账 Runtime，并完成上述初始化。冷启动不代替 Nexus、GitLab、Jenkins 的产品级首次账号、仓库和 Job 配置。

Jenkins Credential 使用 Secret file，ID 为 `peach-deploy-env`。上传确认后的 `deploy.env`，不要把真实密码写入 Jenkinsfile。

## 4. 日常发布

```mermaid
sequenceDiagram
    participant G as GitLab
    participant J as Jenkins
    participant M as Runtime
    participant A as Application
    G->>J: Webhook 或参数构建
    J->>J: Checkout 并计算 AUTO / SELECTED / ALL
    J->>M: 只读检查 DevOps，再对账 Runtime
    J->>A: 构建选中的 launch 模块、推镜像、部署并验证
```

Pipeline 脚本在 `../deploy-pipline/Jenkinsfile`。分支和 `BUILD_MODE` 见模块 README。发布时还有两条事实：

- `STOP_UNSELECTED_SERVICES=false`：不停止未选中的服务。
- 镜像标签使用当前 Git commit 的 12 位短 SHA。

Webhook 日常推荐 `BUILD_BRANCH=AUTO`、`BUILD_MODE=AUTO`。发布后查看：

```text
deploy-pipline/runtime/reports/compatibility-report.md
deploy-pipline/runtime/reports/rocketmq-status.txt
```

基础设施验证：

```bash
PEACH_ENV_FILE="$PWD/deploy-pipline/runtime/generated/deploy.env" \
  sh deploy-pipline/scripts/bootstrap/verify-infrastructure.sh
```

## 5. 排障

先看 Jenkins 失败阶段，再看兼容性报告和 `rocketmq-status.txt`，然后看 `docker ps -a`、`docker logs` 和 network/volume。挂载、环境变量或 Compose 定义有问题时重新执行 `reconcile-runtime.sh`。

不要用下面的命令处理业务发布失败：

```bash
docker compose down -v
docker volume prune
docker system prune --volumes
docker volume rm <protected-volume>
```
