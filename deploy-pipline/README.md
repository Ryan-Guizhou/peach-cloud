# Peach Cloud 单机部署

[English](README.en-US.md)

Docker Compose 管理常驻基础设施，Jenkins 构建和发布业务应用。已有组件版本及外部卷不变；Harbor 替代独立 Registry，Prometheus + Grafana 默认运行，完整监控按需启用。

- [首次安装及配置（完整操作手册）](docs/startup-and-configuration.md)
- [从提交代码到自动上线](docs/ci-cd.md)
- [日常开发快速入门](docs/getting-started.md)
- [架构、资源与数据迁移](docs/architecture-and-operations.md)

准备好 Harbor 官方安装目录和私有配置后，在仓库根目录执行：

```sh
sh deploy-pipline/scripts/ops/peach.sh bootstrap
sh deploy-pipline/scripts/ops/peach.sh health
```

日常发布只检查基础设施，不启动或重建它们。已有 DevOps 容器默认保留；维护窗口可显式设置 PEACH_RECREATE_DEVOPS=true 应用新配置。严禁提交私有 deploy.env 或证书私钥。
