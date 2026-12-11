---
name: using-peach-validation
description: 给请求、DTO/QO、嵌套数据、服务方法或配置属性添加、调整或审查 Jakarta Validation 时使用。
---

# Peach Jakarta Validation

常用接入与细化场景见 [使用样例](references/patterns.md)，按当前目标读取。

从实际入口和允许的输入范围出发，确定字段约束、有效分组和级联路径，再按下表定位手册章节。

本 Skill 的“强制规范”属于项目编码规范，适用于本次新增、修改的校验及其直接调用链。依据用户维护的 [JSR 手册](../../../docs/jsr-validation-guide.md)，按下表只读相关章节；不因触及 DTO 就加载整本手册或整改全仓。

## 按场景选择

| 当前任务 | 先确定的契约 | 手册章节 |
| --- | --- | --- |
| DTO/QO/请求参数 | 支持类型、必填/可选、实际触发入口和有效分组 | `3–4` |
| 嵌套对象/集合/Map | 对象、容器、元素的约束层次及子对象有效组 | `5、6.3` |
| 条件必填/跨字段/顺序 | 类级约束或组序列；不依赖约束声明顺序 | `6–7` |
| Service/编程式/配置绑定 | Spring 管理与代理路径、对象生命周期、启动与刷新边界 | `8、10.1` |
| Fail Fast/批量/异常 | 是否改变错误收集契约、资源上限及安全输出 | `9、11` |
| 用户要求测试或排障 | 只选择目标调用路径和已授权检查 | `13` |

## 强制规范

1. 仅使用 `jakarta.validation`，不混用 `javax.validation`。优先标准约束，类型必须受支持；字符串必填用 `@NotBlank`、引用必填用 `@NotNull`，集合非空与元素非空分别声明。格式/范围约束通常允许 null，可选与必填必须分开；必填数值优先包装类型，金额使用 BigDecimal。
2. 注解必须有真实触发入口。常规 CRUD 新增/更新使用 `PeachGroup.InsertGroup` / `UpdateGroup`；更新主键必填，其他字段按命令契约处理，不机械收紧部分更新。专用 DTO 不强套 CRUD 分组；QO 有约束也必须在入口触发。
3. `PeachGroup` 当前四组均不继承 Default。显式选择 CRUD 组不会自动执行未声明 groups 的约束；新增约束必须核对入口组、字段组和级联组是否对应。不得擅自改变组继承或默认组语义来掩盖漏校验。
4. 属性/容器元素上的 `@Valid` 负责级联，不拒绝 null；MVC 请求参数上的 `@Valid` 可触发默认组校验，但不能代替 `@Validated(目标组)` 选择 CRUD 组。集合长度、元素约束及嵌套字段分别处理；必要时在级联处显式 `@ConvertGroup`。请求根集合优先 DTO 包装，不能凭元素注解推断 MVC 已执行校验。
5. 同组约束无固定执行顺序；阶段依赖用 GroupSequence 等明确表达。Fail Fast 不保证首个字段顺序，不因局部需求改变全局 Validator。已有 Controller 类级 `@Validated` 不擅自切换到 MVC 原生方法校验路径。
6. 自定义约束先查现有实现，明确支持类型、null、分组与英文 message；注解具备运行期保留、正确 Target、`message/groups/payload`。Validator 不保存请求状态，`isValid` 线程安全，空值职责独立。跨字段约束须安全处理缺失/非法格式，不能假定字段约束先执行；字符串时间严格解析，不直接套用只支持时间类型的约束。
7. 方法校验核对 Spring Bean、`@Validated`、外部代理调用与继承契约；自调用或手动 new 不视为生效。编程式校验复用注入的 Validator，不逐请求创建工厂，不关闭 Spring 管理的 Factory；`validateProperty/validateValue` 不能替代完整对象校验。
8. 参数约束不替代权限、机构范围、业务状态、事务或唯一索引；不在逐字段/逐行 Validator 中重复查库或远程调用。声明/类型错误不能伪装成用户参数错误，不完整输出 Violation、invalidValue、rootBean 或敏感 Map 键，不把用户输入拼进 EL/消息模板。

## 当前实现边界

- 先查 `peach-common/src/main/java/com/peach/common/PeachGroup.java`、目标模块 POM、DTO/QO 和入口，依赖版本以项目实际声明为准，不从手册固定补丁版本推断运行环境。
- 手册中的 `ValidationPlan`、`validationExecutor`、Peach 自定义约束和 Starter 描述须查到源码后才能使用；不能把手册中的实现描述直接当作当前仓库能力，也不凭示意片段新增依赖或编造 API。
- 本规范是编码约束，不是全仓自动校验已覆盖的声明。历史接受范围、异常响应、分组或公共约束的兼容性变化按根 AGENTS.md 确认；不顺带实现 Starter、全局 Advice 或业务迁移。
- 编写或修复校验代码不自动授权构建、测试或启动服务，执行与交付遵循根 AGENTS.md。

## 使用后增量自查

修改文件后、交付前，只对本次差异及直接关联契约逐项自查，跳过不涉及的条目。范围内问题直接修正；新增边界再确认。不生成例行证据清单，也不因此运行构建、测试、服务或全仓扫描。

- [ ] 从本次入口反查字段约束：类型是否支持、必填与可选是否分开、有效组是否真正覆盖；Peach CRUD 组不自动包含 Default。
- [ ] 核对嵌套、容器元素、根集合和 ConvertGroup 的完整触发链；存在 @Valid 不等于对象一定非空或已经执行校验。
- [ ] 检查方法校验的 Bean、代理、调用方向和继承契约；编程式校验复用受管 Validator，不逐请求创建或关闭工厂。
- [ ] 检查本次自定义 Validator 的 null 策略、线程安全、严格类型与英文消息；不把声明错误当成用户输入错误。
- [ ] 检查错误输出不泄露 invalidValue、rootBean、敏感键或整个 Violation；历史接受范围和分组未被无授权收紧。
