---
name: using-peach-java-engineering
description: Peach Cloud Java 工程规范。编写或审查分层、DO/DTO/QO/VO、Dao XML、Service、Controller、Swagger、校验、日志、Javadoc、枚举、Feign、starter、Maven、Nacos 配置、安全、测试和 v1 SQL 时使用。
---

# Peach Java Engineering

规则以 `rules/` 下的 YAML 为准。`rules/manifest.yaml` 是清单。编写或审查某一层之前，读取对应规则文件，并对照其中的 `good` 和 `bad`。

## 审查模式

用户要求扫描、重扫或规范审查时，先读取 [审查执行说明](references/review.md)。盘点请求范围内的源码、测试、XML、POM、配置及相关 SQL/资源，按职责选择规则；不要只扫描 git diff，也不要以某个脚本通过代替全量审查。常规 CRUD、专用接口、基础设施和测试分别确定适用性。发现规则与源码冲突时区分“代码违反规范”和“规则不适用/不可执行”，给出证据再调整。

| 改动 | 规则文件 |
|---|---|
| 模块边界、依赖方向 | `rules/architecture.yaml`、`rules/starter.yaml`、`rules/maven.yaml` |
| 命名、枚举、常量、工具类位置 | `rules/naming.yaml`、`rules/quality.yaml`、`rules/spring.yaml` |
| DO、DTO、QO、VO | `rules/model.yaml`、`rules/java.yaml`、`rules/javadoc.yaml`、`rules/swagger.yaml` |
| 日志和注释 | `rules/logging.yaml`、`rules/javadoc.yaml` |
| Dao 与 XML | `rules/dao.yaml`、`rules/mybatis.yaml`、`rules/format.yaml` |
| Service、Controller | `rules/service.yaml`、`rules/rest.yaml`、`rules/security.yaml` |
| Feign | `rules/feign.yaml` |
| SQL | `rules/database.yaml` |
| Spring、配置 | `rules/spring.yaml`、`rules/configuration.yaml` |
| starter | `rules/starter.yaml`、`references/starter.md` |
| 测试和格式 | `rules/testing.yaml`、`rules/format.yaml`、`references/testing.md` |

Dao 列清单的槽位算法在 `references/dao-column-grid.md`，可执行实现是 `scripts/dao-column-grid.mjs`。正反例在 `examples/mybatis/`。

## 编写完成后的验证

统一完成条件以仓库 AGENTS.md 的 Verification 为准，执行 `node scripts/verify-changes.mjs`。它同时运行规则验证、扫描器测试和 `scripts/check-code-quality.mjs`；不再维护第二份静态违规基线。

整改过的文件另用 `node scripts/check-code-quality.mjs --files <仓库相对路径...>` 严格检查。全仓诊断用 `node scripts/check-code-quality.mjs --audit`，完整结果在 `runtime/code-quality/report.json`。默认门禁按 Git 基准比较确定性违规及其出现次数，不能通过增加豁免或历史快照压过新增问题。

需要定位单个目录时，可直接运行结构检测器；它们仅报告诊断，不再承担历史基线门禁：

```bash
node .agents/skills/using-peach-java-engineering/scripts/check-java.mjs --json peach-common peach-auth
node .agents/skills/using-peach-java-engineering/scripts/check-dao-xml.mjs --json peach-common peach-auth
```

退出码 0 表示本模式没有阻断项，1 表示确定性违规，2 表示调用或读取失败。人工复核候选保持可见，不能当成已确认缺陷。实际自动覆盖与人工证据路径见 [审查执行说明](references/review.md)。不为消除短方法、DO 映射或缺失 SQL 片段候选新增无用代码、删除有效契约说明或改变业务。

## 生成一张业务表

1. 核对审计字段和 `IS_DELETE`。对不上就停下来问用户。
2. 按 `rules/database.yaml` 更新 v1 脚本。
3. 写 DO、DTO、QO、VO。先确认响应字段安全再决定 VO 继承或投影。与前端交互的类型实现 Serializable，使用 @Serial，serialVersionUID 在仓库内唯一。
4. 写 Dao 和 XML。只有表已经存在时才新建 Dao 接口和 Dao.xml；没有独立表的语句写进相关表已有的 Dao。列清单用四列网格，删除字段后重排并保持槽宽 50。
5. 写 Service 的 `pageList`、`selectById`、`add`、`delById`、`update`。
6. 写 Controller 的同名五个入口。不生成 `list`。

修改 POM 和 Java 时保留原有注释格式和缩进，不把层级删掉。if、for、while 和 try 必须写大括号。只抛异常的判断用 ThrowUtil。方法之间，以及代码块与前后语句之间，留出空行。

## 需要确认的契约边界

以下仅适用于准备改变且尚未获得授权的设计边界；只读扫描先自行取证，已确认的实施范围不重复询问。将具体影响与方案交给用户判断，不以泛化规则阻断局部实现。

- 已有表缺少 `PeachDO` 的四个审计字段或 `IS_DELETE`。
- 主键不是单个字符串。
- 枚举、常量或工具类的调用范围无法判断该放全局、服务还是 starter。
- 仓库里没有对应的缓存、锁、幂等或发号能力时。
- 新增公共 SPI、可替换实现契约或跨模块扩展点时，先给出具体方案；普通类、既有接口实现和已确认的 Spring 装配调整不重新询问。
