# 快速入门

首次部署请完整执行 [启动与配置](startup-and-configuration.md)，再按照 [CI/CD 操作手册](ci-cd.md) 创建 Jenkins Job、GitLab Webhook。

## 日常开发

1. 打开 Docker Desktop，等待已有容器恢复。
2. 在项目根目录执行 `sh deploy-pipline/scripts/ops/peach.sh health`，确认基础设施已就绪。
3. 使用 IDE 修改代码、执行本地测试。
4. 提交至你的 GitLab 研发分支；经审核后合并到受信任的部署分支。
5. 打开 Jenkins 对应 Job 查看 Console Output。只有发布和 Verify applications 成功才算上线。
6. 访问 http://peach_cloud.peachsoft.com 验证功能。

手工首次发布：BUILD_BRANCH=AUTO、BUILD_MODE=ALL、STOP_UNSELECTED_SERVICES=false。日常使用 AUTO。不要通过普通提交触发基础设施升级。
