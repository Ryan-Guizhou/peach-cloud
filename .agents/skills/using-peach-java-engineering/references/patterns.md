# Java 工程使用样例

## CRUD 请求体与 Service 调用

以下方法依据 RoleController.add 改写，补齐接口说明与操作审计，并把历史完整 DTO 审计表达式改为固定安全文案。所在 Controller 类沿用目标模块装配规范，roleService 由构造器注入，RoleDTO 为现有模块模型。

```java
/**
 * 新增角色。
 *
 * @param input 角色命令
 * @return 操作结果
 */
@PostMapping("/add")
@Operation(summary = "新增角色")
@UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE,
        optType = UserLogEnum.OptType.INSERT, optLevel = UserLogEnum.LogLevel.INFO,
        optContent = "'Create role'")
public Response add(@Validated(PeachGroup.InsertGroup.class) @RequestBody RoleDTO input) {
    roleService.add(input);
    return Response.success();
}
```

Response 来自 com.peach.common.response，PeachGroup 来自 com.peach.common，Validated 为 Spring Validation 注解，PostMapping/RequestBody 为 Spring Web 注解。Operation 来自 io.swagger.v3.oas.annotations，UserOperLog 来自 com.peach.log.annoation，UserLogEnum 来自 com.peach.log.enums。USERSERVICE 沿用当前角色模块已有枚举，不据此推导其他模块编码。审计文案不包含完整 DTO、密码或凭证。DTO 字段分组与入口同时核对，具体写法见 [Validation 样例](../../using-peach-validation/references/patterns.md)。

## 增加查询条件

1. 在实际 QO 增加输入字段，分页继续来自 PeachEntity。
2. 联动 Service、DAO 与 XML 的参数映射，输出字段对应 DO/VO。
3. 保留已有租户/机构与删除标志范围，筛选条件使用真实字段和查询语义。
4. 通过现有 Response 契约返回，调用方结构保持兼容。

## 场景与规则

| 改动 | 按需资料 |
| --- | --- |
| DTO 字段 | model/swagger 与 Validation Skill 的分组、级联和入口 |
| 新写流程 | service、事务代理和相关副作用调用 |
| 公共签名 | 调用方、参数模型、DAO/XML 及兼容性 |
| 缓存、邮件或消息接入 | 对应领域的使用样例和结果处理 |
| 文案/格式 | 目标职责的规则条目与实际代码 |

## 基础能力接入导航

| 业务动作 | 当前源码示例与容易误用的边界 |
| --- | --- |
| 初始化 / 预热 | [initialize README](../../../../peach-component/peach-initialize/README.md) 覆盖四阶段；executeOrder 仅排序同阶段 Handler，启动逻辑必须有界且考虑多实例重复 |
| 业务编码 | [code README](../../../../peach-component/peach-code/README.md) 使用真实 JDBC；先准备租户/类型规则及永久账本，Redis 可选，数据库失败不能回退内存 |
| 验证码 | [captcha README](../../../../peach-component/peach-captcha/README.md) 覆盖生成、错误、过期、缺少 token 和业务二次验证；先检查 Response 再执行受保护动作 |
| Mongo 文档 | [mongo README](../../../../peach-middleware/peach-mongo/README.md) 通过 IMongoService 展示读写、更新、分页、计数和删除；真实业务提供查询隔离，事务要求支持的拓扑 |

MyBatis、OpenFeign、Observability、Sa-Token 不再单设 quickstart。接入看各 family README 与目标业务模块直接调用方；装配或内部契约测试归实现模块，Starter 集成夹具不是业务模板。profile 与 Nacos `peach-quickstart.yml` 见仓库根 README。运行示例不使用测试夹具替代真实服务。
