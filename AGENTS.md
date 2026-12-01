# Peach Cloud Agent Guide

本文件是 peach-cloud 的仓库级 Agent 工作引擎，也是跨 Codex、Cursor 及其他兼容 Agent 的唯一总入口。

## 1. Source of Truth

技术事实按以下优先级确认：

1. 当前分支源码、测试、POM、配置、SQL 与可执行 quickstart。
2. 当前依赖版本的官方文档。
3. 当前仓库正式文档。
4. `.agents/skills` 中的共享 Skill。
5. Agent 专属运行时配置。
6. 历史实现、历史 README 与模型记忆。

上述优先级用于确认“当前实现了什么”，不用于豁免工程规范。历史源码违反本文件或共享 Skill 时，应确认影响面后整改；不能把历史实现当成合规依据。禁止根据旧文档、相邻模块或模型记忆推断已经实现某项能力。

## 2. Project Baseline

- 后端：Java 21，Maven 多模块，Spring Boot `3.5.4`，Spring Cloud `2025.0.0`，Spring Cloud Alibaba `2025.0.0.0`。
- 前端：`peach-cloud-front`，Vue 3 + TypeScript + Vite，独立 npm 工程，不属于 Maven reactor。
- 具体依赖版本始终以当前根 `pom.xml`、`peach-dependencies` 与 `package.json` 为准。

## 3. Work Engine

所有 Agent 使用同一工作引擎：

```text
Task Intake
  -> Complexity Gate
     -> SIMPLE: 直接取证
     -> COMPLEX: grill-me -> grilling -> 用户确认
  -> Evidence Routing
  -> Skill Routing
  -> Implementation
  -> Verification
  -> Documentation when affected
  -> Delivery
```

### 3.1 Complexity Gate

满足以下条件时可判定为 SIMPLE，并跳过 Grill：

- 需求明确且只有一个明显合理实现。
- 影响范围局部。
- 不改变公共 API、SPI、配置契约、数据模型、权限、安全边界、并发/事务模型。
- 不涉及模块拆分、跨模块重构、迁移策略或兼容性取舍。
- 不存在需要用户决策的隐含边界。

典型 SIMPLE：明确 bug、拼写/文案、确定性的 import/type 修复、小范围测试补充、无行为变化机械修改。

命中以下任一项即为 COMPLEX：

- 新功能、架构调整、模块拆分/合并。
- 公共 API / SPI / 配置契约 / 数据库模型变化。
- 权限、认证、安全边界变化。
- 并发、事务、资源生命周期变化。
- 跨模块重构、迁移策略、兼容性取舍。
- 存在多个合理方案或需求边界不清。
- 用户明确要求 grill / stress-test / 先确认边界。

无法判断时按 COMPLEX 处理。

### 3.2 Grill Gate

COMPLEX 任务在修改代码前必须使用 `grill-me`，由其调用 `grilling`。

Grill 必须形成 design tree，按 frontier 分轮确认；环境事实由 Agent 自己查证，不把可查事实反问给用户。

frontier 清空后输出 Implementation Contract，至少包含：

- Goal
- Scope
- Non-goals
- Compatibility
- Constraints
- Migration
- Verification
- Risks

只有用户明确回复“确认 / 开始 / 可以实现”等授权后，才能进入实现阶段。用户已明确授权继续实现的当前任务，不重复 Grill。

确认后的局部实现选择由 Agent 自行取证决定；只有新增兼容性、权限、密钥迁移、事务模型等未确认边界才重新提出具体方案。不得把 Skill 中的泛化“先问用户”变成重复确认同一范围的理由。

## 4. Minimal Context

只加载当前任务真正需要的 Skill 和源码。

按下一节的路由选择 Skill。代码 + 文档任务先完成代码事实与行为验证，再进入文档工作流；前端只有视觉/交互任务才叠加设计 Skill。

默认一个主 Domain Skill。只有真实跨领域耦合才增加第二个，禁止无意义 Skill 链式叠加。

扫描任务先区分常规 CRUD、专用接口、公共库/基础设施和测试，再选择适用规则。工具类、异常、常量、内部类型和未跟踪源码不能因没有 Dao XML 或未出现在某个 appliesTo 模式里而漏扫。

## 5. Skill Routing

共享 Skill 的唯一事实源是 `.agents/skills/<skill-name>/SKILL.md`。

| 任务范围 | Skill |
| --- | --- |
| Java 工程规范、Javadoc、日志、事务/资源基础规则 | `using-peach-java-engineering` |
| Virtual Thread、背压、Permit、取消、关闭 | `using-peach-virtual-thread` |
| Scheduler、Claim、执行侧、Provider、Transport | `using-peach-scheduler` |
| RocketMQ、事件、消费、事务消息、Outbox | `using-peach-rocket` |
| Storage、对象路径、Provider、直传、分片 | `using-peach-storage` |
| Redis / Redisson、缓存、Stream、锁、队列 | `using-peach-redis` |
| Email、SMTP、模板、幂等、附件 | `using-peach-email` |
| Vue 3、路由、权限、Pinia、Axios、UI | `using-peach-front` |
| README、Design、Requirement、Tutorial、Reference、ADR | `project-doc-engineer` |
| 复杂需求、方案、设计边界确认 | `grill-me` |

没有对应 Domain Skill 时依赖当前源码与共享工程 Skill，不为了覆盖模块数量新增低价值 Skill。

## 6. Agent-specific Adapters

共享规则和 Skill 不得复制到 `.codex/skills` 或 `.cursor/skills`。

允许保留 Agent 原生运行时适配：

- `.codex/config.toml`：Codex MCP / approval / runtime 配置。
- `.cursor/mcp.json`：Cursor MCP 配置。
- `.cursor/rules/*.mdc`：仅允许薄适配，例如通过 `globs` 将特定文件类型路由到共享 Skill；不得复制共享规范正文。

Agent 专属目录只负责“怎么接入”，共享行为定义由本文件和 `.agents/skills` 负责。

## 7. MCP Routing

MCP 是证据缺口补全工具，不是默认前置步骤。

### CodeGraph

用于 Java / TypeScript 符号引用、caller/callee、跨模块调用链、公共 API 影响面、Starter 自动装配链。默认只分析目标符号上下 1~2 层；影响面分析才扩大。

### Context7

仅在第三方框架或 SDK 的当前版本 API、配置、生命周期或行为存在不确定性时使用。先从 POM/package.json 确认实际版本。

### GitHub

仅用于远程仓库、Branch、Commit、PR、Issue、Release、Actions 和明确授权的远程协作动作。

### Evidence Escalation

`Current File -> Related Source/Test/Config/POM -> CodeGraph -> Context7 -> GitHub Remote`

一个工具已经解决问题时停止升级。

## 8. Starter Architecture

`peach-component` 与 `peach-middleware` 下可复用 Starter 统一采用：

```text
peach-<family>/
├── README.md
├── README.en-US.md
├── peach-<capability>-autoconfigure/
├── peach-<capability>-starter/
└── peach-<capability>-quickstart/
```

- `*-autoconfigure`：公共契约、ConfigurationProperties、自动配置、默认 Bean、SPI/Provider 装配和 metadata。
- `*-starter`：业务接入的最小依赖聚合。
- `*-quickstart`：可运行最小接入样例；生产模块不得反向依赖 quickstart。

不为了目录对称拆模块。非业务 Starter 家族禁止新增 `example` / `*-example`；示例统一使用 `quickstart`。

## 9. Engineering Hard Rules

优先级：`Correctness > Security > Maintainability > Consistency`。

- 公共 API、公共模型、DAO/XML、配置契约和 Starter 装配变化必须检查影响面。
- 不复制事务失效、资源泄漏、敏感日志、跨层依赖、静默吞错等历史错误。
- Spring Bean 使用构造器注入。
- 中文 Javadoc、English log；类型级 Javadoc 保留 `@Author / @Version / @CreateTime`。
- 所有文本文件 UTF-8 无 BOM。
- secret、token、password、私钥、签名 URL 等敏感数据不得进入源码、日志、文档、测试快照或回复。

### 9.1 清理与方法抽取

- 删除无用 import、变量、私有封装、重复逻辑、过期注释、临时报告和占位代码前，核实调用方、方法引用、重载、反射、框架回调及 SPI。公共 API 的无直接调用不等于可删除。
- 只在一处使用、仅做简单赋值/拼接/转发且没有独立契约的短逻辑留在调用处。不为缩短一行、满足行数限制或凑分层而抽方法、接口、模块和 SQL 片段。
- 具名业务判断、边界校验、复用、资源生命周期和框架入口可以合理抽取；不按方法行数或调用次数机械内联。保留有安全、异常和兼容性价值的说明，删除只复述名称的重复注释。
- 行为问题先验证调用链，再修代码并补有意义的回归测试。禁止自动批量生成空洞 Javadoc、无断言测试或仅匹配实现文本的“测试”来消除报错。
- 保留用户现有工作树修改，不通过 reset、覆盖整个文件、静默删除能力或修改全局工具配置完成清理。

## 10. Documentation

Documentation is part of the product.

- 技术事实必须追溯到 source、configuration、test、POM、SQL、quickstart 或当前版本官方文档。
- 无法证明的事实不写入正式文档。
- `README.md` 为中文主文档，`README.en-US.md` 为英文等价文档；有效内容变更必须同步。
- README 只承担入口、定位、Quick Start、关键边界和深入阅读；复杂实现下沉 `docs/`。
- 架构、流程、调用链、状态、生命周期、部署和数据模型优先用 Mermaid / PlantUML / draw.io。

## 11. Verification

每次编写或修改完成后，从仓库根目录执行统一入口；GitHub Actions 使用同一入口：

```bash
node scripts/verify-changes.mjs
```

统一入口包含编码、规则验证、扫描器回归测试、后端质量门禁、Starter/装配、文档和 SQL 一致性检查。任一阻断失败都应修复并重跑；不能只跑其中一个脚本后声明完成。

### 11.1 后端规范门禁

- `node scripts/check-code-quality.mjs` 扫描全仓后端，按同版本检测器比较当前文件与 Git 基准，阻断新增的确定性违规。变更范围取提交差异、暂存、未暂存和未跟踪文件的并集。
- 本地默认基准为 HEAD；需要审查整段分支差异时用 `--base <commit>`。CI 必须通过 QUALITY_BASE 或 --base 提供真实事件基准，缺失或读取失败应失败，不能退化成空范围通过。
- 本轮实际整改的 Java、Dao XML、POM、配置文件另执行 `node scripts/check-code-quality.mjs --files <仓库相对路径...>`，清零这些文件的确定性违规，不能把原有问题继续带入整改文件。
- `node scripts/check-code-quality.mjs --audit` 生成全仓诊断；完整结果写入 gitignored `runtime/code-quality/report.json`，CI 无论成功失败均尝试上传。报告区分确定性违规与人工复核候选，历史问题分批整改。
- 不新增静态历史基线、忽略列表或检测关闭来压过新增违规。缺少 SQL 过滤、DO 映射、可疑短方法等语义候选须结合实际契约复核，不为消除提示改变业务或生成无用代码。

### 11.2 行为验证与交付

行为代码变更继续执行受影响模块最小充分的 Maven/npm 编译、测试或构建；Java 验证使用实际 JDK 21。认证输入、响应字段、映射、数据范围、事务和资源生命周期变化须有对应行为证据。CI 结构检查通过不能替代这些验证。

删除本轮临时产物和重复报告，保留可复现命令及必要的维护文档。无法执行的检查必须说明失败原因、未验证边界和残余风险，不把跳过或候选未核实写成通过。

## 12. Output Contract

最终只报告：实际修改、关键设计/影响面、实际验证结果、未验证项与残余风险。不要输出 Rule/Skill/MCP 加载流水账。
