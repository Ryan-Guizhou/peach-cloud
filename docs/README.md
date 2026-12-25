# 项目文档

家族 README 写依赖、配置、调用和边界。`*-quickstart` 只保留可运行代码。这里只保留复杂自研模块的机制说明，以及跨模块手册。同一事实只写一处，README 用链接指向对应 guide。

| 文档 | 内容 |
| --- | --- |
| [平台公共配置与公告](platform-settings-guide.md) | 字典、值集、快码职责，版本发布、多语言、公告阅读撤回与双栈白名单 |
| [JSR 校验手册](jsr-validation-guide.md) | Jakarta Validation 的分组、级联、方法校验和项目入口 |
| [虚拟线程](virtual-thread-guide.md) | 双容量、Permit、取消、关闭和全量配置 |
| [RocketMQ](rocket-guide.md) | 发送、消费、幂等、Outbox 和事务消息 |
| [调度执行侧](scheduler-guide.md) | 执行链路、Provider SPI、SQL 和排障 |
| [网关限流](gateway-limit-guide.md) | 多算法限流、Lua、故障策略和验证 |
| [部署流水线](pipleline-deploy-guide.md) | 拓扑与数据保护、冷启动、日常发布和排障 |
