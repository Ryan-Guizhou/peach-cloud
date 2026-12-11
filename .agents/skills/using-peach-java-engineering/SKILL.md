---
name: using-peach-java-engineering
description: 在 Peach 新增或修改 Java API、服务、模型、DAO、配置或公共模块时定位工程规范，也用于源码审查。
---

# Peach Java Engineering

常用接入与细化场景见 [使用样例](references/patterns.md)，按当前目标读取。

先按本次改动的职责选下表的规则，例如新增查询核对 QO、DAO/XML 和返回模型，接入基础设施再读该能力的领域 Skill。

`rules/*.yaml` 是项目正式规范，`rules/manifest.yaml` 为清单。先读本次职责的规则条目，再查看当前模块合规实现；不把文件名匹配当作规则适用性的唯一依据。执行、确认和修改范围统一遵循根 AGENTS.md。

| 本次职责 | 按需规则/资料 |
| --- | --- |
| 模块/Starter/Maven | `rules/architecture.yaml`、`rules/starter.yaml`、`rules/maven.yaml`；Starter 细节见 `references/starter.md` |
| 命名、工具、Bean | `rules/naming.yaml`、`rules/quality.yaml`、`rules/spring.yaml` |
| DO/DTO/QO/VO | `rules/model.yaml`、`rules/java.yaml`、`rules/swagger.yaml` |
| JSR/Jakarta 约束、分组、级联和方法校验 | `../using-peach-validation/SKILL.md` 的强制规范；只读手册相关章节 |
| 注释/日志 | `rules/javadoc.yaml`、`rules/logging.yaml` |
| DAO/XML | `rules/dao.yaml`、`rules/mybatis.yaml`、`rules/format.yaml`；列网格见 `references/dao-column-grid.md` |
| Service/REST/权限 | `rules/service.yaml`、`rules/rest.yaml`、`rules/security.yaml` |
| Feign | `rules/feign.yaml` |
| SQL | `rules/database.yaml` |
| 配置 | `rules/configuration.yaml`、`rules/spring.yaml` |
| 用户要求编写/调整测试 | `rules/testing.yaml`、`references/testing.md` |
| 格式 | `rules/format.yaml`、`rules/quality.yaml` |
| 新表常规 CRUD 联动 | `rules/database.yaml`、`rules/model.yaml`、`rules/dao.yaml`、`rules/service.yaml` |
| 用户要求工程审查 | `references/review.md` 中本次范围对应章节 |

只读相关条目；例如改一条日志不加载全部 Service、模型、测试或 CRUD 指南。规则中的 good/bad 用于理解边界，不是复制后即合规的模板。

质量检查执行范围遵循根 AGENTS.md 第 7 节；规则/检测器、schema、ID 保持现有契约，不维护静态历史豁免。检查器提示的语义候选须结合源码判断。

## 使用后增量自查

修改文件后、交付前，只对本次差异及直接关联契约逐项自查，跳过不涉及的条目。范围内问题直接修正；新增边界再确认。不生成例行证据清单，也不因此运行构建、测试、服务或全仓扫描。

- [ ] 沿本次入口到 Service、DAO/XML、模型与直接调用方检查签名和映射；只对实际涉及的职责应用规范，不机械补齐 CRUD 或清理邻近旧代码。
- [ ] 核对本次新增依赖、Starter 装配条件、配置前缀、默认值和环境来源；公共契约变化检查直接影响面的闭合。
- [ ] 对本次写流程检查权限/机构范围、事务代理与提交时点、唯一冲突和外部副作用；锁释放不得早于受保护事务的必要边界。
- [ ] 复核新增/修改的 Javadoc、英文日志、敏感输出、UTF-8 和类型职责；需要 Jakarta 校验时使用对应 Skill 自查。
- [ ] 文档只描述实际能力，技术手册放根 docs 对应模块；已授权的测试按职责归属，不用空断言或 Mock 冒充真实接入。
