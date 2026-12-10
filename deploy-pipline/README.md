# Peach Cloud Docker CI/CD & Infrastructure

[English](README.en-US.md)

`deploy-pipline` 是 Peach Cloud 的 Docker 基础设施与持续交付目录。当前目标是：**日常只维护一份 Jenkins Secret file，由 Jenkins/Webhook 自动完成运行时配置合成、基础设施对账、数据初始化、按需构建、镜像发布、应用部署和验证，同时保护已经跑通的 GitLab/Jenkins/Nexus/Registry 数据。**

## 自动化边界

```mermaid
flowchart LR
    S[Secret file] --> J[Jenkins]
    G[GitLab Webhook] --> J
    J --> P[只读检查 Existing DevOps]
    J --> R[Runtime Compose Reconcile]
    R --> M[Middleware / Observability]
    R --> D[MySQL / Mongo User / Nacos]
    R --> Q[RocketMQ Topic Reconcile]
    J --> B[按服务 Maven launch / Frontend Build]
    B --> I[Registry Images]
    I --> A[Selected Applications]
    J --> C[Compatibility Report]
```

- 日常 Pipeline 不重建已有 GitLab、Jenkins、Nexus、Registry 及其 external volume。
- Runtime 对账、初始化幂等、凭据写入条件和 Secret 清理见 [部署 Guide](../docs/pipleline-deploy-guide.md)。
- 禁止删除 volume。命令和排障约束见部署 Guide。

## 唯一私有配置

以 [`env/deploy.env.example`](env/deploy.env.example) 为模板维护本地私有配置或 Jenkins Secret file，Credential ID 使用 `peach-deploy-env`。仓库维护的非敏感默认值位于 [`env/defaults.env`](env/defaults.env)。旧版完整 `deploy.env` 仍兼容，私有文件中的同名值覆盖默认值。

## Jenkins 构建模式

- `BUILD_BRANCH=AUTO`：Webhook/当前 SCM 分支；也可手工填写 `main`、`develop`、`feature/...`。
- `BUILD_MODE=AUTO`：根据 Git diff 自动计算受影响服务。
- `BUILD_MODE=SELECTED`：`DEPLOY_SERVICES` 填空格或逗号分隔的服务名。
- `BUILD_MODE=ALL`：构建全部应用。

后端服务目录直接映射到可执行 `*-launch` Maven 模块；公共模块、`.mvn/` 或仓库构建脚本变化时会安全扩大后端构建范围。

## 冷启动与日常运行

已有 Jenkins/GitLab 环境下，日常无需手工执行 bootstrap/init 脚本，直接使用 Webhook 或 Jenkins 参数构建。只有全新 Docker 主机尚未存在 Jenkins 时，才使用一次性冷启动入口：

```bash
PEACH_ENV_FILE=deploy-pipline/env/deploy.env \
  sh deploy-pipline/scripts/bootstrap/bootstrap.sh
```

## 文档

- [部署 Guide](../docs/pipleline-deploy-guide.md)
