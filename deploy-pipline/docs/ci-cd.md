# 从代码提交到自动部署

## 1. 创建 Jenkins Job

先完成 [启动与配置](startup-and-configuration.md)。Jenkins Job 仅部署可信研发分支，因为 Docker Socket 与部署凭据具有高权限。

1. Jenkins 首页 → New Item，名称 peach-cloud-deploy，选择 Pipeline。
2. Pipeline → Definition 选择 Pipeline script from SCM，SCM 选择 Git，Repository URL 填 GitLab 实际 Clone URL（容器内可访问，例如 http://gitlab/你的命名空间/peach-cloud.git），Credentials 选择之前保存的 GitLab 凭据。Branch Specifier 填 */main 或实际专用部署分支，Script Path 填 deploy-pipline/Jenkinsfile。
3. Build Triggers 勾选 Build when a change is pushed to GitLab，选择 Push Events，限制为目标部署分支。Advanced → Secret Token 生成 Token，保存 Job。复制插件实际显示的 Webhook URL。
4. GitLab 项目 → Settings → Webhooks：填 URL 和 Secret Token，勾选 Push events，保存。两容器共享 peach-devops 网络，内部 URL 可用 http://jenkins:8080/project/peach-cloud-deploy（以实际插件路径为准）。若本地网络访问被 GitLab 拦截，管理员只放行可信 Jenkins 地址。Test → Push events 确认 HTTP 2xx 及 Jenkins 收到请求。
5. 首次运行 Job，若还未显示参数，先运行一次让 Declarative Pipeline 注册参数；第一次正式部署选 BUILD_BRANCH=AUTO、BUILD_MODE=ALL、STOP_UNSELECTED_SERVICES=false。
6. 查看 Console Output，确认 Verify applications 与最终 SUCCESS。之后普通提交使用默认 AUTO。

## 2. 开发者日常流程

在研发机完成修改、测试及代码审核后，将变更推送至受信任的 GitLab 部署分支：

```sh
git status
git add <实际修改的文件>
git commit -m "feat: 描述本次变更"
git push origin <受信任的部署分支>
```

GitLab Webhook 触发 Jenkins，无需登录 Nacos 手工发布配置，无需逐个重启微服务。

```mermaid
flowchart TD
  A[GitLab Push] --> B[Jenkins Checkout]
  B --> C[识别变更服务]
  C --> D[只读检查基础设施及 Registry]
  D --> E[Maven / Node 构建]
  E --> F[可选 Sonar 后端质量门禁和 Nexus 制品发布]
  F --> G[构建并推送镜像]
  G --> H[从 Registry 拉取镜像]
  H --> I[Nacos 差异发布]
  I --> J[Compose 更新选定应用]
  J --> K[健康检查及报告]
```

## 3. 构建参数

| 参数 | 说明 |
| --- | --- |
| BUILD_BRANCH | AUTO 使用 Job SCM 分支，或手工指定受信任分支 |
| BUILD_MODE | AUTO 根据 Git Diff、ALL 全量、SELECTED 指定服务 |
| DEPLOY_SERVICES | SELECTED 时使用，如 peach-auth,peach-gateway |
| STOP_UNSELECTED_SERVICES | 默认 false，未选服务继续运行 |

第一次 AUTO 没有上一次成功提交时保守全量构建。共享模块变更影响后端；deploy-pipline 变更暂保守全量。Sonar 启用后完整后端 reactor 执行质量门禁，镜像仍按变更选择。Maven 先 verify + 分析，质量门禁通过才 deploy；Sonar 关闭时沿用现有 Maven clean deploy。Jenkins Executor=1，Maven/前端构建串行。

## 4. 发布顺序

镜像 tag 使用当前 Git commit 的 12 位短 SHA；不依赖 latest。所有选定镜像成功推送至 localhost:5000/peach-cloud 并拉取后才更新 Nacos。Nacos 比较当前 Data ID 与渲染结果，仅写入实际变更，验证返回值及读回内容，不删除未管理配置。此模式以 Git 管理模板为准：手工控制台修改会被相应模板覆盖，需先回写 Git。部分配置需应用重启才生效，本阶段对部署目录变更保守全量重建。

CI 不执行基础设施启动、重建、SQL 初始化、数据卷清理；数据库结构变更由运维在维护窗口先执行。本阶段不实现跨 Data ID 原子事务、自动数据库迁移或自动回滚。

## 5. 验证及常见问题

- Jenkins Console Output：Verify applications 检查应用运行状态及 Actuator。
- Registry UI（http://localhost:5001）：检查当前 Commit tag。
- Nacos 控制台：确认目标配置、服务注册。
- http://peach_cloud.peachsoft.com：登录及业务接口冒烟测试。
- Registry 推拉失败：确认 localhost:5000 可访问、Docker Engine 允许该本机 HTTP 仓库、5000 未被其他容器占用。默认不执行 docker login；5001 仅为 UI 端口。
- Nexus 401：核对 Secret file、仓库权限和 server ID。
- Sonar quality gate failed：查看 SonarQube 项目，修复后重新提交。
- Nacos 失败：检查 namespace/group、鉴权、配置模板与占位符。

发布失败不重启数据库，不删除卷。若要恢复已知可用应用版本，可重新发布旧提交（通过受信任恢复分支或经审核 revert），并确认 Nacos 及数据库兼容。
