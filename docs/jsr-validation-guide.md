# Jakarta Bean Validation（JSR）原理与实战手册

**适用基线：** Java 21、Spring Boot 3.5.4、Spring Framework 6.2、Jakarta Validation 3.0、Hibernate Validator 8.0.2.Final（Boot 3.5.4 默认依赖）。本文是仓库内的校验手册，章节号供按主题查阅。项目强制规范以 `using-peach-validation` 为准；标为示意的片段省略 package/import、Javadoc 和业务上下文，不能当作已在业务仓库通过 CI 的完整类，也不代表仓库里存在同名 Starter。

## 导航

- [1. 本质与设计理念](#1-本质与设计理念)
- [2. 底层架构与执行路径](#2-底层架构与执行路径)
- [3. 常用约束速查](#3-常用约束速查)
- [4. Spring 入口与 CRUD 分组](#4-spring-入口与-crud-分组)
- [5. 嵌套对象、容器及级联](#5-嵌套对象容器及级联)
- [6. 分组顺序、动态分组与转换](#6-分组顺序动态分组与转换)
- [7. 自定义约束、组合及跨字段](#7-自定义约束组合及跨字段)
- [8. 方法级与编程式校验](#8-方法级与编程式校验)
- [9. Fail Fast、规则链与批量导入](#9-fail-fast规则链与批量导入)
- [10. 进阶扩展](#10-进阶扩展)
- [11. 异常、安全与一致性](#11-异常安全与一致性)
- [12. 性能与替代方案](#12-性能与替代方案)
- [13. 测试、排障与源码路线](#13-测试排障与源码路线)

## 1. 本质与设计理念

JSR 303（Bean Validation 1.0）、349（1.1）、380（2.0）定义 Java 对象的约束模型。Jakarta Validation 3.0 迁移到 `jakarta.validation` 命名空间。Spring Boot 3 不使用旧 `javax.validation`。

| 层 | 职责 |
|---|---|
| Jakarta Validation | 标准注解、Validator/Factory、Violation、元数据、SPI |
| Hibernate Validator | 参考实现；约束解析、校验器选择、对象图遍历、分组、消息插值 |
| Spring Framework | MVC 数据绑定、方法代理、依赖注入、MessageSource、错误适配 |
| Spring Boot | Starter 依赖聚合、条件自动配置、默认 ValidatorFactory 和方法校验 |

解决的问题不是单纯减少 if，而是统一输入约束、跨入口执行、元数据复用、扩展、国际化和结构化错误。采用声明式编程、关注点分离、开闭原则、SPI、策略模式、工厂模式、适配器、代理与缓存。规则定义不应耦合 HTTP、数据库或业务流程。

## 2. 底层架构与执行路径

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>
```

Boot 3.5.4 的 Starter 依赖 `spring-boot-starter`、`hibernate-validator` 8.0.2.Final、`tomcat-embed-el` 10.1.43；Hibernate Validator 进一步依赖 Jakarta API、JBoss Logging、ClassMate。BOM 管理补丁版本；用 `mvn dependency:tree` 确认实际依赖，禁止同时混用 javax/jakarta。Hibernate Validator 与 Hibernate ORM 独立。

```mermaid
flowchart TD
    HTTP[Spring MVC request binding] --> SPRING[LocalValidatorFactoryBean]
    SERVICE[Spring AOP MethodValidationInterceptor] --> SPRING
    PROGRAM[Jakarta Validator API] --> ENGINE[Hibernate Validator]
    SPRING --> ENGINE
    ENGINE --> META[BeanMetaDataManager]
    ENGINE --> ORDER[ValidationOrderGenerator]
    ENGINE --> TREE[ConstraintTree]
    TREE --> FACTORY[ConstraintValidatorManager / Factory]
    FACTORY --> VALIDATOR[ConstraintValidator.isValid]
    ENGINE --> EXTRACT[ValueExtractor and cascades]
    VALIDATOR --> RESULT[ConstraintViolation]
    RESULT --> ADAPT[Spring errors or application result]
```

启动时 `ValidationAutoConfiguration` 根据类与 Provider SPI 资源条件装配；`LocalValidatorFactoryBean` 是 Spring `SmartValidator`、Jakarta `Validator` 与 `ValidatorFactory` 的桥梁。默认支持 Spring 创建自定义 ConstraintValidator，保留依赖注入与 MessageSource。`ValidationConfigurationCustomizer` 可定制工厂构建配置；不要因一个属性自行构建重复工厂。

### 2.1 MVC 请求体

```mermaid
sequenceDiagram
    participant C as Client
    participant M as MVC argument resolver
    participant J as Jackson
    participant B as WebDataBinder
    participant V as Validator
    participant A as Controller
    C->>M: JSON request
    M->>J: Deserialize
    M->>B: Bind and validate
    B->>V: validate(target, groups)
    V-->>B: Violations
    alt Invalid
        B-->>C: Argument validation error
    else Valid
        M->>A: Invoke method
    end
```

普通 `@RequestBody @Valid` 在参数绑定时执行，不依赖 Service AOP。请求体 JSON 格式错误或枚举反序列化失败发生在约束之前。若 MVC 原生方法校验适用，方法参数约束与级联会由该机制统一处理。Spring 6.1+ 原生 MVC 与类级 `@Validated` 的 AOP 路径不同；不要未经评审改动 peach-cloud 现有类级注解。

### 2.2 方法级校验

```mermaid
sequenceDiagram
    participant C as Caller
    participant P as AOP proxy
    participant V as ExecutableValidator
    participant S as Service
    C->>P: Invoke
    P->>V: validateParameters
    alt Parameter violation
        P-->>C: Exception
    else Valid
        P->>S: Proceed
        S-->>P: Return value
        P->>V: validateReturnValue
        P-->>C: Value or exception
    end
```

### 2.3 Hibernate 内部执行（8.x 简化）

`ValidatorImpl.validate` 获取 BeanMetaData、建立单次 ValidationContext、生成 ValidationOrder、执行约束及级联；`ConstraintTree` 找到匹配类型的校验器，`ConstraintValidatorManager` 复用初始化实例。`ValueExtractor` 提取容器元素，消息插值产生 ConstraintViolation。元数据与校验器缓存通常由工厂复用，不等于每次反射全量扫描；内部类不是公共 API，不直接依赖。自定义校验器 `isValid` 需线程安全，不能保存每次请求对象。

## 3. 常用约束速查

| 注解 | 支持类型/含义 | null |
|---|---|---|
| `@NotNull` / `@Null` | 任意引用，分别非空/必须空 | 不通过/通过 |
| `@NotBlank` | CharSequence，至少一个非空白字符 | 不通过 |
| `@NotEmpty` | CharSequence、Collection、Map、数组 | 不通过 |
| `@Size(min,max)` | CharSequence、Collection、Map、数组 | 通过 |
| `@Min` / `@Max` | 整数范围及规范支持的数值类型 | 通过 |
| `@DecimalMin` / `@DecimalMax` | 精确小数边界，可指定 inclusive | 通过 |
| `@Positive` / `@PositiveOrZero` | 正数/非负数 | 通过 |
| `@Negative` / `@NegativeOrZero` | 负数/非正数 | 通过 |
| `@Digits` | 整数与小数位数 | 通过 |
| `@Email` | CharSequence，Provider 决定精确语义 | 通过 |
| `@Pattern` | CharSequence，正则匹配 | 通过 |
| `@Past` / `@PastOrPresent` | 过去/不晚于当前的受支持时间类型 | 通过 |
| `@Future` / `@FutureOrPresent` | 未来/不早于当前 | 通过 |
| `@AssertTrue` / `@AssertFalse` | Boolean 或 boolean | 通过 |

`@NotNull` 允许空串及空白串；`@NotEmpty` 允许纯空白非空字符串；`@NotBlank` 不允许三种情况。数值类型建议用包装类型表示必填，以免 primitive 缺失后自动变成 0/false。金额用 BigDecimal，避免浮点误差。时间字符串使用严格解析而非标准 @Past 直接校验 String。

Hibernate 扩展如 `@Length`、`@Range`、`@URL`、`@UniqueElements`、`@UUID`（8.x）需要明确 Provider 依赖；标准能做的优先标准。

```java
@NotBlank(message = "Email must not be blank")
@Email(message = "Invalid email format")
private String email;

@NotNull(message = "Price must not be null")
@DecimalMin(value = "0.01", message = "Price must be at least 0.01")
@Digits(integer = 10, fraction = 2, message = "Invalid price precision")
private BigDecimal price;

@Size(max = 100, message = "Description must not exceed 100 characters")
private String description; // optional
```

## 4. Spring 入口与 CRUD 分组

`@Valid` 属于 Jakarta，触发默认组/级联；`@Validated` 属于 Spring，可选择校验组、作为类级 AOP 切点。二者不是完全等价。给 DTO 写注解不代表入口已经触发校验。

peach-cloud 当前 `com.peach.common.PeachGroup` 四组均不继承 Default。保持原契约，不擅自更改。如下是示意字段，角色名称修改是否必填按业务契约决定。

```java
@NotBlank(message = "Role id must not be blank", groups = PeachGroup.UpdateGroup.class)
private String roleId;

@NotBlank(message = "Role name must not be blank", groups = PeachGroup.InsertGroup.class)
@Size(max = 64, message = "Role name must not exceed 64 characters",
        groups = {PeachGroup.InsertGroup.class, PeachGroup.UpdateGroup.class})
private String roleName;
```

```java
@PostMapping("/add")
public Response add(@Validated(PeachGroup.InsertGroup.class) @RequestBody RoleDTO roleDTO) {
    roleService.add(roleDTO);
    return Response.success();
}

@PostMapping("/update")
public Response update(@Validated(PeachGroup.UpdateGroup.class) @RequestBody RoleDTO roleDTO) {
    roleService.update(roleDTO);
    return Response.success();
}
```

当前项目 Controller 常规 CRUD 要求类级 @Validated、@UserOperLog 等（上例省略）。QO 有约束时必须实际触发校验，分页继承 PeachEntity 不重复定义字段。GET 主键示例 `@RequestParam @NotBlank(message = "Role id must not be blank") String roleId`。非 CRUD 专用 DTO 按实际命令契约选择组。

如果某个约束没有 `groups`，它只在 Default 执行；显式同时执行 `@Validated({Default.class, PeachGroup.InsertGroup.class})` 仅在业务确实需要时使用，不依赖注解列表顺序。若 DTO 更新允许部分字段不传，不能机械复制新增必填规则。权限字段由服务端上下文决定，而不是仅靠请求参数格式正确。

## 5. 嵌套对象、容器及级联

```java
@NotNull(message = "Address must not be null")
@Valid
private AddressDTO address;

@NotEmpty(message = "Items must not be empty")
@Size(max = 100)
private List<@NotNull @Valid ItemDTO> items;

private List<@NotBlank String> userIds;
private Map<@NotBlank String, @NotNull @Valid ItemDTO> itemMap;
private Optional<@Email String> contactEmail;
```

`@Valid` 只负责级联，null 不会被它拒绝。集合本身、元素、元素内的字段是三种层次；集合限制与元素限制都应按需求声明。Map 可约束键和值；Optional.empty 的提取值通常为 null，具体以容器约束和规范为准。顶层 List 请求建议用 DTO 包装，避免 MVC 版本路径差异。典型嵌套路径 `items[0].name`，Starter 对 Map 任意用户键统一掩码 `[*]`。

## 6. 分组顺序、动态分组与转换

### 6.1 固定顺序 GroupSequence

```java
interface Required {}
interface Format {}
interface CrossFields {}

@GroupSequence({Required.class, Format.class, CrossFields.class})
interface SubmitSequence {}

@NotBlank(groups = Required.class)
@Email(groups = Format.class)
private String email;
```

Controller `@Validated(SubmitSequence.class)` 或 `validator.validate(dto, SubmitSequence.class)`；前组存在违规就停止后组。同一组内顺序不保证。GroupSequence 是分组短路，不是逐规则 Fail Fast。重定义类自身 Default 序列必须包含 Bean 类型，不直接包含 Default.class；局部 Default 重定义不自动传播给级联对象。

### 6.2 动态 GroupSequenceProvider（Hibernate 扩展）

```java
interface DeliveryGroup {}
interface PickupGroup {}

@GroupSequenceProvider(OrderGroupProvider.class)
class OrderDTO {
    @NotNull
    private DeliveryType deliveryType;
    @NotBlank(groups = DeliveryGroup.class)
    private String address;
    @NotBlank(groups = PickupGroup.class)
    private String pickupPoint;
    // getters
}

public class OrderGroupProvider implements DefaultGroupSequenceProvider<OrderDTO> {
    @Override
    public List<Class<?>> getValidationGroups(OrderDTO dto) {
        List<Class<?>> groups = new ArrayList<>();
        groups.add(OrderDTO.class);
        if (dto != null && DeliveryType.DELIVERY.equals(dto.getDeliveryType())) {
            groups.add(DeliveryGroup.class);
        }
        if (dto != null && DeliveryType.PICKUP.equals(dto.getDeliveryType())) {
            groups.add(PickupGroup.class);
        }
        return groups;
    }
}
```

此处 `DeliveryType` 为 DELIVERY/PICKUP 枚举，进口为 `org.hibernate.validator.group.GroupSequenceProvider` 与 `org.hibernate.validator.spi.group.DefaultGroupSequenceProvider`。调用默认组才触发动态 Default 序列；显式只验证 PeachGroup.InsertGroup 不会自动包含它。单纯两字段条件必填亦可使用类型安全类级约束，避免 Provider 依赖。

### 6.3 子对象分组转换

```java
@Valid
@ConvertGroup(from = PeachGroup.InsertGroup.class, to = Default.class)
private AddressDTO address;
```

适用于子对象只定义 Default 的情况。必须有 @Valid；转换不是递归链式转换。需要按具体父子组测试。

## 7. 自定义约束、组合及跨字段

### 7.1 自定义约束的标准结构

```java
@Documented
@Constraint(validatedBy = EnumValueValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface EnumValue {
    Class<? extends Enum<?>> enumClass();
    String message() default "Invalid enum value";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
```

```java
public class EnumValueValidator implements ConstraintValidator<EnumValue, String> {
    private Set<String> values;

    @Override
    public void initialize(EnumValue annotation) {
        values = Arrays.stream(annotation.enumClass().getEnumConstants())
                .map(Enum::name)
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || values.contains(value);
    }
}
```

`initialize` 一次建立规则配置；`isValid` 可能被并发调用。空值单独交由 @NotBlank；大小写与业务编码必须明确。如果 DTO 字段直接使用枚举类型，非法枚举一般在 Jackson 转换时失败，不需要重复字符串约束。完整源码已包含此约束。

### 7.2 组合注解

```java
@Documented
@Constraint(validatedBy = {})
@Pattern(regexp = "^1[3-9]\\d{9}$")
@ReportAsSingleViolation
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.ANNOTATION_TYPE, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface Mobile {
    String message() default "Invalid mobile number";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
```

`@ReportAsSingleViolation` 把内部约束报告为外层约束错误；组合注解组由外层决定。手机号格式与必填分离。需要开放内部注解属性时，如 `@OverridesAttribute(constraint = Size.class, name = "max") int max() default 64;`（见 BusinessCode 源码）。跨服务共享的规则应先确认语义、空值行为、消息、类型与分组一致。不可擅自把现有仅限长度的字段收紧成新正则。

### 7.3 类级约束：密码确认与时间范围

简单只读派生判断可用 `@AssertTrue` 标注 JavaBean getter，避免被 Jackson 当输出属性（可结合 `@JsonIgnore`），但字段路径可能是派生属性。更复杂的逻辑采用类型安全类级约束：

```java
@Documented
@Constraint(validatedBy = TimeRangeValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidTimeRange {
    String message() default "End time must not be earlier than start time";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}

@ValidTimeRange
class TimeRangeDTO {
    @NotNull
    private LocalDateTime startTime;
    @NotNull
    private LocalDateTime endTime;
    // getters
}

public class TimeRangeValidator implements ConstraintValidator<ValidTimeRange, TimeRangeDTO> {
    @Override
    public boolean isValid(TimeRangeDTO dto, ConstraintValidatorContext ctx) {
        if (dto == null || dto.getStartTime() == null || dto.getEndTime() == null) {
            return true;
        }
        if (!dto.getStartTime().isAfter(dto.getEndTime())) {
            return true;
        }
        ctx.disableDefaultConstraintViolation();
        ctx.buildConstraintViolationWithTemplate(ctx.getDefaultConstraintMessageTemplate())
                .addPropertyNode("endTime").addConstraintViolation();
        return false;
    }
}
```

peach-cloud 使用字符串时间时，先通过 `@ValidDateTime` 检查格式；类级约束严格解析两个值，或用 GroupSequence 让格式先于比较。若不分组，类级校验器必须对非法格式安全处理，不能假定字段约束一定先执行。建议使用 `uuuu/MM/dd` 或 `uuuu/MM/dd HH:mm:ss` + `ResolverStyle.STRICT`，避免 YYYY（周基准年）/DD（年内日）混淆；时间无时区时业务需要另行定义时区语义。

### 7.4 跨方法参数

```java
@Documented
@Constraint(validatedBy = DateRangeParametersValidator.class)
@Target({ElementType.METHOD, ElementType.CONSTRUCTOR, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidDateRange {
    String message() default "Invalid date range";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}

@SupportedValidationTarget(ValidationTarget.PARAMETERS)
public class DateRangeParametersValidator implements ConstraintValidator<ValidDateRange, Object[]> {
    @Override
    public boolean isValid(Object[] values, ConstraintValidatorContext context) {
        if (values.length != 2 || (values[0] != null && !(values[0] instanceof LocalDateTime))
                || (values[1] != null && !(values[1] instanceof LocalDateTime))) {
            throw new IllegalArgumentException("Invalid constraint declaration");
        }
        if (values[0] == null || values[1] == null) {
            return true;
        }
        return !((LocalDateTime) values[0]).isAfter((LocalDateTime) values[1]);
    }
}
```

`SupportedValidationTarget`/`ValidationTarget` 位于 `jakarta.validation.constraintvalidation`。应用于 `@ValidDateRange public void query(@NotNull LocalDateTime from, @NotNull LocalDateTime to)`；需方法级校验入口真正生效。若校验器同时支持通用约束及跨参数，需要按规范提供 `validationAppliesTo`；本例仅跨参数，无需该属性。

## 8. 方法级与编程式校验

```java
@Service
@Validated
public class UserService {
    public void delete(@NotBlank String userId) { /* business */ }
    @NotNull
    @Valid
    public UserVO get(@NotBlank String userId) { /* return value */ }
}
```

Bean 必须由 Spring 管理，通过代理从外部调用。JDK 代理与 CGLIB 的限制不同；同类 `this.delete()`、private、CGLIB final、手动 new 等无法保证拦截。接口方法的入参约束应声明在契约接口，实现类不得强化父方法前置条件；返回值约束可以按标准规则强化。返回值校验发生在执行之后，不代表事务/外部副作用能回滚。

编程式注入 `jakarta.validation.Validator`：

```java
Set<ConstraintViolation<UserDTO>> violations = validator.validate(dto, PeachGroup.InsertGroup.class);
Set<ConstraintViolation<UserDTO>> emailErrors = validator.validateProperty(dto, "email");
Set<ConstraintViolation<UserDTO>> candidateErrors = validator.validateValue(UserDTO.class, "email", "bad");
BeanDescriptor descriptor = validator.getConstraintsForClass(UserDTO.class);
ExecutableValidator methods = validator.forExecutables();
```

`validateProperty`/`validateValue` 不级联，不执行整个对象的类级约束；`validate(null)` 标准 API 抛 IllegalArgumentException，Peach 执行器对空对象给出 OBJECT_REQUIRED 参数结果。不要随意使用 `Validation.buildDefaultValidatorFactory()` 作为业务工具；它绕开 Spring 工厂配置并增加创建成本。独立测试或非 Spring 环境使用时需关闭工厂。

## 9. Fail Fast、规则链与批量导入

Hibernate 8 的 `HibernateValidatorContext.failFast(true)` 真实短路，但首个违规字段不保证顺序；可结合 `@GroupSequence` 控制分组顺序。Boot 支持 `ValidationConfigurationCustomizer`，但 peach-cloud 不建议全局改变 UI 错误收集行为。

```java
HibernateValidatorFactory hv = factory.unwrap(HibernateValidatorFactory.class);
Validator fast = hv.usingContext().failFast(true).getValidator();
Validator all = hv.usingContext().failFast(false).getValidator();
```

应用级复用，不关闭 Spring 所拥有的 factory。Peach 提供两层控制：

```java
ValidationPlan<OrderDTO> plan = ValidationPlan.<OrderDTO>builder("order.submit")
    .stage("input", stage -> stage.bean("dto", Function.identity(), BeanValidationMode.COLLECT_ALL))
    .stage("business", stage -> stage
        .rule("inventory", orderRules::checkInventory)
        .ruleWhen("coupon", dto -> dto.getCouponCode() != null, orderRules::checkCoupon))
    .build();
validationExecutor.requireValid(plan, orderDTO, ValidationMode.FAIL_FAST);
```

示意 `orderRules` 为已有领域服务、两个业务规则均只读且独立。链模式 FAIL_FAST 停止第一个失败步骤，保留该步骤全部返回错误；COLLECT_ALL 继续同一阶段独立规则。失败阶段绝不进入下一阶段。即便库存预检通过，仍需数据库原子扣减/锁。示意链不是仓库里的现成 Starter。

批量导入：

```java
BatchValidationResult result = validationExecutor.validateBatch(rows,
        BeanValidationMode.COLLECT_ALL, 500, PeachGroup.InsertGroup.class);
if (!result.isValid()) {
    // 使用零基 index + 2 映射到含首行表头的 Excel 行号；返回安全的错误摘要。
    // 根据 truncated 提示还有未保留的错误；禁止继续入库。
}
```

收集上限只限制保留的错误详情，不限制处理行数或单行 Provider 的内部错误分配。上游需要文件大小/行数/集合长度限制。数据库存在性/重复检查批量查询，不在每行 ConstraintValidator 查库；事务写入前最终确认业务规则。

## 10. 进阶扩展

### 10.1 Spring 配置属性

```java
@Validated
@ConfigurationProperties(prefix = "peach.example", ignoreUnknownFields = false)
public class ExampleProperties {
    @Min(1)
    @Max(1000)
    private int permits = 100;
    @NotNull
    @Valid
    private NestedProperties nested = new NestedProperties();
    // getter/setter
}
```

通过 `@EnableConfigurationProperties` 注册，启动绑定不合法时失败。配置热刷新（例如 Nacos）需独立验证刷新机制、非法配置回退；不能将启动校验当成运行时更新保障。

### 10.2 消息插值、国际化

`@Size(min=4,max=32,message="Length must be between {min} and {max}")` 通过参数插值。`message="{validation.user.name.required}"` 可由应用 MessageSource（如 messages.properties、messages_zh_CN.properties）解析；独立 Jakarta Provider 也支持 ValidationMessages.properties。Peach 当前规范使用英文消息，业务码与显示消息分离。禁止 `${validatedValue}` 或将用户输入拼进 EL/模板、日志。

### 10.3 元数据 API

```java
BeanDescriptor type = validator.getConstraintsForClass(UserDTO.class);
for (PropertyDescriptor property : type.getConstrainedProperties()) {
    for (ConstraintDescriptor<?> descriptor : property.getConstraintDescriptors()) {
        String annotation = descriptor.getAnnotation().annotationType().getName();
        Map<String, Object> attributes = descriptor.getAttributes();
        // 按白名单映射到自己的安全 schema，不直接暴露全部 attributes。
    }
}
```

可用于代码生成、动态表单、工具输入契约。Starter `describe(UserDTO.class)` 仅提供属性、级联/容器标志、约束类名、分组、已知安全数值属性和 backendOnly 标志；不自动导出完整 Schema。类级规则、动态组、条件及自定义约束仍以后端为准。

### 10.4 XML 与程序化声明（Hibernate 扩展）

Bean Validation 支持 `META-INF/validation.xml` 与约束映射 XML。Hibernate 提供 Fluent API，可在 `ValidationConfigurationCustomizer` 中做静态程序化配置：

```java
@Bean
ValidationConfigurationCustomizer mappingCustomizer() {
    return configuration -> {
        if (configuration instanceof HibernateValidatorConfiguration hv) {
            ConstraintMapping mapping = hv.createConstraintMapping();
            mapping.type(ExternalDTO.class).field("name")
                    .constraint(new NotBlankDef()).constraint(new SizeDef().max(64));
            hv.addMapping(mapping);
        }
    };
}
```

`HibernateValidatorConfiguration`、`ConstraintMapping`（`org.hibernate.validator.cfg`）、`NotBlankDef`/`SizeDef`（`org.hibernate.validator.cfg.defs`）。需结合当前 Provider 配置；工厂构建后元数据缓存，不可当作动态规则热更新引擎。对用户运行时定义 JSON 结构选 JSON Schema；机构级动态规则应独立安全治理。

### 10.5 其他扩展点

`ConstraintValidatorFactory` 负责校验器创建/释放；Spring 已完成注入适配。`ValueExtractor` 为自定义容器提取元素，需在类型/索引/unwrap 策略上与规范一致。`ClockProvider` 便于时间约束确定性测试。`TraversableResolver` 控制对象图可访问及级联属性。`ParameterNameProvider` 可提供方法参数名（仓库编译启用 parameters）。这些属于工厂级基础设施，非普通业务必须自定义；避免影响所有校验调用。

## 11. 异常、安全与一致性

| 异常/情况 | 来源 | 边界 |
|---|---|---|
| MethodArgumentNotValidException | MVC 对象绑定 | 参数错误 |
| HandlerMethodValidationException | MVC 原生方法校验 | 入参通常 400，返回值通常 500 |
| ConstraintViolationException | AOP/主动抛出 | 按来源区分输入与内部契约 |
| MethodValidationException | AOP 适配结果 | 按来源区分 |
| HttpMessageNotReadableException / TypeMismatch | 反序列化/转换 | 请求格式错误 |
| UnexpectedTypeException / ConstraintDeclarationException | 规则或类型声明错误 | 系统错误，不伪装成 400 |

Spring 默认 HTTP 状态与 peach-cloud `Response.code` 是两种概念；现有 `StatusEnum.PARAM_ERROR` 是字符串 `420`，`BUSINESS_FAIL_CODE` 为 `400`，不代表 HTTP 协议状态。不要新增无条件全局 Advice。业务中已有 BusinessException 继续使用，系统异常传播。对外响应不完整序列化 ConstraintViolation（含 rootBean、invalidValue 等）。定制模板必须安全；Map 键、字段值、日志不泄漏敏感内容。

校验五层：协议绑定 → 参数约束 → 对象语义 → 业务状态/权限 → 事务/唯一索引/原子写入。数据库查询式“唯一性 Validator”不能防止并发竞争；权限与机构范围不应被可选规则跳过。校验链不是事务、幂等或权限组件。

## 12. 性能与替代方案

| 方案 | 机制 | 性能潜力 | 选型边界 |
|---|---|---|---|
| Hibernate Validator | 运行期约束元数据与缓存 | 通用开销，成熟优化 | Spring Boot、完整标准生态，首选 |
| Apache BVal | Jakarta Validation Provider | 需同语义实测 | 标准兼容替代；HV 特有 API 需迁移 |
| YAVI | 函数式、类型安全规则组合 | 减少部分反射/调度 | 高频固定对象或函数式校验；需适配 Spring |
| Spring Validator | supports/validate/Errors | 取决于手写逻辑 | 特殊对象与绑定集成，分组等需自建 |
| Micronaut Validation | 编译期 Bean 元数据 | 启动/反射成本优势潜力 | 独立生态，不为参数校验迁移整框架 |
| JSON Schema | Schema 驱动 JSON | 受 schema、缓存和深度影响 | 动态结构、跨语言、Agent Tool/MCP |
| 手写 / APT 生成 | 直接 Java / 编译生成 | 简单固定条件可有最低框架开销 | 完整分组、级联、扩展、消息成本高 |

不存在对全部场景有效的性能排名。比较必须在相同 JDK、相同数据和约束、相同失败模式、相同错误结果语义下进行；首次初始化与稳定运行分开，测 throughput、p50/p99、alloc/op、并发与 GC。简单固定规则手写/生成代码有低开销潜力，不等于完整功能相同的系统一定更快。优化优先：复用工厂、预编译正则、枚举缓存、限制对象图、正确短路、批量 DB 查询、避免 Controller/Service 无条件重复验证。不要把反射开销当成所有微服务瓶颈。Peach V1.0 不重写 Provider，不引入 APT。

## 13. 测试、排障与源码路线

独立 JUnit：用 try-with-resources 创建测试专用 Factory；验证空值、格式、分组、级联、消息、边界、并发。Spring 集成测试验证注入校验器、MVC/AOP 实际调用路径、配置与异常响应。Fail Fast 用计数器证明后续约束未执行，不能只断言一条错误。参阅 autoconfigure 模块真实测试。

| 问题 | 排查 |
|---|---|
| DTO 注解无效 | 是否有实际触发入口、正确分组、javax/jakarta 混用 |
| 子对象未验证 | 是否声明 @Valid、容器元素、正确的组转换 |
| 默认约束遗漏 | PeachGroup 没继承 Default |
| Service 方法无校验 | @Validated、Spring 代理、self-invocation |
| IllegalArgument/UnexpectedType | 参数/约束支持类型、Provider 及声明 |
| 只返回第一条 | 全局配置、Bean 与链的模式、GroupSequence 阶段 |
| 合法值提示错误 | null 策略、正则、枚举业务码、日期解析 |
| 校验通过却重复写入 | 并发一致性、数据库唯一索引、事务 |

源码路线：Jakarta `Validator/ConstraintValidator/ConstraintViolation` → Spring Boot `ValidationAutoConfiguration/ValidationConfigurationCustomizer` → Spring `LocalValidatorFactoryBean/SpringValidatorAdapter/MethodValidationInterceptor` → Hibernate `ValidatorImpl/BeanMetaDataManagerImpl/ConstraintTree/ConstraintValidatorManagerImpl/ValueExtractorManager`。内部类只用于学习。

### 参考资料

- [Jakarta Bean Validation 3.0 规范](https://jakarta.ee/specifications/bean-validation/3.0/jakarta-bean-validation-spec-3.0.html)
- [Hibernate Validator 8 官方文档](https://docs.hibernate.org/validator/8.0/reference/en-US/html_single/)
- [HibernateValidatorContext API](https://docs.hibernate.org/validator/8.0/api/org/hibernate/validator/HibernateValidatorContext.html)
- [Spring Boot 3.5 Validation](https://docs.spring.io/spring-boot/3.5/reference/io/validation.html)
- [Spring MVC 方法校验](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-validation.html)
- [Boot 3.5.4 Validation Starter POM](https://central.sonatype.com/artifact/org.springframework.boot/spring-boot-starter-validation/3.5.4)
- [Apache BVal](https://bval.apache.org/)、[YAVI](https://github.com/making/yavi)、[Micronaut Validation](https://micronaut-projects.github.io/micronaut-validation/latest/guide/)、[JSON Schema Validator](https://github.com/networknt/json-schema-validator)、[JMH](https://github.com/openjdk/jmh)
