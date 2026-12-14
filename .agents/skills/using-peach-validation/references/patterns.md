# Validation 接入样例

## 新增与更新分组

以下字段摘自 RoleDTO；这是字段片段，字段中文 Javadoc 和 @Schema 随实际模型补齐。使用 com.peach.common.PeachGroup 和 jakarta.validation.constraints.NotBlank/Size。片段放入实际 DTO，其 Serializable、Schema 与 serialVersionUID 依工程规范补齐。

```java
@NotBlank(message = "Role id must not be blank", groups = PeachGroup.UpdateGroup.class)
private String roleId;

@NotBlank(message = "Role name must not be blank", groups = PeachGroup.InsertGroup.class)
@Size(max = 64, message = "Role name must not exceed 64 characters",
        groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
private String roleName;
```

Controller 新增参数使用 @Validated(PeachGroup.InsertGroup.class) @RequestBody RoleDTO input，更新参数使用 UpdateGroup。PeachGroup 未继承 Default，字段与实际入口选择的组必须对应。

更新入口收到 `{"roleName":"审核员"}` 时，应在请求绑定后因缺少 `roleId` 拒绝请求。如果把示例中的角色 ID 改成下面的注解，约束将落在 Default，更新入口选择的 UpdateGroup 不会执行它。

```java
// 反例：更新入口仅选择 UpdateGroup，主键校验未生效。
@NotBlank(message = "Role id must not be blank")
private String roleId;
```

把主键约束声明回 UpdateGroup 即可。名称是否必填与长度约束分别判断。示例保留新增必填、更新可省略名称的入口校验语义，实际字段合并与空串处理仍按更新契约实现。主键通过格式校验后，Service 还需判断当前用户是否有权操作目标角色。

## 嵌套对象与集合

以下为组合父 DTO 的改写片段，并非仓库已有父模型；字段中文 Javadoc 和 @Schema 随业务补齐。在父 DTO 中声明以下字段，使用 jakarta.validation.Valid 和 java.util.List，NotNull、NotEmpty、NotBlank 来自 jakarta.validation.constraints。父入口选择 InsertGroup，子 RoleDTO 的同组约束沿级联执行，元素上的分组也显式对应入口。

```java
@NotNull(message = "Role must not be null", groups = PeachGroup.InsertGroup.class)
@Valid
private RoleDTO role;

@NotEmpty(message = "User ids must not be empty", groups = PeachGroup.InsertGroup.class)
private List<@NotBlank(message = "User id must not be blank",
        groups = PeachGroup.InsertGroup.class) String> userIds;
```

集合大小限制按接口实际批量上限声明；子对象 Default 组转换见下方场景表。

## 主动调用 Validator

构造器注入 jakarta.validation.Validator，使用 jakarta.validation.ConstraintViolation 和 java.util.Set。input 为实际 RoleDTO，所在方法返回 boolean。

```java
Set<ConstraintViolation<RoleDTO>> violations =
        validator.validate(input, PeachGroup.InsertGroup.class);
return violations.isEmpty();
```

该 boolean 只适用于调用方会明确处理 false 的检查逻辑，不能忽略返回值后继续写入。需要业务错误结果时，按目标模块既有异常契约处理 violations，仅提取安全字段路径和英文消息，不序列化整个 Violation/invalidValue/rootBean。

## 部分更新、方法校验与配置场景

| 场景 | 必须核对的细节 |
| --- | --- |
| 部分更新 | 上方 roleName 在 UpdateGroup 仅有限长约束，null 可以通过；不擅自加更新必填或把空串等同于“不修改”，还需查 Service 的更新映射 |
| 子对象只有 Default 约束 | 在真实级联处评估 @ConvertGroup(from = InsertGroup.class, to = Default.class)；不能转换上方已有 InsertGroup 的 RoleDTO 后让其约束被跳过 |
| Service 方法参数 | 查 @Validated、方法校验装配及外部代理调用；同类自调用、手动 new 和只在参数上添加注解不能证明生效 |
| 配置属性 | 查 @ConfigurationProperties 的真实 Bean 注册和 @Validated、嵌套 @Valid；启动绑定与动态刷新分别核对，不为业务 DTO 新增全局 Validator |
| 校验阶段依赖 | 用真实 GroupSequence 定义顺序；组序列和 Fail Fast 不保证同组字段执行顺序，不改变全局收集策略 |

方法/配置校验属于需要根据目标入口确认的场景，此处不宣称全仓已经启用。组序列、跨字段和自定义约束只在找到当前实现或本次明确新增实现后使用。
