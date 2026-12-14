# Java 工程使用样例

## 角色新增与更新

以下示例放在角色 Controller 中，沿用现有 `/add`、`/update` 和 `Response` 契约。构造器注入 `IRoleService`，请求类型为 `com.peach.auth.dto.RoleDTO`。审计采用固定操作文案。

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

/**
 * 更新角色。
 *
 * @param input 角色更新命令
 * @return 操作结果
 */
@PostMapping("/update")
@Operation(summary = "更新角色")
@UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE,
        optType = UserLogEnum.OptType.UPDATE, optLevel = UserLogEnum.LogLevel.INFO,
        optContent = "'Update role'")
public Response update(@Validated(PeachGroup.UpdateGroup.class) @RequestBody RoleDTO input) {
    roleService.update(input);
    return Response.success();
}
```

Response 来自 com.peach.common.response，PeachGroup 来自 com.peach.common，Validated 为 Spring Validation 注解，PostMapping/RequestBody 为 Spring Web 注解。Operation 来自 io.swagger.v3.oas.annotations，UserOperLog 来自 com.peach.log.annoation，UserLogEnum 来自 com.peach.log.enums。USERSERVICE 是角色模块已有枚举。DTO 的角色名称在 InsertGroup 必填，在 InsertGroup 与 UpdateGroup 都限制长度。角色 ID 在 UpdateGroup 必填。

Service 新增时由 `AdminScope.actor()` 提供机构和操作者，由服务端生成角色 ID 与编码。以下为更新方法体的关键片段，位于通过 Spring 代理调用的公开事务方法。当前角色更新还包含角色编码及角色属性的业务校验，这些判断随业务保留。

```java
var actor = AdminScope.actor();
var current = workspaceDao.lockRole(input.getRoleId(), actor);
ThrowUtil.throwIf(current == null,
        () -> new BusinessException("Role does not exist or is not accessible"));

RoleDO change = new RoleDO();
BeanUtils.copyProperties(input, change);
change.setOrgId(current.getOrgId());
change.setRoleCode(current.getRoleCode());
change.setIsDelete(PubCommonConst.LOGIC_FLASE);
change.setSkipUrl(current.getSkipUrl());
change.fillModifyTime(actor.getUserId());
roleDao.updateById(change);
```

`workspaceDao` 和 `roleDao` 是角色服务已有 DAO 字段。`AdminScope` 提供可信范围，`lockRole` 在事务内查询当前操作者能维护的未删除角色。复制 DTO 后显式恢复服务端控制的字段。对新命令优先让 DTO 仅暴露可写字段。不可访问时让业务异常交给项目统一处理，Controller 的成功响应只在 Service 正常返回后生成。

## 增加查询条件

1. 在实际 QO 增加输入字段，分页继续来自 PeachEntity。
2. 联动 Service、DAO 与 XML 的参数映射，输出字段对应 DO/VO。
3. 保留已有机构与删除标志范围，筛选条件使用真实字段和查询语义。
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
| 业务编码 | [code README](../../../../peach-component/peach-code/README.md) 使用真实 JDBC；先准备类型规则及永久账本，Redis 可选，数据库失败不能回退内存 |
| 验证码 | [captcha README](../../../../peach-component/peach-captcha/README.md) 覆盖生成、错误、过期、缺少 token 和业务二次验证；先检查 Response 再执行受保护动作 |
| Mongo 文档 | [mongo README](../../../../peach-middleware/peach-mongo/README.md) 通过 IMongoService 展示读写、更新、分页、计数和删除；真实业务提供查询隔离，事务要求支持的拓扑 |

MyBatis、OpenFeign、Observability、Sa-Token 不再单设 quickstart。接入看各 family README 与目标业务模块直接调用方；装配或内部契约测试归实现模块，Starter 集成夹具不是业务模板。profile 与 Nacos `peach-quickstart.yml` 见仓库根 README。运行示例不使用测试夹具替代真实服务。
