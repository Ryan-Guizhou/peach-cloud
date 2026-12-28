# Peach Cloud 代码整改清单

原始清单以工作区验收表为准，基于 `8f6457b5` 及其未提交变更。共 986 个文件，2,824 项错误级命中，760 项人工复核。编号与原始行号固定，避免修改后重复计数。表中标记说明当前处置进度，人工复核项仅在有判断依据后关闭。

本轮保持密码存储契约，检查规则、忽略项和历史基线不变。所有改动留在工作区。

## 批次索引

| 批次 | 规则 | 整改目标 | 原错误 | 原复核 | 已改 | 保留错误 | 保留复核 |
| --- | --- | --- | ---: | ---: | ---: | ---: | ---: |
| 01 | [`security.key-source`](#batch-1) | 检查配置来源和部署替换 | 0 | 4 | 0 | 0 | 4 |
| 02 | [`model.qo`](#batch-2) | 复核查询条件与分页继承 | 30 | 0 | 1 | 29 | 0 |
| 03 | [`java.serial-version`](#batch-3) | 核对序列化兼容性 | 24 | 0 | 18 | 6 | 0 |
| 04 | [`dao.logical-delete`](#batch-4) | 核对删除语义、表结构及调用范围 | 18 | 30 | 33 | 9 | 6 |
| 05 | [`dao.peach-dao`](#batch-5) | 核对 DAO 映射与对外响应 | 0 | 33 | 13 | 0 | 20 |
| 06 | [`mybatis.fragments`](#batch-6) | 核对 SQL 片段用途及引用 | 0 | 27 | 25 | 0 | 2 |
| 07 | [`mybatis.column-grid`](#batch-7) | 对齐四列 SQL 布局 | 43 | 0 | 43 | 0 | 0 |
| 08 | [`mybatis.update-empty-string`](#batch-8) | 区分空串和未赋值的写入行为 | 21 | 0 | 21 | 0 | 0 |
| 09 | [`javadoc.type-header`](#batch-9) | 补齐类型说明与历史元数据 | 602 | 0 | 602 | 0 | 0 |
| 10 | [`javadoc.constant`](#batch-10) | 说明常量作用或将字段解释移至 Schema | 360 | 0 | 360 | 0 | 0 |
| 11 | [`javadoc.interface-method`](#batch-11) | 明确接口参数、结果与失败契约 | 165 | 0 | 165 | 0 | 0 |
| 12 | [`javadoc.local-method`](#batch-12) | 补充方法契约，复核短方法注释 | 1561 | 584 | 1643 | 0 | 502 |
| 13 | [`quality.method-extraction`](#batch-13) | 检查短方法职责、引用和生命周期 | 0 | 82 | 7 | 0 | 75 |

## 处理说明

按原清单的 986 个文件逐项对照，错误级命中减少 2,780 项，复核提示减少 151 项。仍有 44 项错误级提示与 609 项复核提示。下表中的“已改”表示原提示已消除，“保留提示”表示已复核且当前工具仍报告，部分保留项同时调整了实现。

### 兼容性与验证范围

- 29 个分页查询通过 PageQuery 间接继承 PeachEntity，其中 27 个沿用既有继承链，SchedulerJobQO 和 SchedulerExecutionQO 也改用共享校验。其余 9 个物理删除命中来自无删除标记的操作日志、授权日志与存储实例表，6 个已发布的序列化版本号维持不变。
- 人工复核仍列出 502 个短方法说明、75 个私有方法、20 个持久化查询、6 个按状态处理的查询或更新、2 个专用映射与 4 个部署占位符。
- 文件服务删除和恢复依据状态更新行数调整引用，修正 5 处修改人绑定。默认文件列表限定有效行，回收站显式指定删除标记。补齐 SQL 片段本身不代表已新增批量更新入口。
- 创建时间只有日期的保留日期并以 00:00 表示未知时分。缺失时间优先参考历史标签或文件加入时间，无记录时使用补录时间。
- 已按原规则对照原清单、解析改动 XML 并检查工作区差异。未进行全仓门禁、编译、单元测试或数据库联调。建议重点回归文件删除和恢复并发、空串清空、授权查询映射及分页校验。

每条记录列出原始行号、规则说明和结论。文件链接相对于本清单。一个声明可能对应多条规则。保留项在后续检查中可能继续出现，不能据此判定已经消除所有命中。

<a id="batch-1"></a>
## 01 检查配置来源和部署替换

规则 `security.key-source`


### [deploy-pipline/init/nacos/config/peach-datasource.yml](deploy-pipline/init/nacos/config/peach-datasource.yml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0001 | 10 | 复核 | `Literal sensitive configuration requires review; value omitted` | 保留提示，环境占位符，未发现字面凭证，发布时须替换 |

### [deploy-pipline/init/nacos/config/peach-redis.yml](deploy-pipline/init/nacos/config/peach-redis.yml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0002 | 5 | 复核 | `Literal sensitive configuration requires review; value omitted` | 保留提示，环境占位符，未发现字面凭证，发布时须替换 |

### [deploy/nacos/config/peach-datasource.yml](deploy/nacos/config/peach-datasource.yml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0003 | 10 | 复核 | `Literal sensitive configuration requires review; value omitted` | 保留提示，环境占位符，未发现字面凭证，发布时须替换 |

### [deploy/nacos/config/peach-redis.yml](deploy/nacos/config/peach-redis.yml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0004 | 5 | 复核 | `Literal sensitive configuration requires review; value omitted` | 保留提示，环境占位符，未发现字面凭证，发布时须替换 |
<a id="batch-2"></a>
## 02 复核查询条件与分页继承

规则 `model.qo`


### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/AuthFunctionQO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/AuthFunctionQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0020 | 22 | 错误 | `AuthFunctionQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/AuthLogQO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/AuthLogQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0021 | 22 | 错误 | `AuthLogQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/AuthPartyQO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/AuthPartyQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0022 | 22 | 错误 | `AuthPartyQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/AuthResourceQO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/AuthResourceQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0023 | 22 | 错误 | `AuthResourceQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/FunctionQO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/FunctionQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0024 | 22 | 错误 | `FunctionQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/MenuQO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/MenuQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0025 | 23 | 错误 | `MenuQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/OrganizationQO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/OrganizationQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0026 | 23 | 错误 | `OrganizationQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/ResourceQO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/ResourceQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0027 | 23 | 错误 | `ResourceQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/RoleQO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/RoleQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0028 | 23 | 错误 | `RoleQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/RouterQO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/RouterQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0029 | 22 | 错误 | `RouterQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/UserQO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/qo/UserQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0030 | 23 | 错误 | `UserQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/qo/UserOperLogQO.java](peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/qo/UserOperLogQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0053 | 24 | 错误 | `UserOperLogQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/qo/CloudStorageInstanceQO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/qo/CloudStorageInstanceQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1439 | 23 | 错误 | `CloudStorageInstanceQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/qo/FileQueryQO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/qo/FileQueryQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1441 | 25 | 错误 | `FileQueryQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-message/peach-message-entity/src/main/java/com/peach/message/qo/SiteMessageQO.java](peach-message/peach-message-entity/src/main/java/com/peach/message/qo/SiteMessageQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2067 | 23 | 错误 | `SiteMessageQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/qo/SchedulerExecutionQO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/qo/SchedulerExecutionQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3279 | 22 | 错误 | `SchedulerExecutionQO QO must extend PeachEntity` | 保留提示，复用 PageQuery 的分页默认值及约束，偏移量使用继承的访问器 |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/qo/SchedulerHandlerQO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/qo/SchedulerHandlerQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3282 | 16 | 错误 | `SchedulerHandlerQO QO must extend PeachEntity` | 已改，处理器查询继承 PeachEntity，未增加分页校验 |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/qo/SchedulerJobQO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/qo/SchedulerJobQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3286 | 21 | 错误 | `SchedulerJobQO QO must extend PeachEntity` | 保留提示，复用 PageQuery 的分页默认值及约束，偏移量使用继承的访问器 |

### [peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/DictItemQO.java](peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/DictItemQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3505 | 22 | 错误 | `DictItemQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/DictTypeQO.java](peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/DictTypeQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3506 | 22 | 错误 | `DictTypeQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/IpWhitelistQO.java](peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/IpWhitelistQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3507 | 22 | 错误 | `IpWhitelistQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/LanguageQO.java](peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/LanguageQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3508 | 22 | 错误 | `LanguageQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/MulitMessageQO.java](peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/MulitMessageQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3509 | 23 | 错误 | `MulitMessageQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/NoticePublicationQO.java](peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/NoticePublicationQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3510 | 17 | 错误 | `NoticePublicationQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/NoticeQO.java](peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/NoticeQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3511 | 22 | 错误 | `NoticeQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/NoticeReadRecordQO.java](peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/NoticeReadRecordQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3512 | 22 | 错误 | `NoticeReadRecordQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/QuickCodeQO.java](peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/QuickCodeQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3513 | 18 | 错误 | `QuickCodeQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/SiteMessageQO.java](peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/SiteMessageQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3515 | 23 | 错误 | `SiteMessageQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/ValueSetItemQO.java](peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/ValueSetItemQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3516 | 22 | 错误 | `ValueSetItemQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |

### [peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/ValueSetQO.java](peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/ValueSetQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3517 | 22 | 错误 | `ValueSetQO QO must extend PeachEntity` | 保留提示，通过 PageQuery 继承 PeachEntity，保留页码下限和每页 1 至 100 条校验 |
<a id="batch-3"></a>
## 03 核对序列化兼容性

规则 `java.serial-version`


### [peach-monitor/peach-monitor-entity/src/main/java/com/peach/monitor/entity/UserDTO.java](peach-monitor/peach-monitor-entity/src/main/java/com/peach/monitor/entity/UserDTO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3208 | 20 | 错误 | `UserDTO serialVersionUID requires @Serial static final long and a nontrivial value` | 保留提示，保留已发布的 1L，避免历史对象反序列化失败 |

### [peach-monitor/peach-monitor-entity/src/main/java/com/peach/monitor/entity/monitor/MonitorSnapshotDTO.java](peach-monitor/peach-monitor-entity/src/main/java/com/peach/monitor/entity/monitor/MonitorSnapshotDTO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3209 | 22 | 错误 | `MonitorSnapshotDTO serialVersionUID requires @Serial static final long and a nontrivial value` | 保留提示，保留已发布的 1L，避免历史对象反序列化失败 |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/dto/ExecutionClaimDTO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/dto/ExecutionClaimDTO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3261 | 18 | 错误 | `ExecutionClaimDTO model is missing Serializable` | 已改，显式实现 Serializable |
| PC-3262 | 18 | 错误 | `ExecutionClaimDTO is missing its own serialVersionUID` | 已改，声明独立的 @Serial 版本号 |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/dto/HandlerRegistrationDTO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/dto/HandlerRegistrationDTO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3264 | 25 | 错误 | `HandlerRegistrationDTO model is missing Serializable` | 已改，显式实现 Serializable |
| PC-3265 | 25 | 错误 | `HandlerRegistrationDTO is missing its own serialVersionUID` | 已改，声明独立的 @Serial 版本号 |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/dto/SchedulerJobSaveDTO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/dto/SchedulerJobSaveDTO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3267 | 23 | 错误 | `SchedulerJobSaveDTO model is missing Serializable` | 已改，显式实现 Serializable |
| PC-3268 | 23 | 错误 | `SchedulerJobSaveDTO is missing its own serialVersionUID` | 已改，声明独立的 @Serial 版本号 |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/entity/SchedulerExecutionAttemptDO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/entity/SchedulerExecutionAttemptDO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3269 | 20 | 错误 | `SchedulerExecutionAttemptDO serialVersionUID requires @Serial static final long and a nontrivial value` | 保留提示，保留已发布的 1L，避免历史对象反序列化失败 |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/entity/SchedulerJobVersionDO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/entity/SchedulerJobVersionDO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3273 | 20 | 错误 | `SchedulerJobVersionDO serialVersionUID requires @Serial static final long and a nontrivial value` | 保留提示，保留已发布的 1L，避免历史对象反序列化失败 |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/entity/SchedulerOperationLogDO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/entity/SchedulerOperationLogDO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3274 | 20 | 错误 | `SchedulerOperationLogDO serialVersionUID requires @Serial static final long and a nontrivial value` | 保留提示，保留已发布的 1L，避免历史对象反序列化失败 |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/entity/SchedulerStateLogDO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/entity/SchedulerStateLogDO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3275 | 20 | 错误 | `SchedulerStateLogDO serialVersionUID requires @Serial static final long and a nontrivial value` | 保留提示，保留已发布的 1L，避免历史对象反序列化失败 |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/qo/SchedulerExecutionQO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/qo/SchedulerExecutionQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3280 | 22 | 错误 | `SchedulerExecutionQO model is missing Serializable` | 已改，显式实现 Serializable |
| PC-3281 | 22 | 错误 | `SchedulerExecutionQO is missing its own serialVersionUID` | 已改，声明独立的 @Serial 版本号 |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/qo/SchedulerHandlerQO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/qo/SchedulerHandlerQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3283 | 16 | 错误 | `SchedulerHandlerQO model is missing Serializable` | 已改，显式实现 Serializable |
| PC-3284 | 16 | 错误 | `SchedulerHandlerQO is missing its own serialVersionUID` | 已改，声明独立的 @Serial 版本号 |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/qo/SchedulerJobQO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/qo/SchedulerJobQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3287 | 21 | 错误 | `SchedulerJobQO model is missing Serializable` | 已改，显式实现 Serializable |
| PC-3288 | 21 | 错误 | `SchedulerJobQO is missing its own serialVersionUID` | 已改，声明独立的 @Serial 版本号 |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/vo/SchedulerExecutionVO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/vo/SchedulerExecutionVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3290 | 19 | 错误 | `SchedulerExecutionVO model is missing Serializable` | 已改，显式实现 Serializable |
| PC-3291 | 19 | 错误 | `SchedulerExecutionVO is missing its own serialVersionUID` | 已改，声明独立的 @Serial 版本号 |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/vo/SchedulerHandlerVO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/vo/SchedulerHandlerVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3292 | 18 | 错误 | `SchedulerHandlerVO model is missing Serializable` | 已改，显式实现 Serializable |
| PC-3293 | 18 | 错误 | `SchedulerHandlerVO is missing its own serialVersionUID` | 已改，声明独立的 @Serial 版本号 |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/vo/SchedulerJobVO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/vo/SchedulerJobVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3296 | 20 | 错误 | `SchedulerJobVO model is missing Serializable` | 已改，显式实现 Serializable |
| PC-3297 | 20 | 错误 | `SchedulerJobVO is missing its own serialVersionUID` | 已改，声明独立的 @Serial 版本号 |
<a id="batch-4"></a>
## 04 核对删除语义、表结构及调用范围

规则 `dao.logical-delete`


### [peach-auth/peach-auth-external/peach-auth-log-external/src/main/resources/com/peach/userservice/dao/UserOperLogDao.xml](peach-auth/peach-auth-external/peach-auth-log-external/src/main/resources/com/peach/userservice/dao/UserOperLogDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0064 | 323 | 错误 | `DELETE FROM is a physical delete` | 保留提示，表无 IS_DELETE，保留物理清理（delById） |
| PC-0065 | 328 | 错误 | `DELETE FROM is a physical delete` | 保留提示，表无 IS_DELETE，保留物理清理（delByIds） |
| PC-0066 | 336 | 错误 | `DELETE FROM is a physical delete` | 保留提示，表无 IS_DELETE，保留物理清理（del） |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/AuthLogDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/AuthLogDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0286 | 185 | 错误 | `DELETE FROM is a physical delete` | 保留提示，表无 IS_DELETE，保留物理清理（delById） |
| PC-0287 | 190 | 错误 | `DELETE FROM is a physical delete` | 保留提示，表无 IS_DELETE，保留物理清理（delByIds） |
| PC-0288 | 198 | 错误 | `DELETE FROM is a physical delete` | 保留提示，表无 IS_DELETE，保留物理清理（del） |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/ResourceDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/ResourceDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0317 | 280 | 复核 | `countReferences does not exclude logically deleted rows` | 已改，仅统计有效授权引用 |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/RouterDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/RouterDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0319 | 379 | 复核 | `countByRouterCode does not exclude logically deleted rows` | 保留提示，UK_ROUTER_CODE 包含历史行，查重须覆盖已删除编码 |

### [peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/CloudStorageInstanceDao.xml](peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/CloudStorageInstanceDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1595 | 164 | 错误 | `DELETE FROM is a physical delete` | 保留提示，表无 IS_DELETE，保留物理清理（delById） |
| PC-1596 | 169 | 错误 | `DELETE FROM is a physical delete` | 保留提示，表无 IS_DELETE，保留物理清理（delByIds） |
| PC-1597 | 177 | 错误 | `DELETE FROM is a physical delete` | 保留提示，表无 IS_DELETE，保留物理清理（del） |

### [peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileObjectDao.xml](peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileObjectDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1604 | 196 | 错误 | `DELETE FROM is a physical delete` | 已改，通用删除更新标记，只处理未删除记录（delById） |
| PC-1605 | 201 | 错误 | `DELETE FROM is a physical delete` | 已改，通用删除更新标记，只处理未删除记录（delByIds） |
| PC-1606 | 209 | 错误 | `DELETE FROM is a physical delete` | 已改，通用删除更新标记，只处理未删除记录（del） |
| PC-1614 | 182 | 复核 | `update does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |
| PC-1615 | 190 | 复核 | `updateById does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |
| PC-1616 | 216 | 复核 | `selectById does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |
| PC-1617 | 223 | 复核 | `selectByIds does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |
| PC-1618 | 233 | 复核 | `select does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |
| PC-1619 | 242 | 复核 | `count does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |
| PC-1620 | 262 | 复核 | `increaseRefCount does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |
| PC-1621 | 270 | 复核 | `decreaseRefCount does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |
| PC-1622 | 281 | 复核 | `updateStorageStatus does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |
| PC-1623 | 290 | 复核 | `selectByObjectIds does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |

### [peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileRecordDao.xml](peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileRecordDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1627 | 192 | 错误 | `DELETE FROM is a physical delete` | 已改，通用删除更新标记，只处理未删除记录（delById） |
| PC-1628 | 197 | 错误 | `DELETE FROM is a physical delete` | 已改，通用删除更新标记，只处理未删除记录（delByIds） |
| PC-1629 | 205 | 错误 | `DELETE FROM is a physical delete` | 已改，通用删除更新标记，只处理未删除记录（del） |
| PC-1633 | 178 | 复核 | `update does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |
| PC-1634 | 186 | 复核 | `updateById does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |
| PC-1635 | 212 | 复核 | `selectById does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |
| PC-1636 | 219 | 复核 | `selectByIds does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |
| PC-1637 | 229 | 复核 | `select does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |
| PC-1638 | 238 | 复核 | `count does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |
| PC-1639 | 246 | 复核 | `selectByQO does not exclude logically deleted rows` | 保留提示，默认查正常行，可指定删除标记查询回收站 |
| PC-1640 | 284 | 复核 | `selectDetailByFileId does not exclude logically deleted rows` | 保留提示，恢复时需读取回收站详情，业务层核验机构 |
| PC-1641 | 307 | 复核 | `logicalDelete does not exclude logically deleted rows` | 已改，只转换未删除记录，按影响行数扣减引用 |
| PC-1642 | 318 | 复核 | `restoreByFileId does not exclude logically deleted rows` | 保留提示，只恢复已删除行，按影响行数防止重复增加引用 |
| PC-1643 | 329 | 复核 | `selectExpiredDeletedRecords does not exclude logically deleted rows` | 保留提示，仅清理已删除且已到期的文件 |

### [peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileUploadSessionDao.xml](peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileUploadSessionDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1647 | 374 | 错误 | `DELETE FROM is a physical delete` | 已改，通用删除更新标记，只处理未删除记录（delById） |
| PC-1648 | 379 | 错误 | `DELETE FROM is a physical delete` | 已改，通用删除更新标记，只处理未删除记录（delByIds） |
| PC-1649 | 387 | 错误 | `DELETE FROM is a physical delete` | 已改，通用删除更新标记，只处理未删除记录（del） |
| PC-1657 | 366 | 复核 | `update does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |
| PC-1658 | 394 | 复核 | `updateById does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |
| PC-1659 | 400 | 复核 | `selectById does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |
| PC-1660 | 407 | 复核 | `selectByIds does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |
| PC-1661 | 417 | 复核 | `select does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |
| PC-1662 | 426 | 复核 | `count does not exclude logically deleted rows` | 已改，过滤已删除记录，兼容历史空标记 |

### [peach-setting/peach-setting-service/src/main/resources/com/peach/setting/dao/NotcieReadRecordDao.xml](peach-setting/peach-setting-service/src/main/resources/com/peach/setting/dao/NotcieReadRecordDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3580 | 242 | 复核 | `selectByNoticeCodeAndUserId does not exclude logically deleted rows` | 保留提示，UK_NOTICE_READ_CONTEXT 跨删除状态唯一，历史回执参与幂等判断 |
<a id="batch-5"></a>
## 05 核对 DAO 映射与对外响应

规则 `dao.peach-dao`


### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/AuthLogDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/AuthLogDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0290 | 211 | 复核 | `selectById result mapping returns DO; verify Java return contract and response fields` | 已改，按 PeachDao 第二泛型改为 AuthLogVO 映射 |
| PC-0291 | 218 | 复核 | `selectByIds result mapping returns DO; verify Java return contract and response fields` | 已改，按 PeachDao 第二泛型改为 AuthLogVO 映射 |
| PC-0292 | 228 | 复核 | `select result mapping returns DO; verify Java return contract and response fields` | 已改，按 PeachDao 第二泛型改为 AuthLogVO 映射 |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/AuthPartyDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/AuthPartyDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0297 | 235 | 复核 | `selectById result mapping returns DO; verify Java return contract and response fields` | 已改，按 PeachDao 第二泛型改为 AuthPartyVO 映射 |
| PC-0298 | 243 | 复核 | `selectByIds result mapping returns DO; verify Java return contract and response fields` | 已改，按 PeachDao 第二泛型改为 AuthPartyVO 映射 |
| PC-0299 | 254 | 复核 | `select result mapping returns DO; verify Java return contract and response fields` | 已改，按 PeachDao 第二泛型改为 AuthPartyVO 映射 |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/LoginLogDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/LoginLogDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0311 | 9 | 复核 | `selectByQO result mapping returns DO; verify Java return contract and response fields` | 保留提示，审计查询显式返回 DO，账号摘要不进入响应 |
| PC-0312 | 24 | 复核 | `selectById result mapping returns DO; verify Java return contract and response fields` | 保留提示，审计查询显式返回 DO，账号摘要不进入响应 |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/UserAvatarHistoryDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/UserAvatarHistoryDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0320 | 216 | 复核 | `selectById result mapping returns DO; verify Java return contract and response fields` | 保留提示，历史头像 DAO 明确返回 DO，资料服务组装展示结果 |
| PC-0321 | 224 | 复核 | `selectByIds result mapping returns DO; verify Java return contract and response fields` | 保留提示，历史头像 DAO 明确返回 DO，资料服务组装展示结果 |
| PC-0322 | 235 | 复核 | `select result mapping returns DO; verify Java return contract and response fields` | 保留提示，历史头像 DAO 明确返回 DO，资料服务组装展示结果 |

### [peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileObjectDao.xml](peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileObjectDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1607 | 223 | 复核 | `selectByIds result mapping returns DO; verify Java return contract and response fields` | 已改，按 PeachDao 第二泛型改为 FileObjectVO 映射 |
| PC-1608 | 233 | 复核 | `select result mapping returns DO; verify Java return contract and response fields` | 已改，按 PeachDao 第二泛型改为 FileObjectVO 映射 |

### [peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileRecordDao.xml](peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileRecordDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1630 | 219 | 复核 | `selectByIds result mapping returns DO; verify Java return contract and response fields` | 已改，按 PeachDao 第二泛型改为 FileRecordVO 映射 |
| PC-1631 | 229 | 复核 | `select result mapping returns DO; verify Java return contract and response fields` | 已改，按 PeachDao 第二泛型改为 FileRecordVO 映射 |

### [peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileUploadSessionDao.xml](peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileUploadSessionDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1651 | 400 | 复核 | `selectById result mapping returns DO; verify Java return contract and response fields` | 已改，按 PeachDao 第二泛型改为 FileUploadSessionVO 映射 |
| PC-1652 | 407 | 复核 | `selectByIds result mapping returns DO; verify Java return contract and response fields` | 已改，按 PeachDao 第二泛型改为 FileUploadSessionVO 映射 |
| PC-1653 | 417 | 复核 | `select result mapping returns DO; verify Java return contract and response fields` | 已改，按 PeachDao 第二泛型改为 FileUploadSessionVO 映射 |

### [peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerExecutionDao.xml](peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerExecutionDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3422 | 31 | 复核 | `selectById result mapping returns DO; verify Java return contract and response fields` | 保留提示，状态与租约恢复操作 DO，展示由服务转换 |
| PC-3423 | 83 | 复核 | `selectDeferredCreated result mapping returns DO; verify Java return contract and response fields` | 保留提示，状态与租约恢复操作 DO，展示由服务转换 |
| PC-3424 | 94 | 复核 | `selectExpiredRunning result mapping returns DO; verify Java return contract and response fields` | 保留提示，状态与租约恢复操作 DO，展示由服务转换 |
| PC-3425 | 99 | 复核 | `selectDueRetries result mapping returns DO; verify Java return contract and response fields` | 保留提示，状态与租约恢复操作 DO，展示由服务转换 |
| PC-3426 | 104 | 复核 | `selectPage result mapping returns DO; verify Java return contract and response fields` | 保留提示，状态与租约恢复操作 DO，展示由服务转换 |

### [peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerHandlerDao.xml](peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerHandlerDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3430 | 24 | 复核 | `selectOne result mapping returns DO; verify Java return contract and response fields` | 保留提示，处理器注册及心跳查询使用内部记录 |
| PC-3431 | 32 | 复核 | `selectOnline result mapping returns DO; verify Java return contract and response fields` | 保留提示，处理器注册及心跳查询使用内部记录 |
| PC-3432 | 40 | 复核 | `selectAll result mapping returns DO; verify Java return contract and response fields` | 保留提示，处理器注册及心跳查询使用内部记录 |
| PC-3433 | 50 | 复核 | `selectFiltered result mapping returns DO; verify Java return contract and response fields` | 保留提示，处理器注册及心跳查询使用内部记录 |

### [peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerJobDao.xml](peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerJobDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3437 | 43 | 复核 | `selectById result mapping returns DO; verify Java return contract and response fields` | 保留提示，状态同步与行锁依赖持久化字段，管理查询另转 VO |
| PC-3438 | 49 | 复核 | `selectByIds result mapping returns DO; verify Java return contract and response fields` | 保留提示，状态同步与行锁依赖持久化字段，管理查询另转 VO |
| PC-3439 | 58 | 复核 | `selectByCode result mapping returns DO; verify Java return contract and response fields` | 保留提示，状态同步与行锁依赖持久化字段，管理查询另转 VO |
| PC-3440 | 77 | 复核 | `selectByCodeForUpdate result mapping returns DO; verify Java return contract and response fields` | 保留提示，状态同步与行锁依赖持久化字段，管理查询另转 VO |
| PC-3441 | 144 | 复核 | `selectPendingSync result mapping returns DO; verify Java return contract and response fields` | 保留提示，状态同步与行锁依赖持久化字段，管理查询另转 VO |
| PC-3442 | 152 | 复核 | `selectPage result mapping returns DO; verify Java return contract and response fields` | 保留提示，状态同步与行锁依赖持久化字段，管理查询另转 VO |
<a id="batch-6"></a>
## 06 核对 SQL 片段用途及引用

规则 `mybatis.fragments`


### [peach-auth/peach-auth-external/peach-auth-log-external/src/main/resources/com/peach/userservice/dao/UserOperLogDao.xml](peach-auth/peach-auth-external/peach-auth-log-external/src/main/resources/com/peach/userservice/dao/UserOperLogDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0075 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/AuthFunctionDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/AuthFunctionDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0284 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/AuthLogDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/AuthLogDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0296 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/AuthPartyDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/AuthPartyDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0304 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/AuthResourceDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/AuthResourceDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0305 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/FunctionDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/FunctionDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0310 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/LoginLogDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/LoginLogDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0313 | 1 | 复核 | `missing standard sql fragments: allColumn, allColumnAlias, allColumnValue, itemAllColumnValue, allColumnSet, itemAllColumnSet, updateSelectiveColumn, updateSelectiveValue, allColumnCond` | 保留提示，专用登录审计采用固定列和写入语句 |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/MenuDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/MenuDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0315 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/OrganizationDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/OrganizationDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0316 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/ResourceDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/ResourceDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0318 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/UserAvatarHistoryDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/UserAvatarHistoryDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0323 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/UserDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/UserDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0324 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/UserOrgDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/UserOrgDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0325 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet, updateSelectiveColumn, updateSelectiveValue` | 已改，从可写字段同步批量赋值片段及选择性列和值 |

### [peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileObjectDao.xml](peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileObjectDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1624 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet, updateSelectiveColumn, updateSelectiveValue` | 已改，从可写字段同步批量赋值片段及选择性列和值 |

### [peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileRecordDao.xml](peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileRecordDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1644 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet, updateSelectiveColumn, updateSelectiveValue` | 已改，从可写字段同步批量赋值片段及选择性列和值 |

### [peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileUploadSessionDao.xml](peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileUploadSessionDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1663 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-message/peach-message-service/src/main/resources/com/peach/message/dao/SiteMessageDao.xml](peach-message/peach-message-service/src/main/resources/com/peach/message/dao/SiteMessageDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2113 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerJobDao.xml](peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerJobDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3443 | 1 | 复核 | `missing standard sql fragments: allColumn, allColumnAlias, allColumnValue, itemAllColumnValue, allColumnSet, itemAllColumnSet, updateSelectiveColumn, updateSelectiveValue, allColumnCond` | 保留提示，调度任务采用结果映射与版本条件更新，保留专用语句 |

### [peach-setting/peach-setting-service/src/main/resources/com/peach/setting/dao/DictItemDao.xml](peach-setting/peach-setting-service/src/main/resources/com/peach/setting/dao/DictItemDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3575 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-setting/peach-setting-service/src/main/resources/com/peach/setting/dao/DictTypeDao.xml](peach-setting/peach-setting-service/src/main/resources/com/peach/setting/dao/DictTypeDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3576 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-setting/peach-setting-service/src/main/resources/com/peach/setting/dao/IpWhitelistDao.xml](peach-setting/peach-setting-service/src/main/resources/com/peach/setting/dao/IpWhitelistDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3577 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-setting/peach-setting-service/src/main/resources/com/peach/setting/dao/LanguageDao.xml](peach-setting/peach-setting-service/src/main/resources/com/peach/setting/dao/LanguageDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3578 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-setting/peach-setting-service/src/main/resources/com/peach/setting/dao/MultiMessageDao.xml](peach-setting/peach-setting-service/src/main/resources/com/peach/setting/dao/MultiMessageDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3579 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-setting/peach-setting-service/src/main/resources/com/peach/setting/dao/NotcieReadRecordDao.xml](peach-setting/peach-setting-service/src/main/resources/com/peach/setting/dao/NotcieReadRecordDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3581 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-setting/peach-setting-service/src/main/resources/com/peach/setting/dao/NoticeDao.xml](peach-setting/peach-setting-service/src/main/resources/com/peach/setting/dao/NoticeDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3582 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-setting/peach-setting-service/src/main/resources/com/peach/setting/dao/ValueSetDao.xml](peach-setting/peach-setting-service/src/main/resources/com/peach/setting/dao/ValueSetDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3583 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |

### [peach-setting/peach-setting-service/src/main/resources/com/peach/setting/dao/ValueSetItemDao.xml](peach-setting/peach-setting-service/src/main/resources/com/peach/setting/dao/ValueSetItemDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3584 | 1 | 复核 | `missing standard sql fragments: itemAllColumnSet` | 已改，从可写字段同步批量赋值片段 |
<a id="batch-7"></a>
## 07 对齐四列 SQL 布局

规则 `mybatis.column-grid`


### [peach-auth/peach-auth-external/peach-auth-log-external/src/main/resources/com/peach/userservice/dao/UserOperLogDao.xml](peach-auth/peach-auth-external/peach-auth-log-external/src/main/resources/com/peach/userservice/dao/UserOperLogDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0068 | 4 | 错误 | `sql allColumn is not on the four-column grid` | 已改，按四列排版，保留列值顺序 |
| PC-0069 | 14 | 错误 | `sql allColumnAlias is not on the four-column grid` | 已改，按四列排版，保留列值顺序 |
| PC-0070 | 24 | 错误 | `sql allColumnValue is not on the four-column grid` | 已改，按四列排版，保留列值顺序 |
| PC-0071 | 35 | 错误 | `sql itemAllColumnValue is not on the four-column grid` | 已改，按四列排版，保留列值顺序 |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/AuthPartyDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/AuthPartyDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0300 | 4 | 错误 | `sql allColumn is not on the four-column grid` | 已改，按四列排版，保留列值顺序 |
| PC-0301 | 11 | 错误 | `sql allColumnAlias is not on the four-column grid` | 已改，按四列排版，保留列值顺序 |
| PC-0302 | 18 | 错误 | `sql allColumnValue is not on the four-column grid` | 已改，按四列排版，保留列值顺序，修正机构参数多余的井号 |
| PC-0303 | 26 | 错误 | `sql itemAllColumnValue is not on the four-column grid` | 已改，按四列排版，保留列值顺序 |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/FunctionDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/FunctionDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0306 | 4 | 错误 | `sql allColumn is not on the four-column grid` | 已改，按四列排版，保留列值顺序 |
| PC-0307 | 12 | 错误 | `sql allColumnAlias is not on the four-column grid` | 已改，按四列排版，保留列值顺序 |
| PC-0308 | 20 | 错误 | `sql allColumnValue is not on the four-column grid` | 已改，按四列排版，保留列值顺序 |
| PC-0309 | 29 | 错误 | `sql itemAllColumnValue is not on the four-column grid` | 已改，按四列排版，保留列值顺序 |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/LoginLogDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/LoginLogDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0314 | 4 | 错误 | `line 4 has more than four columns` | 已改，按四列排版，保留列值顺序 |

### [peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/CloudStorageInstanceDao.xml](peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/CloudStorageInstanceDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1598 | 4 | 错误 | `sql allColumn is not on the four-column grid` | 已改，按四列排版，保留列值顺序 |
| PC-1599 | 14 | 错误 | `sql allColumnAlias is not on the four-column grid` | 已改，按四列排版，保留列值顺序 |
| PC-1600 | 24 | 错误 | `sql allColumnValue is not on the four-column grid` | 已改，按四列排版，保留列值顺序 |
| PC-1601 | 34 | 错误 | `sql itemAllColumnValue is not on the four-column grid` | 已改，按四列排版，保留列值顺序 |

### [peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileObjectDao.xml](peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileObjectDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1609 | 4 | 错误 | `sql allColumn is not on the four-column grid` | 已改，按四列排版，保留列值顺序 |
| PC-1610 | 13 | 错误 | `sql allColumnAlias is not on the four-column grid` | 已改，按四列排版，保留列值顺序 |
| PC-1611 | 22 | 错误 | `sql allColumnValue is not on the four-column grid` | 已改，按四列排版，保留列值顺序 |
| PC-1612 | 31 | 错误 | `sql itemAllColumnValue is not on the four-column grid` | 已改，按四列排版，保留列值顺序 |

### [peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileRecordDao.xml](peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileRecordDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1645 | 286 | 错误 | `line 286 has more than four columns` | 已改，按四列排版，保留列值顺序 |

### [peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerExecutionAttemptDao.xml](peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerExecutionAttemptDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3421 | 6 | 错误 | `line 6 has more than four columns` | 已改，按四列排版，保留列值顺序 |

### [peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerExecutionDao.xml](peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerExecutionDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3427 | 27 | 错误 | `line 27 has more than four columns` | 已改，按四列排版，保留列值顺序 |
| PC-3428 | 28 | 错误 | `line 28 has more than four columns` | 已改，按四列排版，保留列值顺序 |
| PC-3429 | 29 | 错误 | `line 29 has more than four columns` | 已改，按四列排版，保留列值顺序 |

### [peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerHandlerDao.xml](peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerHandlerDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3434 | 4 | 错误 | `sql allColumnAlias is not on the four-column grid` | 已改，按四列排版，保留列值顺序 |
| PC-3435 | 12 | 错误 | `line 12 has more than four columns` | 已改，按四列排版，保留列值顺序 |
| PC-3436 | 15 | 错误 | `line 15 has more than four columns` | 已改，按四列排版，保留列值顺序 |

### [peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerJobDao.xml](peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerJobDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3444 | 36 | 错误 | `line 36 has more than four columns` | 已改，按四列排版，保留列值顺序 |
| PC-3445 | 37 | 错误 | `line 37 has more than four columns` | 已改，按四列排版，保留列值顺序 |
| PC-3446 | 38 | 错误 | `line 38 has more than four columns` | 已改，按四列排版，保留列值顺序 |
| PC-3447 | 39 | 错误 | `line 39 has more than four columns` | 已改，按四列排版，保留列值顺序 |
| PC-3448 | 67 | 错误 | `line 67 has more than four columns` | 已改，按四列排版，保留列值顺序 |
| PC-3449 | 68 | 错误 | `line 68 has more than four columns` | 已改，按四列排版，保留列值顺序 |
| PC-3450 | 72 | 错误 | `line 72 has more than four columns` | 已改，按四列排版，保留列值顺序 |
| PC-3451 | 73 | 错误 | `line 73 has more than four columns` | 已改，按四列排版，保留列值顺序 |
| PC-3452 | 74 | 错误 | `line 74 has more than four columns` | 已改，按四列排版，保留列值顺序 |

### [peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerJobVersionDao.xml](peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerJobVersionDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3453 | 6 | 错误 | `line 6 has more than four columns` | 已改，按四列排版，保留列值顺序 |
| PC-3454 | 7 | 错误 | `line 7 has more than four columns` | 已改，按四列排版，保留列值顺序 |
| PC-3455 | 8 | 错误 | `line 8 has more than four columns` | 已改，按四列排版，保留列值顺序 |

### [peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerOperationLogDao.xml](peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerOperationLogDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3456 | 6 | 错误 | `line 6 has more than four columns` | 已改，按四列排版，保留列值顺序 |

### [peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerStateLogDao.xml](peach-scheduled/peach-scheduled-service/src/main/resources/com/peach/scheduler/dao/SchedulerStateLogDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3457 | 6 | 错误 | `line 6 has more than four columns` | 已改，按四列排版，保留列值顺序 |
<a id="batch-8"></a>
## 08 区分空串和未赋值的写入行为

规则 `mybatis.update-empty-string`


### [peach-auth/peach-auth-external/peach-auth-log-external/src/main/resources/com/peach/userservice/dao/UserOperLogDao.xml](peach-auth/peach-auth-external/peach-auth-log-external/src/main/resources/com/peach/userservice/dao/UserOperLogDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0063 | 315 | 错误 | `update update skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |
| PC-0067 | 343 | 错误 | `update updateById skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |
| PC-0072 | 46 | 错误 | `sql allColumnSet skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |
| PC-0073 | 109 | 错误 | `sql updateSelectiveColumn skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |
| PC-0074 | 171 | 错误 | `sql updateSelectiveValue skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |

### [peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/AuthLogDao.xml](peach-auth/peach-auth-service/src/main/resources/com/peach/auth/dao/AuthLogDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0285 | 177 | 错误 | `update update skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |
| PC-0289 | 205 | 错误 | `update updateById skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |
| PC-0293 | 30 | 错误 | `sql allColumnSet skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |
| PC-0294 | 63 | 错误 | `sql updateSelectiveColumn skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |
| PC-0295 | 95 | 错误 | `sql updateSelectiveValue skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |

### [peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileObjectDao.xml](peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileObjectDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1602 | 182 | 错误 | `update update skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |
| PC-1603 | 190 | 错误 | `update updateById skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |
| PC-1613 | 40 | 错误 | `sql allColumnSet skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |

### [peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileRecordDao.xml](peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileRecordDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1625 | 178 | 错误 | `update update skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |
| PC-1626 | 186 | 错误 | `update updateById skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |
| PC-1632 | 36 | 错误 | `sql allColumnSet skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |

### [peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileUploadSessionDao.xml](peach-fileservice/peach-fileservice-service/src/main/resources/com/peach/fileservice/dao/FileUploadSessionDao.xml)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1646 | 366 | 错误 | `update update skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |
| PC-1650 | 394 | 错误 | `update updateById skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |
| PC-1654 | 45 | 错误 | `sql allColumnSet skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |
| PC-1655 | 123 | 错误 | `sql updateSelectiveColumn skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |
| PC-1656 | 197 | 错误 | `sql updateSelectiveValue skips empty strings` | 已改，写入时仅跳过 null，空串可清空，查询条件保持原约定 |
<a id="batch-9"></a>
## 09 补齐类型说明与历史元数据

规则 `javadoc.type-header`


### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/dto/RoleResourceAuthDTO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/dto/RoleResourceAuthDTO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0009 | 42 | 错误 | `class RoleResourceItemDTO 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/entity/AuthFunctionDO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/entity/AuthFunctionDO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0010 | 28 | 错误 | `class AuthFunctionDO 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/entity/AuthPartyDO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/entity/AuthPartyDO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0011 | 27 | 错误 | `class AuthPartyDO 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/entity/AuthResourceDO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/entity/AuthResourceDO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0012 | 27 | 错误 | `class AuthResourceDO 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/entity/FunctionDO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/entity/FunctionDO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0013 | 27 | 错误 | `class FunctionDO 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/entity/MenuDO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/entity/MenuDO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0014 | 27 | 错误 | `class MenuDO 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/entity/ResourceDO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/entity/ResourceDO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0015 | 27 | 错误 | `class ResourceDO 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/entity/RoleDO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/entity/RoleDO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0016 | 27 | 错误 | `class RoleDO 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/entity/RouterDO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/entity/RouterDO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0017 | 27 | 错误 | `class RouterDO 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/group/LoginGroup.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/group/LoginGroup.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0018 | 14 | 错误 | `interface Login 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-0019 | 16 | 错误 | `interface Register 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/vo/DashboardDayVO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/vo/DashboardDayVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0031 | 19 | 错误 | `class DashboardDayVO header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |

### [peach-auth/peach-auth-entity/src/main/java/com/peach/auth/vo/DashboardVO.java](peach-auth/peach-auth-entity/src/main/java/com/peach/auth/vo/DashboardVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0032 | 20 | 错误 | `class DashboardVO header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |

### [peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/annoation/UserOperLog.java](peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/annoation/UserOperLog.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0035 | 19 | 错误 | `annotation UserOperLog 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/enums/UserLogEnum.java](peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/enums/UserLogEnum.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0040 | 10 | 错误 | `class UserLogEnum 说明仅重复类型名` | 已改，补充类型职责和头信息 |
| PC-0041 | 24 | 错误 | `enum Module header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-0042 | 24 | 错误 | `enum Module header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-0043 | 24 | 错误 | `enum Module 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-0044 | 64 | 错误 | `enum OptType header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-0045 | 64 | 错误 | `enum OptType header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-0046 | 64 | 错误 | `enum OptType 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-0047 | 101 | 错误 | `enum LogLevel header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-0048 | 101 | 错误 | `enum LogLevel header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-0049 | 101 | 错误 | `enum LogLevel 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-auth/peach-auth-external/peach-auth-openfeign-external/src/main/java/com/peach/auth/openfeign/autoconfigure/PeachAuthFeignAutoConfiguration.java](peach-auth/peach-auth-external/peach-auth-openfeign-external/src/main/java/com/peach/auth/openfeign/autoconfigure/PeachAuthFeignAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0076 | 28 | 错误 | `class PeachAuthFeignAutoConfiguration 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-auth/peach-auth-launch/src/main/java/com/peach/auth/launch/PeachAuthServiceApplication.java](peach-auth/peach-auth-launch/src/main/java/com/peach/auth/launch/PeachAuthServiceApplication.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0077 | 45 | 错误 | `class PeachAuthServiceApplication 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-auth/peach-auth-launch/src/main/java/com/peach/auth/launch/health/HealthController.java](peach-auth/peach-auth-launch/src/main/java/com/peach/auth/launch/health/HealthController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0079 | 25 | 错误 | `class HealthController 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-auth/peach-auth-rest/src/main/java/com/peach/auth/rest/internal/DashboardController.java](peach-auth/peach-auth-rest/src/main/java/com/peach/auth/rest/internal/DashboardController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0133 | 28 | 错误 | `class DashboardController header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/DashboardDao.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/DashboardDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0141 | 18 | 错误 | `interface DashboardDao header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/IAuthPartyService.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/IAuthPartyService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0184 | 12 | 错误 | `interface IAuthPartyService header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-0185 | 12 | 错误 | `interface IAuthPartyService header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-0186 | 12 | 错误 | `interface IAuthPartyService 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/LoginLockService.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/LoginLockService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0201 | 8 | 错误 | `interface LoginLockService header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-0202 | 8 | 错误 | `interface LoginLockService header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-0203 | 8 | 错误 | `interface LoginLockService 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/assembler/NavigationCatalog.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/assembler/NavigationCatalog.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0210 | 30 | 错误 | `class NavigationCatalog 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-0211 | 41 | 错误 | `class Definitions 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/DashboardService.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/DashboardService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0216 | 28 | 错误 | `class DashboardService header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/AuthLogSupport.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/AuthLogSupport.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0244 | 115 | 错误 | `record OperatorSnapshot 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/LoginPermissionCacheRefresher.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/LoginPermissionCacheRefresher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0269 | 41 | 错误 | `class LoginPermissionCacheRefresher 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/NavigationVersion.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/NavigationVersion.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0276 | 23 | 错误 | `class NavigationVersion 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/UserSensitiveFieldSupport.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/UserSensitiveFieldSupport.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0278 | 11 | 错误 | `class UserSensitiveFieldSupport header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-0279 | 11 | 错误 | `class UserSensitiveFieldSupport header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-0280 | 11 | 错误 | `class UserSensitiveFieldSupport 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-common/src/test/java/com/peach/common/PageResultTest.java](peach-common/src/test/java/com/peach/common/PageResultTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0345 | 9 | 错误 | `class PageResultTest 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-common/src/test/java/com/peach/common/audit/PeachAuditFillerTest.java](peach-common/src/test/java/com/peach/common/audit/PeachAuditFillerTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0348 | 8 | 错误 | `class PeachAuditFillerTest 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-common/src/test/java/com/peach/common/constant/SaTokenConstantTest.java](peach-common/src/test/java/com/peach/common/constant/SaTokenConstantTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0350 | 7 | 错误 | `class SaTokenConstantTest 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-common/src/test/java/com/peach/common/exception/BusinessExceptionTest.java](peach-common/src/test/java/com/peach/common/exception/BusinessExceptionTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0352 | 7 | 错误 | `class BusinessExceptionTest 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-common/src/test/java/com/peach/common/key/KeyBuilderTest.java](peach-common/src/test/java/com/peach/common/key/KeyBuilderTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0354 | 8 | 错误 | `class KeyBuilderTest 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-0355 | 10 | 错误 | `enum DemoKey 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-0356 | 25 | 错误 | `enum MaintainedKey 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-common/src/test/java/com/peach/common/loader/CustomServiceLoaderTest.java](peach-common/src/test/java/com/peach/common/loader/CustomServiceLoaderTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0361 | 26 | 错误 | `class CustomServiceLoaderTest header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-0362 | 26 | 错误 | `class CustomServiceLoaderTest header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-0363 | 26 | 错误 | `class CustomServiceLoaderTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-0364 | 76 | 错误 | `interface UnregisteredService 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-common/src/test/java/com/peach/common/response/ResponseTest.java](peach-common/src/test/java/com/peach/common/response/ResponseTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0370 | 7 | 错误 | `class ResponseTest 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-common/src/test/java/com/peach/common/unique/IdGeneratorTest.java](peach-common/src/test/java/com/peach/common/unique/IdGeneratorTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0374 | 18 | 错误 | `class IdGeneratorTest header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-0375 | 18 | 错误 | `class IdGeneratorTest header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-0376 | 18 | 错误 | `class IdGeneratorTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-common/src/test/java/com/peach/common/unique/SnowflakeIdGeneratorConfigTest.java](peach-common/src/test/java/com/peach/common/unique/SnowflakeIdGeneratorConfigTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0384 | 9 | 错误 | `class SnowflakeIdGeneratorConfigTest 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-common/src/test/java/com/peach/common/util/Base64UtilTest.java](peach-common/src/test/java/com/peach/common/util/Base64UtilTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0387 | 9 | 错误 | `class Base64UtilTest 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-common/src/test/java/com/peach/common/util/Md5UtilTest.java](peach-common/src/test/java/com/peach/common/util/Md5UtilTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0389 | 7 | 错误 | `class Md5UtilTest 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-common/src/test/java/com/peach/common/util/PeachCollectionUtilTest.java](peach-common/src/test/java/com/peach/common/util/PeachCollectionUtilTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0390 | 10 | 错误 | `class PeachCollectionUtilTest 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-common/src/test/java/com/peach/common/util/StringUtilCompatibilityTest.java](peach-common/src/test/java/com/peach/common/util/StringUtilCompatibilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0392 | 7 | 错误 | `class StringUtilCompatibilityTest 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-common/src/test/java/com/peach/common/util/ThrowUtilTest.java](peach-common/src/test/java/com/peach/common/util/ThrowUtilTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0394 | 9 | 错误 | `class ThrowUtilTest 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-common/src/test/java/com/peach/common/util/encrypt/EncryptRegisterTest.java](peach-common/src/test/java/com/peach/common/util/encrypt/EncryptRegisterTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0397 | 7 | 错误 | `class EncryptRegisterTest 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-common/src/test/java/com/peach/common/util/encrypt/EncryptServiceTest.java](peach-common/src/test/java/com/peach/common/util/encrypt/EncryptServiceTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0399 | 14 | 错误 | `class EncryptServiceTest 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/cache/MemoryCaptchaCacheService.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/cache/MemoryCaptchaCacheService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0449 | 138 | 错误 | `record Entry 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/util/AesUtil.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/util/AesUtil.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0457 | 23 | 错误 | `class AesUtil 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/util/CaptchaImageUtil.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/util/CaptchaImageUtil.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0465 | 149 | 错误 | `class ImageSet header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-0466 | 149 | 错误 | `class ImageSet header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-0467 | 149 | 错误 | `class ImageSet 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/util/JsonUtil.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/util/JsonUtil.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0480 | 21 | 错误 | `class JsonUtil 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/test/java/com/peach/captcha/key/CaptchaRedisKeyTest.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/test/java/com/peach/captcha/key/CaptchaRedisKeyTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0482 | 8 | 错误 | `class CaptchaRedisKeyTest 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/test/java/com/peach/captcha/service/CaptchaCacheAtomicityTest.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/test/java/com/peach/captcha/service/CaptchaCacheAtomicityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0484 | 29 | 错误 | `class CaptchaCacheAtomicityTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/test/java/com/peach/captcha/service/CaptchaContextIsolationTest.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/test/java/com/peach/captcha/service/CaptchaContextIsolationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0487 | 29 | 错误 | `class CaptchaContextIsolationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-code/peach-code-autoconfigure/src/test/java/com/peach/code/autoconfigure/CodeAutoConfigurationStartupTest.java](peach-component/peach-code/peach-code-autoconfigure/src/test/java/com/peach/code/autoconfigure/CodeAutoConfigurationStartupTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0528 | 25 | 错误 | `class CodeAutoConfigurationStartupTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-code/peach-code-autoconfigure/src/test/java/com/peach/code/autoconfigure/MysqlCodeConcurrentIntegrationTest.java](peach-component/peach-code/peach-code-autoconfigure/src/test/java/com/peach/code/autoconfigure/MysqlCodeConcurrentIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0543 | 42 | 错误 | `class MysqlCodeConcurrentIntegrationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/Idempotency/SimpleIdempotencyStore.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/Idempotency/SimpleIdempotencyStore.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0572 | 187 | 错误 | `enum Status 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-0573 | 191 | 错误 | `record Entry 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/autoconfigure/EmailProperties.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/autoconfigure/EmailProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0582 | 99 | 错误 | `class Provider 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-0583 | 179 | 错误 | `class Retry 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/core/Attachment.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/core/Attachment.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0612 | 18 | 错误 | `record Attachment header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-email/peach-email-autoconfigure/src/test/java/com/peach/email/idempotency/EmailAtomicIdempotencyTest.java](peach-component/peach-email/peach-email-autoconfigure/src/test/java/com/peach/email/idempotency/EmailAtomicIdempotencyTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0651 | 158 | 错误 | `class MutableClock 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-email/peach-email-autoconfigure/src/test/java/com/peach/email/template/TemplateManagerTest.java](peach-component/peach-email/peach-email-autoconfigure/src/test/java/com/peach/email/template/TemplateManagerTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0661 | 19 | 错误 | `class TemplateManagerTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/config/EmailExtensionConfiguration.java](peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/config/EmailExtensionConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0665 | 23 | 错误 | `class EmailExtensionConfiguration 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/example/TemplateEmailExample.java](peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/example/TemplateEmailExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0671 | 23 | 错误 | `class TemplateEmailExample 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/retry/FixedDelayRetryPolicy.java](peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/retry/FixedDelayRetryPolicy.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0674 | 16 | 错误 | `class FixedDelayRetryPolicy 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/runner/EmailDemoRunner.java](peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/runner/EmailDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0676 | 25 | 错误 | `class EmailDemoRunner 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/smtp/QuickstartSmtpTransport.java](peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/smtp/QuickstartSmtpTransport.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0679 | 12 | 错误 | `class QuickstartSmtpTransport 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/template/QuickstartTemplateResolver.java](peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/template/QuickstartTemplateResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0680 | 12 | 错误 | `class QuickstartTemplateResolver 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-email/peach-email-quickstart/src/test/java/com/peach/email/quickstart/FixedDelayRetryPolicyTest.java](peach-component/peach-email/peach-email-quickstart/src/test/java/com/peach/email/quickstart/FixedDelayRetryPolicyTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0684 | 19 | 错误 | `class FixedDelayRetryPolicyTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-email/peach-email-quickstart/src/test/java/com/peach/email/quickstart/TemplateEmailCapabilityTest.java](peach-component/peach-email/peach-email-quickstart/src/test/java/com/peach/email/quickstart/TemplateEmailCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0687 | 23 | 错误 | `class TemplateEmailCapabilityTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-initialize/peach-initialize-quickstart/src/main/java/com/peach/initialize/quickstart/example/LifecycleSummary.java](peach-component/peach-initialize/peach-initialize-quickstart/src/main/java/com/peach/initialize/quickstart/example/LifecycleSummary.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0705 | 20 | 错误 | `class LifecycleSummary 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/interceptor/SqlCostInterceptor.java](peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/interceptor/SqlCostInterceptor.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0726 | 202 | 错误 | `class SqlDetail header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-0727 | 202 | 错误 | `class SqlDetail header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-0728 | 202 | 错误 | `class SqlDetail 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-0729 | 235 | 错误 | `record StatementText header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-0730 | 235 | 错误 | `record StatementText header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-0731 | 235 | 错误 | `record StatementText 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/autoconfigure/PeachRocketMetricsAutoConfiguration.java](peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/autoconfigure/PeachRocketMetricsAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0762 | 29 | 错误 | `class PeachRocketMetricsAutoConfiguration 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/messaging/MicrometerMqMetrics.java](peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/messaging/MicrometerMqMetrics.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0768 | 15 | 错误 | `class MicrometerMqMetrics 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-observability/peach-observability-autoconfigure/src/test/java/com/peach/observability/autoconfigure/PeachServletObservabilityAutoConfigurationTest.java](peach-component/peach-observability/peach-observability-autoconfigure/src/test/java/com/peach/observability/autoconfigure/PeachServletObservabilityAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0777 | 17 | 错误 | `class PeachServletObservabilityAutoConfigurationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-observability/peach-observability-autoconfigure/src/test/java/com/peach/observability/messaging/MicrometerMqMetricsTest.java](peach-component/peach-observability/peach-observability-autoconfigure/src/test/java/com/peach/observability/messaging/MicrometerMqMetricsTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0783 | 16 | 错误 | `class MicrometerMqMetricsTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-scheduler/peach-scheduler-provider-quartz/src/main/java/com/peach/scheduler/quartz/QuartzSchedulingProvider.java](peach-component/peach-scheduler/peach-scheduler-provider-quartz/src/main/java/com/peach/scheduler/quartz/QuartzSchedulingProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0885 | 266 | 错误 | `interface QuartzCall 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-component/peach-scheduler/peach-scheduler-transport-rocket/src/test/java/com/peach/scheduler/rocket/jdbc/SchedulerRocketJdbcAutoConfigurationTest.java](peach-component/peach-scheduler/peach-scheduler-transport-rocket/src/test/java/com/peach/scheduler/rocket/jdbc/SchedulerRocketJdbcAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0942 | 26 | 错误 | `class SchedulerRocketJdbcAutoConfigurationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/manager/CloudStorageManagerService.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/manager/CloudStorageManagerService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0956 | 25 | 错误 | `interface CloudStorageManagerService 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/manager/impl/DefaultCloudStorageManagerService.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/manager/impl/DefaultCloudStorageManagerService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0957 | 46 | 错误 | `class DefaultCloudStorageManagerService 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/manager/support/RuntimeStorageProviderFactory.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/manager/support/RuntimeStorageProviderFactory.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0972 | 36 | 错误 | `class RuntimeStorageProviderFactory 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/AbortMultipartUploadRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/AbortMultipartUploadRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0973 | 43 | 错误 | `class Builder 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/BatchDeleteObjectsRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/BatchDeleteObjectsRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0976 | 68 | 错误 | `class Builder 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/CopyObjectRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/CopyObjectRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0989 | 26 | 错误 | `class Builder 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/DeleteObjectRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/DeleteObjectRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0991 | 26 | 错误 | `class Builder 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/DownloadObjectRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/DownloadObjectRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0993 | 26 | 错误 | `class Builder 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/FrontendUploadTokenRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/FrontendUploadTokenRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0995 | 58 | 错误 | `class Builder 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/HeadObjectRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/HeadObjectRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1000 | 21 | 错误 | `class Builder 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/InitiateMultipartUploadRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/InitiateMultipartUploadRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1001 | 68 | 错误 | `class Builder 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/ListObjectsRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/ListObjectsRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1006 | 82 | 错误 | `class Builder 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/MoveObjectRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/MoveObjectRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1010 | 21 | 错误 | `class Builder 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/PresignedUrlRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/PresignedUrlRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1011 | 33 | 错误 | `class Builder 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/StorageObjectRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/StorageObjectRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1012 | 46 | 错误 | `class Builder 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/StorageTransferRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/StorageTransferRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1014 | 83 | 错误 | `class Builder 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/UploadObjectRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/UploadObjectRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1019 | 68 | 错误 | `class Builder 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/UploadPartRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/UploadPartRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1021 | 57 | 错误 | `class Builder 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/FrontendUploadTokenResult.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/FrontendUploadTokenResult.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1028 | 104 | 错误 | `class Builder header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-1029 | 104 | 错误 | `class Builder header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-1030 | 104 | 错误 | `class Builder 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/ObjectInfo.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/ObjectInfo.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1036 | 103 | 错误 | `class Builder 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/util/StoragePathUtil.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/util/StoragePathUtil.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1130 | 41 | 错误 | `class StoragePathUtil header uses HTML` | 已改，整理为纯文本并保留类型参数说明 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/manager/impl/DefaultCloudStorageManagerServiceTest.java](peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/manager/impl/DefaultCloudStorageManagerServiceTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1138 | 33 | 错误 | `class DefaultCloudStorageManagerServiceTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/storage/spi/support/StorageRecursiveFallbackGuardTest.java](peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/storage/spi/support/StorageRecursiveFallbackGuardTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1174 | 26 | 错误 | `class StorageRecursiveFallbackGuardTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-storage/peach-store-quickstart/src/main/java/com/peach/storage/quickstart/example/BrowserUploadExample.java](peach-component/peach-storage/peach-store-quickstart/src/main/java/com/peach/storage/quickstart/example/BrowserUploadExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1177 | 28 | 错误 | `class BrowserUploadExample 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-storage/peach-store-quickstart/src/main/java/com/peach/storage/quickstart/example/StorageManagementExample.java](peach-component/peach-storage/peach-store-quickstart/src/main/java/com/peach/storage/quickstart/example/StorageManagementExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1180 | 27 | 错误 | `class StorageManagementExample 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-storage/peach-store-quickstart/src/main/java/com/peach/storage/quickstart/example/StorageWorkflowExample.java](peach-component/peach-storage/peach-store-quickstart/src/main/java/com/peach/storage/quickstart/example/StorageWorkflowExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1182 | 29 | 错误 | `class StorageWorkflowExample 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-storage/peach-store-quickstart/src/test/java/com/peach/storage/quickstart/StorageManagementExampleTest.java](peach-component/peach-storage/peach-store-quickstart/src/test/java/com/peach/storage/quickstart/StorageManagementExampleTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1206 | 31 | 错误 | `class StorageManagementExampleTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-storage/peach-store-quickstart/src/test/java/com/peach/storage/quickstart/StorageWorkflowExampleTest.java](peach-component/peach-storage/peach-store-quickstart/src/test/java/com/peach/storage/quickstart/StorageWorkflowExampleTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1210 | 25 | 错误 | `class StorageWorkflowExampleTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/executor/ManagedCompletableTask.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/executor/ManagedCompletableTask.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1283 | 26 | 错误 | `class ManagedCompletableTask header uses HTML` | 已改，整理为纯文本并保留类型参数说明 |
| PC-1284 | 122 | 错误 | `class ManagedCompletableFuture header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-1285 | 122 | 错误 | `class ManagedCompletableFuture header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-1286 | 122 | 错误 | `class ManagedCompletableFuture 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-1287 | 122 | 错误 | `class ManagedCompletableFuture header uses HTML` | 已改，整理为纯文本并保留类型参数说明 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/executor/ManagedFutureTask.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/executor/ManagedFutureTask.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1295 | 23 | 错误 | `class ManagedFutureTask header uses HTML` | 已改，整理为纯文本并保留类型参数说明 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/test/java/com/peach/virtualthread/PeachVirtualThreadAutoConfigurationTest.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/test/java/com/peach/virtualthread/PeachVirtualThreadAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1328 | 16 | 错误 | `class PeachVirtualThreadAutoConfigurationTest 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-1329 | 90 | 错误 | `class QualifierConfiguration 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-1330 | 98 | 错误 | `class CustomHandlerConfiguration 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-1331 | 105 | 错误 | `record GroupClient 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/test/java/com/peach/virtualthread/VirtualThreadMetricsAutoConfigurationTest.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/test/java/com/peach/virtualthread/VirtualThreadMetricsAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1337 | 16 | 错误 | `class VirtualThreadMetricsAutoConfigurationTest 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-1338 | 47 | 错误 | `class MeterConfiguration 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/example/VirtualCancelExample.java](peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/example/VirtualCancelExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1340 | 73 | 错误 | `class CancelObservation header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-1341 | 73 | 错误 | `class CancelObservation header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-1342 | 73 | 错误 | `class CancelObservation 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/example/VirtualGroupSubmitExample.java](peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/example/VirtualGroupSubmitExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1345 | 62 | 错误 | `class SubmitObservation header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-1346 | 62 | 错误 | `class SubmitObservation header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-1347 | 62 | 错误 | `class SubmitObservation 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/example/VirtualRejectExample.java](peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/example/VirtualRejectExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1351 | 95 | 错误 | `class RejectObservation header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-1352 | 95 | 错误 | `class RejectObservation header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-1353 | 95 | 错误 | `class RejectObservation 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-common/src/main/java/com/peach/fileservice/common/FileDomainConstant.java](peach-fileservice/peach-fileservice-common/src/main/java/com/peach/fileservice/common/FileDomainConstant.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1387 | 28 | 错误 | `class LogicDelete 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-1388 | 37 | 错误 | `class FileStatus 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-1389 | 48 | 错误 | `class StorageStatus 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-1390 | 60 | 错误 | `class SessionStatus 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/CloudStorageProperties.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/CloudStorageProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1419 | 15 | 错误 | `class CloudStorageProperties 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/BucketInfo.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/BucketInfo.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1420 | 12 | 错误 | `class BucketInfo 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/dto/FileMultipartCompleteDTO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/dto/FileMultipartCompleteDTO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1428 | 27 | 错误 | `class FileMultipartCompleteDTO 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/dto/FileMultipartCompletePartDTO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/dto/FileMultipartCompletePartDTO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1429 | 33 | 错误 | `class FileMultipartCompletePartDTO 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/dto/FileMultipartInitDTO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/dto/FileMultipartInitDTO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1430 | 31 | 错误 | `class FileMultipartInitDTO 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/dto/FileMultipartPartUrlDTO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/dto/FileMultipartPartUrlDTO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1431 | 27 | 错误 | `class FileMultipartPartUrlDTO 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/dto/FileUploadCheckDTO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/dto/FileUploadCheckDTO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1432 | 27 | 错误 | `class FileUploadCheckDTO 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/entity/FileObjectDO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/entity/FileObjectDO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1433 | 33 | 错误 | `class FileObjectDO 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/entity/FileRecordDO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/entity/FileRecordDO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1434 | 31 | 错误 | `class FileRecordDO 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/entity/FileUploadSessionDO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/entity/FileUploadSessionDO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1435 | 38 | 错误 | `class FileUploadSessionDO 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/qo/FileQueryQO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/qo/FileQueryQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1440 | 25 | 错误 | `class FileQueryQO 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/CloudStorageObjectNodeVO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/CloudStorageObjectNodeVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1442 | 30 | 错误 | `class CloudStorageObjectNodeVO 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/CloudStorageUploadVO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/CloudStorageUploadVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1459 | 25 | 错误 | `class CloudStorageUploadVO 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/FileDownloadUrlVO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/FileDownloadUrlVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1465 | 23 | 错误 | `class FileDownloadUrlVO 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/FileMultipartInitVO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/FileMultipartInitVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1466 | 25 | 错误 | `class FileMultipartInitVO 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/FileMultipartPartVO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/FileMultipartPartVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1467 | 24 | 错误 | `class FileMultipartPartVO 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/FileObjectVO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/FileObjectVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1468 | 29 | 错误 | `class FileObjectVO 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/FileRecordVO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/FileRecordVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1469 | 32 | 错误 | `class FileRecordVO 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/FileUploadCheckVO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/FileUploadCheckVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1470 | 28 | 错误 | `class FileUploadCheckVO 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/FileUploadSessionVO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/FileUploadSessionVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1471 | 30 | 错误 | `class FileUploadSessionVO 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/FileUploadVO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/FileUploadVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1472 | 24 | 错误 | `class FileUploadVO 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-launch/src/main/java/com/peach/fileservice/launch/health/HealthController.java](peach-fileservice/peach-fileservice-launch/src/main/java/com/peach/fileservice/launch/health/HealthController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1474 | 26 | 错误 | `class HealthController 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-openfeign-external/src/main/java/com/peach/fileservice/openfeign/autoconfigure/PeachFileFeignAutoConfiguration.java](peach-fileservice/peach-fileservice-openfeign-external/src/main/java/com/peach/fileservice/openfeign/autoconfigure/PeachFileFeignAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1476 | 27 | 错误 | `class PeachFileFeignAutoConfiguration 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-rest/src/main/java/com/peach/fileservice/rest/advice/GlobalExceptionHandler.java](peach-fileservice/peach-fileservice-rest/src/main/java/com/peach/fileservice/rest/advice/GlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1477 | 33 | 错误 | `class GlobalExceptionHandler header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-1478 | 33 | 错误 | `class GlobalExceptionHandler header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-1479 | 33 | 错误 | `class GlobalExceptionHandler 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-rest/src/main/java/com/peach/fileservice/rest/internal/FileController.java](peach-fileservice/peach-fileservice-rest/src/main/java/com/peach/fileservice/rest/internal/FileController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1502 | 42 | 错误 | `class FileController 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-rest/src/main/java/com/peach/fileservice/rest/internal/FileMultipartController.java](peach-fileservice/peach-fileservice-rest/src/main/java/com/peach/fileservice/rest/internal/FileMultipartController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1510 | 37 | 错误 | `class FileMultipartController 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/config/FileDomainProperties.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/config/FileDomainProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1516 | 19 | 错误 | `class FileDomainProperties 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/config/OpenApiConfig.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/config/OpenApiConfig.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1517 | 26 | 错误 | `class OpenApiConfig header keeps a retired javadoc tag` | 已改，规范头部标签与创建时间格式 |
| PC-1518 | 26 | 错误 | `class OpenApiConfig 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/dao/FileObjectDao.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/dao/FileObjectDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1520 | 21 | 错误 | `interface FileObjectDao 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/dao/FileRecordDao.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/dao/FileRecordDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1521 | 22 | 错误 | `interface FileRecordDao 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/dao/FileUploadSessionDao.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/dao/FileUploadSessionDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1522 | 20 | 错误 | `interface FileUploadSessionDao 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/proxy/ClamAVClientFactory.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/proxy/ClamAVClientFactory.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1532 | 17 | 错误 | `class ClamAVClientFactory 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/ICloudStorageInstanceService.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/ICloudStorageInstanceService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1534 | 24 | 错误 | `interface ICloudStorageInstanceService 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/IFileDomainService.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/IFileDomainService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1535 | 29 | 错误 | `interface IFileDomainService 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/AvatarPreview.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/AvatarPreview.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1536 | 22 | 错误 | `class AvatarPreview header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-1537 | 22 | 错误 | `class AvatarPreview 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/CloudStorageInstanceSupport.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/CloudStorageInstanceSupport.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1552 | 49 | 错误 | `class CloudStorageInstanceSupport 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/FileDeleteCleanupTask.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/FileDeleteCleanupTask.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1554 | 25 | 错误 | `class FileDeleteCleanupTask 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/FileDomainServiceImpl.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/FileDomainServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1555 | 107 | 错误 | `class FileDomainServiceImpl 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/FileUploadSessionCleanupTask.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/FileUploadSessionCleanupTask.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1589 | 25 | 错误 | `class FileUploadSessionCleanupTask 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/GatewayRateLimitRedisConfiguration.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/GatewayRateLimitRedisConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1665 | 32 | 错误 | `class GatewayRateLimitRedisConfiguration 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/GatewayRedisOperations.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/GatewayRedisOperations.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1668 | 16 | 错误 | `class GatewayRedisOperations 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/GatewaySaTokenAutoConfiguration.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/GatewaySaTokenAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1669 | 129 | 错误 | `class SaTokenDaoBindingPostProcessor header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-1670 | 129 | 错误 | `class SaTokenDaoBindingPostProcessor header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-1671 | 129 | 错误 | `class SaTokenDaoBindingPostProcessor 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/config/GatewayRedisProperties.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/config/GatewayRedisProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1677 | 28 | 错误 | `class GatewayRedisProperties 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-1678 | 157 | 错误 | `class SharedClient header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-1679 | 157 | 错误 | `class SharedClient header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-1680 | 157 | 错误 | `class SharedClient 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/filter/GatewayRateLimitGlobalFilter.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/filter/GatewayRateLimitGlobalFilter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1714 | 34 | 错误 | `class GatewayRateLimitGlobalFilter 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/config/GatewayRateLimitProperties.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/config/GatewayRateLimitProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1725 | 23 | 错误 | `class GatewayRateLimitProperties 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-1726 | 55 | 错误 | `enum FailureMode 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-1727 | 61 | 错误 | `class RuleProperties 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-1728 | 100 | 错误 | `class ScriptProperties 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/constant/GatewayRateLimitConstants.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/constant/GatewayRateLimitConstants.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1729 | 12 | 错误 | `class GatewayRateLimitConstants 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/model/MatchedRateLimitRule.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/model/MatchedRateLimitRule.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1736 | 13 | 错误 | `record MatchedRateLimitRule 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/model/RateLimitAlgorithm.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/model/RateLimitAlgorithm.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1737 | 12 | 错误 | `enum RateLimitAlgorithm 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/model/RateLimitCheckResult.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/model/RateLimitCheckResult.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1738 | 10 | 错误 | `record RateLimitCheckResult 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-1739 | 16 | 错误 | `enum Status 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/model/RateLimitConfigurationSnapshot.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/model/RateLimitConfigurationSnapshot.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1740 | 16 | 错误 | `record RateLimitConfigurationSnapshot 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/model/RateLimitDecision.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/model/RateLimitDecision.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1742 | 16 | 错误 | `record RateLimitDecision 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/model/RateLimitRule.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/model/RateLimitRule.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1743 | 13 | 错误 | `record RateLimitRule 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/model/RateLimitScope.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/model/RateLimitScope.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1744 | 10 | 错误 | `enum RateLimitScope 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/model/RateLimitScriptConfiguration.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/model/RateLimitScriptConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1745 | 17 | 错误 | `record RateLimitScriptConfiguration 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitLuaScriptValidator.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitLuaScriptValidator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1748 | 19 | 错误 | `class RateLimitLuaScriptValidator 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-1749 | 312 | 错误 | `enum TokenType 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-1750 | 319 | 错误 | `record Token 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-1751 | 322 | 错误 | `record ParsedArguments 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitRemoteScriptAddressValidator.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitRemoteScriptAddressValidator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1766 | 24 | 错误 | `class RateLimitRemoteScriptAddressValidator 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-1767 | 377 | 错误 | `record ValidatedTarget 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-1768 | 380 | 错误 | `record Cidr 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitScriptRepository.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitScriptRepository.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1789 | 41 | 错误 | `class RateLimitScriptRepository 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-1790 | 238 | 错误 | `record ScriptSnapshot 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitEnforcementService.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitEnforcementService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1801 | 34 | 错误 | `class RateLimitEnforcementService 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitKeyFactory.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitKeyFactory.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1810 | 20 | 错误 | `class RateLimitKeyFactory 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitMetrics.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitMetrics.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1814 | 25 | 错误 | `class RateLimitMetrics 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitRuleMatcher.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitRuleMatcher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1822 | 22 | 错误 | `class RateLimitRuleMatcher 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitRuleRegistry.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitRuleRegistry.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1825 | 36 | 错误 | `class RateLimitRuleRegistry 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitScriptLoader.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitScriptLoader.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1844 | 29 | 错误 | `class RateLimitScriptLoader 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RedisRateLimitExecutor.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RedisRateLimitExecutor.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1849 | 27 | 错误 | `class RedisRateLimitExecutor 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-1850 | 109 | 错误 | `record CachedScript 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/TrustedProxyClientIpResolver.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/TrustedProxyClientIpResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1855 | 27 | 错误 | `class TrustedProxyClientIpResolver 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-1856 | 180 | 错误 | `record IpNetwork 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/security/GatewayTokenContext.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/security/GatewayTokenContext.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1874 | 10 | 错误 | `record GatewayTokenContext 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/security/GatewayTokenContextResolver.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/security/GatewayTokenContextResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1875 | 23 | 错误 | `class GatewayTokenContextResolver 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/session/PeachSaSessionForJacksonCustomized.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/session/PeachSaSessionForJacksonCustomized.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1878 | 19 | 错误 | `class PeachSaSessionForJacksonCustomized 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/support/GatewayTranslations.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/support/GatewayTranslations.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1881 | 22 | 错误 | `class GatewayTranslations 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/GatewayRateLimitRedisConfigurationTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/GatewayRateLimitRedisConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1884 | 32 | 错误 | `class GatewayRateLimitRedisConfigurationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/filter/GatewayRateLimitGlobalFilterTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/filter/GatewayRateLimitGlobalFilterTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1890 | 35 | 错误 | `class GatewayRateLimitGlobalFilterTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/RateLimitFoundationTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/RateLimitFoundationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1895 | 31 | 错误 | `class RateLimitFoundationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/RateLimitRedisIntegrationTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/RateLimitRedisIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1907 | 53 | 错误 | `class RateLimitRedisIntegrationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-1908 | 232 | 错误 | `record TimedDecision 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/RedisTopologySmokeTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/RedisTopologySmokeTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1923 | 39 | 错误 | `class RedisTopologySmokeTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/script/RateLimitLuaScriptValidatorTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/script/RateLimitLuaScriptValidatorTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1928 | 20 | 错误 | `class RateLimitLuaScriptValidatorTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/script/RateLimitScriptRepositoryTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/script/RateLimitScriptRepositoryTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1934 | 39 | 错误 | `class RateLimitScriptRepositoryTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/NacosRateLimitRefreshIntegrationTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/NacosRateLimitRefreshIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1961 | 42 | 错误 | `class NacosRateLimitRefreshIntegrationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-1962 | 51 | 错误 | `class NacosContainer 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitEnforcementServiceTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitEnforcementServiceTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1971 | 40 | 错误 | `class RateLimitEnforcementServiceTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitKeyFactoryTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitKeyFactoryTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1984 | 22 | 错误 | `class RateLimitKeyFactoryTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitMetricsTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitMetricsTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1986 | 17 | 错误 | `class RateLimitMetricsTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitRuleRegistryTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitRuleRegistryTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1988 | 29 | 错误 | `class RateLimitRuleRegistryTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitRuntimeRefreshIntegrationTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitRuntimeRefreshIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2005 | 21 | 错误 | `class RateLimitRuntimeRefreshIntegrationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitScriptLoaderTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitScriptLoaderTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2009 | 28 | 错误 | `class RateLimitScriptLoaderTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/TrustedProxyClientIpResolverTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/TrustedProxyClientIpResolverTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2017 | 21 | 错误 | `class TrustedProxyClientIpResolverTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/security/GatewayTokenContextResolverTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/security/GatewayTokenContextResolverTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2023 | 24 | 错误 | `class GatewayTokenContextResolverTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-generator/peach-generator-launch/src/main/java/com/peach/generator/launch/PeachGeneratorApplication.java](peach-generator/peach-generator-launch/src/main/java/com/peach/generator/launch/PeachGeneratorApplication.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2033 | 43 | 错误 | `class PeachGeneratorApplication 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-generator/peach-generator-launch/src/main/java/com/peach/generator/launch/health/HealthController.java](peach-generator/peach-generator-launch/src/main/java/com/peach/generator/launch/health/HealthController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2035 | 25 | 错误 | `class HealthController 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-generator/peach-generator-rest/src/main/java/com/peach/generator/rest/advice/GlobalExceptionHandler.java](peach-generator/peach-generator-rest/src/main/java/com/peach/generator/rest/advice/GlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2037 | 33 | 错误 | `class GlobalExceptionHandler header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-2038 | 33 | 错误 | `class GlobalExceptionHandler header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-2039 | 33 | 错误 | `class GlobalExceptionHandler 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-message/peach-message-common/src/main/java/com/peach/message/common/enums/MessageEnum.java](peach-message/peach-message-common/src/main/java/com/peach/message/common/enums/MessageEnum.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2062 | 152 | 错误 | `enum SendStatus 说明仅重复类型名` | 已改，补充类型职责和头信息 |
| PC-2063 | 250 | 错误 | `enum WsPushMode 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-message/peach-message-entity/src/main/java/com/peach/message/qo/SiteMessageQO.java](peach-message/peach-message-entity/src/main/java/com/peach/message/qo/SiteMessageQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2066 | 23 | 错误 | `class SiteMessageQO header keeps a retired javadoc tag` | 已改，规范头部标签与创建时间格式 |

### [peach-message/peach-message-entity/src/main/java/com/peach/message/vo/SiteMessageVO.java](peach-message/peach-message-entity/src/main/java/com/peach/message/vo/SiteMessageVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2068 | 25 | 错误 | `class SiteMessageVO header keeps a retired javadoc tag` | 已改，规范头部标签与创建时间格式 |

### [peach-message/peach-message-launch/src/main/java/com/peach/message/launch/health/HealthController.java](peach-message/peach-message-launch/src/main/java/com/peach/message/launch/health/HealthController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2070 | 25 | 错误 | `class HealthController 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-message/peach-message-rest/src/main/java/com/peach/message/rest/advice/GlobalExceptionHandler.java](peach-message/peach-message-rest/src/main/java/com/peach/message/rest/advice/GlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2080 | 33 | 错误 | `class GlobalExceptionHandler header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-2081 | 33 | 错误 | `class GlobalExceptionHandler header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-2082 | 33 | 错误 | `class GlobalExceptionHandler 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-message/peach-message-service/src/main/java/com/peach/message/config/OpenApiConfig.java](peach-message/peach-message-service/src/main/java/com/peach/message/config/OpenApiConfig.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2107 | 25 | 错误 | `class OpenApiConfig header keeps a retired javadoc tag` | 已改，规范头部标签与创建时间格式 |
| PC-2108 | 25 | 错误 | `class OpenApiConfig 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/main/java/com/peach/mongo/log/MongoCommandText.java](peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/main/java/com/peach/mongo/log/MongoCommandText.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2123 | 74 | 错误 | `record Placeholder header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-2124 | 74 | 错误 | `record Placeholder header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-2125 | 74 | 错误 | `record Placeholder 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2126 | 209 | 错误 | `enum Scope 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/config/PeachOpenfeignProperties.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/config/PeachOpenfeignProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2177 | 107 | 错误 | `class NamedClientOptions 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-2178 | 115 | 错误 | `class RetryOptions 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-2179 | 135 | 错误 | `class SentinelOptions 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-2180 | 149 | 错误 | `class ExceptionOptions 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-2181 | 159 | 错误 | `class FallbackOptions 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/exception/PeachFeignException.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/exception/PeachFeignException.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2197 | 10 | 错误 | `class PeachFeignException 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/exception/PeachFeignRateLimitedException.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/exception/PeachFeignRateLimitedException.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2200 | 10 | 错误 | `class PeachFeignRateLimitedException 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/exception/PeachFeignRemoteException.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/exception/PeachFeignRemoteException.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2201 | 10 | 错误 | `class PeachFeignRemoteException 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/exception/PeachFeignTimeoutException.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/exception/PeachFeignTimeoutException.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2203 | 10 | 错误 | `class PeachFeignTimeoutException 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachFeignFallbackValidator.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachFeignFallbackValidator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2207 | 36 | 错误 | `class PeachFeignFallbackValidator 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachOpenfeignRequestInterceptor.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachOpenfeignRequestInterceptor.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2215 | 34 | 错误 | `class PeachOpenfeignRequestInterceptor 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2216 | 34 | 错误 | `class PeachOpenfeignRequestInterceptor header uses HTML` | 已改，整理为纯文本并保留类型参数说明 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachOpenfeignRetryer.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachOpenfeignRetryer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2227 | 17 | 错误 | `class PeachOpenfeignRetryer 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/test/java/com/peach/openfeign/autoconfigure/FeignBeanConditionStartupTest.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/test/java/com/peach/openfeign/autoconfigure/FeignBeanConditionStartupTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2233 | 19 | 错误 | `class FeignBeanConditionStartupTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/test/java/com/peach/openfeign/support/OpenFeignRetryPolicyTest.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/test/java/com/peach/openfeign/support/OpenFeignRetryPolicyTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2236 | 21 | 错误 | `class OpenFeignRetryPolicyTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-autoconfigure/src/main/java/com/peach/redis/autoconfigure/PeachRedisAutoConfiguration.java](peach-middleware/peach-redis/peach-redis-autoconfigure/src/main/java/com/peach/redis/autoconfigure/PeachRedisAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2250 | 51 | 错误 | `class PeachRedisAutoConfiguration 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-autoconfigure/src/main/java/com/peach/redis/autoconfigure/PeachRedisProperties.java](peach-middleware/peach-redis/peach-redis-autoconfigure/src/main/java/com/peach/redis/autoconfigure/PeachRedisProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2255 | 15 | 错误 | `class PeachRedisProperties 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2256 | 36 | 错误 | `class JedisPool 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-autoconfigure/src/test/java/com/peach/redis/autoconfigure/PeachRedisAutoConfigurationTest.java](peach-middleware/peach-redis/peach-redis-autoconfigure/src/test/java/com/peach/redis/autoconfigure/PeachRedisAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2257 | 24 | 错误 | `class PeachRedisAutoConfigurationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/config/CaffeineCacheConfig.java](peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/config/CaffeineCacheConfig.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2263 | 58 | 错误 | `enum CaffeineStrength 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/listener/CacheMessage.java](peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/listener/CacheMessage.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2266 | 27 | 错误 | `class SerializedForm 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/listener/CacheMessageCodec.java](peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/listener/CacheMessageCodec.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2269 | 16 | 错误 | `class CacheMessageCodec 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/test/java/com/peach/redis/listener/CacheResubscriptionTest.java](peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/test/java/com/peach/redis/listener/CacheResubscriptionTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2296 | 20 | 错误 | `class CacheResubscriptionTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/multicache/quickstart/example/ScopedCacheExample.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/multicache/quickstart/example/ScopedCacheExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2312 | 21 | 错误 | `class ScopedCacheExample 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/multicache/quickstart/example/ScopedCacheResolver.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/multicache/quickstart/example/ScopedCacheResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2315 | 19 | 错误 | `class ScopedCacheResolver 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/quickstart/PeachRedisQuickstartApplication.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/quickstart/PeachRedisQuickstartApplication.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2319 | 18 | 错误 | `class PeachRedisQuickstartApplication 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/quickstart/RedisOnlyDemoRunner.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/quickstart/RedisOnlyDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2320 | 21 | 错误 | `class RedisOnlyDemoRunner 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/multicache/quickstart/MultiCacheTwoClientServerIntegrationTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/multicache/quickstart/MultiCacheTwoClientServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2343 | 33 | 错误 | `class MultiCacheTwoClientServerIntegrationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/LegacyCodecCompatibilityServerIntegrationTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/LegacyCodecCompatibilityServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2358 | 38 | 错误 | `class LegacyCodecCompatibilityServerIntegrationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/RedisAclAuthenticationServerIntegrationTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/RedisAclAuthenticationServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2365 | 23 | 错误 | `class RedisAclAuthenticationServerIntegrationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/RedisOnlyCapabilityTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/RedisOnlyCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2368 | 32 | 错误 | `class RedisOnlyCapabilityTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/RedisOnlyServerIntegrationTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/RedisOnlyServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2372 | 30 | 错误 | `class RedisOnlyServerIntegrationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/RedisTopologyServerIntegrationTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/RedisTopologyServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2374 | 35 | 错误 | `class RedisTopologyServerIntegrationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/SentinelLiveClientFailoverServerIntegrationTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/SentinelLiveClientFailoverServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2376 | 33 | 错误 | `class SentinelLiveClientFailoverServerIntegrationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/stream/quickstart/RedisStreamRecoveryServerIntegrationTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/stream/quickstart/RedisStreamRecoveryServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2381 | 41 | 错误 | `class RedisStreamRecoveryServerIntegrationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/tool/quickstart/RedisToolServerIntegrationTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/tool/quickstart/RedisToolServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2406 | 36 | 错误 | `class RedisToolServerIntegrationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/tool/quickstart/RedisToolTopologyServerIntegrationTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/tool/quickstart/RedisToolTopologyServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2408 | 34 | 错误 | `class RedisToolTopologyServerIntegrationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/main/java/com/peach/redis/stream/RedisStreamLinstener.java](peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/main/java/com/peach/redis/stream/RedisStreamLinstener.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2413 | 18 | 错误 | `class RedisStreamLinstener 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/main/java/com/peach/redis/stream/RedisStreamPendingRecovery.java](peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/main/java/com/peach/redis/stream/RedisStreamPendingRecovery.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2415 | 43 | 错误 | `class RedisStreamPendingRecovery 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2416 | 270 | 错误 | `record DeadLetterTransferState 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2417 | 273 | 错误 | `record DeadLetterReference 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/main/java/com/peach/redis/stream/autoconfigure/RedisStreamRecoveryProperties.java](peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/main/java/com/peach/redis/stream/autoconfigure/RedisStreamRecoveryProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2427 | 18 | 错误 | `class RedisStreamRecoveryProperties 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/test/java/com/peach/redis/stream/RedisStreamLinstenerTest.java](peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/test/java/com/peach/redis/stream/RedisStreamLinstenerTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2431 | 19 | 错误 | `class RedisStreamLinstenerTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/test/java/com/peach/redis/stream/RedisStreamPendingRecoveryTest.java](peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/test/java/com/peach/redis/stream/RedisStreamPendingRecoveryTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2434 | 33 | 错误 | `class RedisStreamPendingRecoveryTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/main/java/com/peach/redis/tool/AbstractBaseRedisDao.java](peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/main/java/com/peach/redis/tool/AbstractBaseRedisDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2444 | 16 | 错误 | `class AbstractBaseRedisDao header uses HTML` | 已改，整理为纯文本并保留类型参数说明 |

### [peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/main/java/com/peach/redis/tool/RedisDao.java](peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/main/java/com/peach/redis/tool/RedisDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2445 | 25 | 错误 | `interface RedisDao 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/main/java/com/peach/redis/tool/RedisTextDao.java](peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/main/java/com/peach/redis/tool/RedisTextDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2454 | 22 | 错误 | `class RedisTextDao 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/test/java/com/peach/redis/common/tool/RedisDaoFailureSemanticsTest.java](peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/test/java/com/peach/redis/common/tool/RedisDaoFailureSemanticsTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2467 | 27 | 错误 | `class RedisDaoFailureSemanticsTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/core/BloomStatus.java](peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/core/BloomStatus.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2502 | 16 | 错误 | `class SegmentStatus 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-redission/peach-redission-common/src/main/java/com/peach/redission/common/LocalCacheLock.java](peach-middleware/peach-redission/peach-redission-common/src/main/java/com/peach/redission/common/LocalCacheLock.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2550 | 15 | 错误 | `class LocalCacheLock 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-common/src/test/java/com/peach/redission/common/RedissionDataHandleTest.java](peach-middleware/peach-redission/peach-redission-common/src/test/java/com/peach/redission/common/RedissionDataHandleTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2565 | 16 | 错误 | `class RedissionDataHandleTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-delayqueue-autoconfigure/src/main/java/com/peach/redission/delayqueue/autoconfigure/DelayQueueAutoConfiguration.java](peach-middleware/peach-redission/peach-redission-delayqueue-autoconfigure/src/main/java/com/peach/redission/delayqueue/autoconfigure/DelayQueueAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2567 | 30 | 错误 | `class DelayQueueAutoConfiguration 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-delayqueue-autoconfigure/src/main/java/com/peach/redission/delayqueue/autoconfigure/DelayQueueProperties.java](peach-middleware/peach-redission/peach-redission-delayqueue-autoconfigure/src/main/java/com/peach/redission/delayqueue/autoconfigure/DelayQueueProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2569 | 20 | 错误 | `class DelayQueueProperties 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-delayqueue-autoconfigure/src/main/java/com/peach/redission/delayqueue/context/DelayQueueContext.java](peach-middleware/peach-redission/peach-redission-delayqueue-autoconfigure/src/main/java/com/peach/redission/delayqueue/context/DelayQueueContext.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2571 | 23 | 错误 | `class DelayQueueContext 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-delayqueue-autoconfigure/src/main/java/com/peach/redission/delayqueue/core/RedisDelayQueue.java](peach-middleware/peach-redission/peach-redission-delayqueue-autoconfigure/src/main/java/com/peach/redission/delayqueue/core/RedisDelayQueue.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2572 | 47 | 错误 | `class RedisDelayQueue 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2573 | 81 | 错误 | `record ClaimedMessage header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-2574 | 81 | 错误 | `record ClaimedMessage header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-2575 | 81 | 错误 | `record ClaimedMessage 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2576 | 87 | 错误 | `record QueueStatus header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-2577 | 87 | 错误 | `record QueueStatus header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-2578 | 87 | 错误 | `record QueueStatus 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2579 | 93 | 错误 | `record LegacyQueueBacklog header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-2580 | 93 | 错误 | `record LegacyQueueBacklog header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-2581 | 93 | 错误 | `record LegacyQueueBacklog 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2582 | 99 | 错误 | `enum FailureOutcome 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-2583 | 103 | 错误 | `record LeasedMessage 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-redission/peach-redission-delayqueue-autoconfigure/src/main/java/com/peach/redission/delayqueue/event/DelayQueueInitHandler.java](peach-middleware/peach-redission/peach-redission-delayqueue-autoconfigure/src/main/java/com/peach/redission/delayqueue/event/DelayQueueInitHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2607 | 22 | 错误 | `class DelayQueueInitHandler 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-distributedlock-autoconfigure/src/main/java/com/peach/redission/distrbutedlock/DistributedLockAutoConfiguration.java](peach-middleware/peach-redission/peach-redission-distributedlock-autoconfigure/src/main/java/com/peach/redission/distrbutedlock/DistributedLockAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2608 | 34 | 错误 | `class DistributedLockAutoConfiguration 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-distributedlock-autoconfigure/src/main/java/com/peach/redission/distrbutedlock/annoation/DistrbutedLock.java](peach-middleware/peach-redission/peach-redission-distributedlock-autoconfigure/src/main/java/com/peach/redission/distrbutedlock/annoation/DistrbutedLock.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2609 | 21 | 错误 | `annotation DistrbutedLock 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-redission/peach-redission-distributedlock-autoconfigure/src/main/java/com/peach/redission/distrbutedlock/support/DistributedLockTemplate.java](peach-middleware/peach-redission/peach-redission-distributedlock-autoconfigure/src/main/java/com/peach/redission/distrbutedlock/support/DistributedLockTemplate.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2616 | 22 | 错误 | `class DistributedLockTemplate 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/bloomfilter/quickstart/example/BloomWarmupHandler.java](peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/bloomfilter/quickstart/example/BloomWarmupHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2628 | 24 | 错误 | `class BloomWarmupHandler 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/bloomfilter/quickstart/provider/CustomScalePolicy.java](peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/bloomfilter/quickstart/provider/CustomScalePolicy.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2637 | 12 | 错误 | `class CustomScalePolicy 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redisson/quickstart/PeachRedissonQuickstartApplication.java](peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redisson/quickstart/PeachRedissonQuickstartApplication.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2650 | 16 | 错误 | `class PeachRedissonQuickstartApplication 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redisson/quickstart/RedissonOnlyDemoRunner.java](peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redisson/quickstart/RedissonOnlyDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2651 | 19 | 错误 | `class RedissonOnlyDemoRunner 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/bloomfilter/quickstart/BloomSpiCapabilityTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/bloomfilter/quickstart/BloomSpiCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2662 | 23 | 错误 | `class BloomSpiCapabilityTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/bloomfilter/quickstart/BloomTwoClientServerIntegrationTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/bloomfilter/quickstart/BloomTwoClientServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2665 | 28 | 错误 | `class BloomTwoClientServerIntegrationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueCrashWorker.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueCrashWorker.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2671 | 24 | 错误 | `class DelayQueueCrashWorker 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueLifecycleLockTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueLifecycleLockTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2673 | 29 | 错误 | `class DelayQueueLifecycleLockTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueReliabilityTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueReliabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2675 | 32 | 错误 | `class DelayQueueReliabilityTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueServerIntegrationTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2682 | 50 | 错误 | `class DelayQueueServerIntegrationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/distributedlock/quickstart/DistributedLockContractTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/distributedlock/quickstart/DistributedLockContractTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2700 | 34 | 错误 | `class DistributedLockContractTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2701 | 37 | 错误 | `class Example 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/distributedlock/quickstart/DistributedLockerIsolationTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/distributedlock/quickstart/DistributedLockerIsolationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2705 | 19 | 错误 | `class DistributedLockerIsolationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redisson/quickstart/RedissonOnlyCapabilityTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redisson/quickstart/RedissonOnlyCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2711 | 26 | 错误 | `class RedissonOnlyCapabilityTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redisson/quickstart/RedissonOnlyServerIntegrationTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redisson/quickstart/RedissonOnlyServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2715 | 28 | 错误 | `class RedissonOnlyServerIntegrationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redisson/quickstart/RedissonTopologyServerIntegrationTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redisson/quickstart/RedissonTopologyServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2717 | 33 | 错误 | `class RedissonTopologyServerIntegrationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redission-repeat-autoconfigure/src/main/java/com/peach/redission/repeat/annoation/RepeatLimit.java](peach-middleware/peach-redission/peach-redission-repeat-autoconfigure/src/main/java/com/peach/redission/repeat/annoation/RepeatLimit.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2719 | 19 | 错误 | `annotation RepeatLimit 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-redission/peach-redission-repeat-autoconfigure/src/test/java/com/peach/redission/repeat/aspect/RepeatExecuteLimitAspectTest.java](peach-middleware/peach-redission/peach-redission-repeat-autoconfigure/src/test/java/com/peach/redission/repeat/aspect/RepeatExecuteLimitAspectTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2724 | 33 | 错误 | `class RepeatExecuteLimitAspectTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2725 | 69 | 错误 | `class AnnotatedExample 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-redission/peach-redisson-autoconfigure/src/main/java/com/peach/redisson/autoconfigure/PeachRedissonAutoConfiguration.java](peach-middleware/peach-redission/peach-redisson-autoconfigure/src/main/java/com/peach/redisson/autoconfigure/PeachRedissonAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2729 | 33 | 错误 | `class PeachRedissonAutoConfiguration 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-redission/peach-redisson-autoconfigure/src/main/java/com/peach/redisson/autoconfigure/PeachRedissonProperties.java](peach-middleware/peach-redission/peach-redisson-autoconfigure/src/main/java/com/peach/redisson/autoconfigure/PeachRedissonProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2735 | 23 | 错误 | `class PeachRedissonProperties 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2736 | 81 | 错误 | `class RedissonOptions header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-2737 | 81 | 错误 | `class RedissonOptions header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-2738 | 81 | 错误 | `class RedissonOptions 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2739 | 81 | 错误 | `class RedissonOptions header uses HTML` | 已改，整理为纯文本并保留类型参数说明 |

### [peach-middleware/peach-redission/peach-redisson-autoconfigure/src/test/java/com/peach/redisson/autoconfigure/PeachRedissonAutoConfigurationTest.java](peach-middleware/peach-redission/peach-redisson-autoconfigure/src/test/java/com/peach/redisson/autoconfigure/PeachRedissonAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2740 | 20 | 错误 | `class PeachRedissonAutoConfigurationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/annotation/MqConsumer.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/annotation/MqConsumer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2745 | 19 | 错误 | `annotation MqConsumer header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-2746 | 19 | 错误 | `annotation MqConsumer header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-2747 | 19 | 错误 | `annotation MqConsumer 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2748 | 19 | 错误 | `annotation MqConsumer header keeps a retired javadoc tag` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/annotation/MqEncrypted.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/annotation/MqEncrypted.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2749 | 17 | 错误 | `annotation MqEncrypted header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-2750 | 17 | 错误 | `annotation MqEncrypted header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-2751 | 17 | 错误 | `annotation MqEncrypted 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2752 | 17 | 错误 | `annotation MqEncrypted header keeps a retired javadoc tag` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/annotation/MqEvent.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/annotation/MqEvent.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2753 | 17 | 错误 | `annotation MqEvent header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-2754 | 17 | 错误 | `annotation MqEvent header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-2755 | 17 | 错误 | `annotation MqEvent 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2756 | 17 | 错误 | `annotation MqEvent header keeps a retired javadoc tag` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/annotation/MqTransaction.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/annotation/MqTransaction.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2757 | 17 | 错误 | `annotation MqTransaction header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-2758 | 17 | 错误 | `annotation MqTransaction header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-2759 | 17 | 错误 | `annotation MqTransaction 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2760 | 17 | 错误 | `annotation MqTransaction header keeps a retired javadoc tag` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/autoconfigure/PeachRocketAutoConfigure.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/autoconfigure/PeachRocketAutoConfigure.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2761 | 61 | 错误 | `class PeachRocketAutoConfigure 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/autoconfigure/PeachRocketOutboxAutoConfigure.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/autoconfigure/PeachRocketOutboxAutoConfigure.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2765 | 43 | 错误 | `class PeachRocketOutboxAutoConfigure 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/autoconfigure/PeachRocketProperties.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/autoconfigure/PeachRocketProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2768 | 31 | 错误 | `class PeachRocketProperties 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2769 | 349 | 错误 | `class Jdbc 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/codec/JacksonMqMessageCodec.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/codec/JacksonMqMessageCodec.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2771 | 19 | 错误 | `class JacksonMqMessageCodec 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/codec/MqMessageCodec.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/codec/MqMessageCodec.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2778 | 14 | 错误 | `interface MqMessageCodec 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/codec/SecureJacksonMqMessageCodec.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/codec/SecureJacksonMqMessageCodec.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2779 | 25 | 错误 | `class SecureJacksonMqMessageCodec 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/consumer/DynamicRocketMqConsumerRegistrar.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/consumer/DynamicRocketMqConsumerRegistrar.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2781 | 47 | 错误 | `class DynamicRocketMqConsumerRegistrar 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/consumer/MqConsumerAdmission.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/consumer/MqConsumerAdmission.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2787 | 19 | 错误 | `class MqConsumerAdmission 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/consumer/MqConsumerInvoker.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/consumer/MqConsumerInvoker.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2790 | 39 | 错误 | `class MqConsumerInvoker 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/context/DefaultMqHeaderResolver.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/context/DefaultMqHeaderResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2801 | 19 | 错误 | `class DefaultMqHeaderResolver 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqConsumeContext.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqConsumeContext.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2804 | 20 | 错误 | `record MqConsumeContext 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqConsumeMode.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqConsumeMode.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2805 | 10 | 错误 | `enum MqConsumeMode 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2806 | 10 | 错误 | `enum MqConsumeMode 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqDelay.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqDelay.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2807 | 14 | 错误 | `record MqDelay 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqDelayLevels.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqDelayLevels.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2810 | 14 | 错误 | `class MqDelayLevels 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqLocalTransactionState.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqLocalTransactionState.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2812 | 10 | 错误 | `enum MqLocalTransactionState 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqMessageEnvelope.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqMessageEnvelope.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2813 | 29 | 错误 | `record MqMessageEnvelope 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2814 | 29 | 错误 | `record MqMessageEnvelope header uses HTML` | 已改，整理为纯文本并保留类型参数说明 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqMessageHandler.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqMessageHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2818 | 11 | 错误 | `interface MqMessageHandler 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2819 | 11 | 错误 | `interface MqMessageHandler header uses HTML` | 已改，整理为纯文本并保留类型参数说明 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqMessageModel.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqMessageModel.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2820 | 10 | 错误 | `enum MqMessageModel 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqPublisher.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqPublisher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2821 | 12 | 错误 | `interface MqPublisher 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2822 | 12 | 错误 | `interface MqPublisher 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqSendOptions.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqSendOptions.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2823 | 20 | 错误 | `class MqSendOptions 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2824 | 95 | 错误 | `class Builder 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqSendResult.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqSendResult.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2827 | 18 | 错误 | `record MqSendResult 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2828 | 47 | 错误 | `class Builder header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-2829 | 47 | 错误 | `class Builder header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-2830 | 47 | 错误 | `class Builder 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqTransactionHandler.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqTransactionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2833 | 11 | 错误 | `interface MqTransactionHandler 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2834 | 11 | 错误 | `interface MqTransactionHandler header uses HTML` | 已改，整理为纯文本并保留类型参数说明 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/error/DefaultMqErrorHandler.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/error/DefaultMqErrorHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2835 | 15 | 错误 | `class DefaultMqErrorHandler 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/error/DefaultMqExceptionClassifier.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/error/DefaultMqExceptionClassifier.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2836 | 13 | 错误 | `class DefaultMqExceptionClassifier 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/error/MqErrorHandler.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/error/MqErrorHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2837 | 13 | 错误 | `interface MqErrorHandler 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/error/MqExceptionClassifier.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/error/MqExceptionClassifier.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2838 | 13 | 错误 | `interface MqExceptionClassifier 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2839 | 13 | 错误 | `interface MqExceptionClassifier 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/error/MqFailureAction.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/error/MqFailureAction.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2840 | 10 | 错误 | `enum MqFailureAction 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2841 | 10 | 错误 | `enum MqFailureAction 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/error/MqFailureRecorder.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/error/MqFailureRecorder.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2842 | 17 | 错误 | `interface MqFailureRecorder 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/exception/MqException.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/exception/MqException.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2844 | 10 | 错误 | `class MqException 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2845 | 10 | 错误 | `class MqException 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/idempotent/DefaultMqIdempotentKeyResolver.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/idempotent/DefaultMqIdempotentKeyResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2848 | 18 | 错误 | `class DefaultMqIdempotentKeyResolver 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/idempotent/InMemoryMqIdempotentStore.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/idempotent/InMemoryMqIdempotentStore.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2850 | 21 | 错误 | `class InMemoryMqIdempotentStore 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2851 | 153 | 错误 | `enum Status 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-2852 | 157 | 错误 | `record Record 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/idempotent/MqIdempotentClaim.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/idempotent/MqIdempotentClaim.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2857 | 12 | 错误 | `record MqIdempotentClaim 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2858 | 14 | 错误 | `enum Status 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/idempotent/MqIdempotentContext.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/idempotent/MqIdempotentContext.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2859 | 21 | 错误 | `record MqIdempotentContext 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/idempotent/MqIdempotentKeyResolver.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/idempotent/MqIdempotentKeyResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2860 | 13 | 错误 | `interface MqIdempotentKeyResolver 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/idempotent/MqIdempotentStore.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/idempotent/MqIdempotentStore.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2861 | 13 | 错误 | `interface MqIdempotentStore 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/metrics/MqMetrics.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/metrics/MqMetrics.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2862 | 13 | 错误 | `interface MqMetrics 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/metrics/MqMetricsGuard.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/metrics/MqMetricsGuard.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2864 | 16 | 错误 | `class MqMetricsGuard 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/DefaultMqOutboxPublisher.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/DefaultMqOutboxPublisher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2866 | 27 | 错误 | `class DefaultMqOutboxPublisher 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/DefaultMqOutboxReplayService.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/DefaultMqOutboxReplayService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2868 | 10 | 错误 | `class DefaultMqOutboxReplayService 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/InMemoryMqOutboxStore.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/InMemoryMqOutboxStore.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2869 | 28 | 错误 | `class InMemoryMqOutboxStore 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2870 | 261 | 错误 | `record Entry 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/MqOutboxDispatcher.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/MqOutboxDispatcher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2883 | 34 | 错误 | `class MqOutboxDispatcher 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/MqOutboxEvent.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/MqOutboxEvent.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2886 | 25 | 错误 | `record MqOutboxEvent 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/MqOutboxPublisher.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/MqOutboxPublisher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2887 | 12 | 错误 | `interface MqOutboxPublisher 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/MqOutboxReplayService.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/MqOutboxReplayService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2891 | 10 | 错误 | `interface MqOutboxReplayService 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/MqOutboxStatus.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/MqOutboxStatus.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2892 | 11 | 错误 | `enum MqOutboxStatus 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/MqOutboxStore.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/MqOutboxStore.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2893 | 15 | 错误 | `interface MqOutboxStore 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/producer/MqProducerAdmission.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/producer/MqProducerAdmission.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2894 | 18 | 错误 | `class MqProducerAdmission 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2895 | 83 | 错误 | `class Permit header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-2896 | 83 | 错误 | `class Permit header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-2897 | 83 | 错误 | `class Permit 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/producer/MqProducerMessageGuard.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/producer/MqProducerMessageGuard.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2899 | 22 | 错误 | `class MqProducerMessageGuard 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/producer/RocketMqPublisher.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/producer/RocketMqPublisher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2903 | 43 | 错误 | `class RocketMqPublisher 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/route/AnnotationMqRouteResolver.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/route/AnnotationMqRouteResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2910 | 24 | 错误 | `class AnnotationMqRouteResolver 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/route/MqRoute.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/route/MqRoute.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2916 | 15 | 错误 | `record MqRoute 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/route/MqRouteResolver.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/route/MqRouteResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2917 | 12 | 错误 | `interface MqRouteResolver 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/AesGcmMqPayloadEncryptor.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/AesGcmMqPayloadEncryptor.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2918 | 18 | 错误 | `class AesGcmMqPayloadEncryptor 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/ConfigMqKeyProvider.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/ConfigMqKeyProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2922 | 17 | 错误 | `class ConfigMqKeyProvider 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/ConfigurableMqEncryptionPolicy.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/ConfigurableMqEncryptionPolicy.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2923 | 15 | 错误 | `class ConfigurableMqEncryptionPolicy 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/MqEncryptionContext.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/MqEncryptionContext.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2924 | 17 | 错误 | `record MqEncryptionContext 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/MqEncryptionPolicy.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/MqEncryptionPolicy.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2925 | 10 | 错误 | `interface MqEncryptionPolicy 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/MqEncryptionResult.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/MqEncryptionResult.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2926 | 15 | 错误 | `record MqEncryptionResult 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/MqKeyProvider.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/MqKeyProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2928 | 10 | 错误 | `interface MqKeyProvider 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/MqPayloadEncryptor.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/MqPayloadEncryptor.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2929 | 10 | 错误 | `interface MqPayloadEncryptor 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/support/RocketMqNaming.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/support/RocketMqNaming.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2930 | 14 | 错误 | `class RocketMqNaming 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/topic/RocketMqTopicAdmin.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/topic/RocketMqTopicAdmin.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2931 | 44 | 错误 | `class RocketMqTopicAdmin 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/transaction/RocketMqTransactionMessageProducer.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/transaction/RocketMqTransactionMessageProducer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2934 | 62 | 错误 | `class RocketMqTransactionMessageProducer 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/codec/JacksonMqParameterizedPayloadTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/codec/JacksonMqParameterizedPayloadTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2953 | 21 | 错误 | `class JacksonMqParameterizedPayloadTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2954 | 37 | 错误 | `record Payload 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/codec/SecureJacksonMqGenericPayloadTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/codec/SecureJacksonMqGenericPayloadTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2956 | 23 | 错误 | `class SecureJacksonMqGenericPayloadTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2957 | 48 | 错误 | `record Payload 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/consumer/DynamicRocketMqConsumerRegistrarLifecycleTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/consumer/DynamicRocketMqConsumerRegistrarLifecycleTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2959 | 32 | 错误 | `class DynamicRocketMqConsumerRegistrarLifecycleTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2960 | 95 | 错误 | `class TestRegistrar 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-2961 | 116 | 错误 | `class FirstHandler 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-2962 | 123 | 错误 | `class SecondHandler 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/consumer/MqConsumerAdmissionTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/consumer/MqConsumerAdmissionTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2968 | 18 | 错误 | `class MqConsumerAdmissionTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/consumer/MqConsumerInvokerGenericPayloadTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/consumer/MqConsumerInvokerGenericPayloadTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2972 | 32 | 错误 | `class MqConsumerInvokerGenericPayloadTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2973 | 75 | 错误 | `record Payload 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-2974 | 78 | 错误 | `class ParentHandler 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-2975 | 81 | 错误 | `class PayloadHandler 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/idempotent/InMemoryMqIdempotentFenceTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/idempotent/InMemoryMqIdempotentFenceTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2980 | 16 | 错误 | `class InMemoryMqIdempotentFenceTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/idempotent/InMemoryMqIdempotentStoreTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/idempotent/InMemoryMqIdempotentStoreTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2983 | 22 | 错误 | `class InMemoryMqIdempotentStoreTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/metrics/MqMetricsGuardTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/metrics/MqMetricsGuardTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2986 | 20 | 错误 | `class MqMetricsGuardTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/outbox/InMemoryMqOutboxHardeningTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/outbox/InMemoryMqOutboxHardeningTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2989 | 29 | 错误 | `class InMemoryMqOutboxHardeningTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/outbox/InMemoryMqOutboxLifecycleTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/outbox/InMemoryMqOutboxLifecycleTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2994 | 24 | 错误 | `class InMemoryMqOutboxLifecycleTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-2995 | 85 | 错误 | `class MutableClock 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/outbox/InMemoryMqOutboxStoreStateTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/outbox/InMemoryMqOutboxStoreStateTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2999 | 22 | 错误 | `class InMemoryMqOutboxStoreStateTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-3000 | 59 | 错误 | `class MutableClock 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/outbox/MqOutboxDispatcherTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/outbox/MqOutboxDispatcherTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3004 | 36 | 错误 | `class MqOutboxDispatcherTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/producer/MqProducerAdmissionTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/producer/MqProducerAdmissionTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3014 | 17 | 错误 | `class MqProducerAdmissionTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/producer/MqProducerMessageGuardTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/producer/MqProducerMessageGuardTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3017 | 19 | 错误 | `class MqProducerMessageGuardTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/producer/RocketMqPublisherAdmissionTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/producer/RocketMqPublisherAdmissionTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3028 | 38 | 错误 | `class RocketMqPublisherAdmissionTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/producer/RocketMqPublisherBoundaryTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/producer/RocketMqPublisherBoundaryTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3033 | 37 | 错误 | `class RocketMqPublisherBoundaryTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/security/ConfigMqKeyProviderRotationTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/security/ConfigMqKeyProviderRotationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3038 | 19 | 错误 | `class ConfigMqKeyProviderRotationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/support/RocketMqNamingConsumerGroupTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/support/RocketMqNamingConsumerGroupTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3044 | 17 | 错误 | `class RocketMqNamingConsumerGroupTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/transaction/MqTransactionSendRegressionTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/transaction/MqTransactionSendRegressionTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3048 | 34 | 错误 | `class Handler 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/transaction/RocketMqTransactionLifecycleTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/transaction/RocketMqTransactionLifecycleTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3050 | 32 | 错误 | `class RocketMqTransactionLifecycleTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-3051 | 75 | 错误 | `class Handler 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3052 | 87 | 错误 | `class TestProducer 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-rocket/peach-rocket-jdbc/src/main/java/com/peach/rocket/jdbc/JdbcLocalTransactionVerifier.java](peach-middleware/peach-rocket/peach-rocket-jdbc/src/main/java/com/peach/rocket/jdbc/JdbcLocalTransactionVerifier.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3056 | 21 | 错误 | `class JdbcLocalTransactionVerifier 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-jdbc/src/main/java/com/peach/rocket/jdbc/PeachRocketJdbcAutoConfiguration.java](peach-middleware/peach-rocket/peach-rocket-jdbc/src/main/java/com/peach/rocket/jdbc/PeachRocketJdbcAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3078 | 34 | 错误 | `class PeachRocketJdbcAutoConfiguration 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-jdbc/src/test/java/com/peach/rocket/jdbc/JdbcMqOutboxSendOptionsTest.java](peach-middleware/peach-rocket/peach-rocket-jdbc/src/test/java/com/peach/rocket/jdbc/JdbcMqOutboxSendOptionsTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3081 | 29 | 错误 | `class JdbcMqOutboxSendOptionsTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-jdbc/src/test/java/com/peach/rocket/jdbc/JdbcMySqlIntegrationTest.java](peach-middleware/peach-rocket/peach-rocket-jdbc/src/test/java/com/peach/rocket/jdbc/JdbcMySqlIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3085 | 32 | 错误 | `class JdbcMySqlIntegrationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-jdbc/src/test/java/com/peach/rocket/jdbc/JdbcStoreHardeningTest.java](peach-middleware/peach-rocket/peach-rocket-jdbc/src/test/java/com/peach/rocket/jdbc/JdbcStoreHardeningTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3087 | 40 | 错误 | `class JdbcStoreHardeningTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-jdbc/src/test/java/com/peach/rocket/jdbc/PeachRocketJdbcAutoConfigurationTest.java](peach-middleware/peach-rocket/peach-rocket-jdbc/src/test/java/com/peach/rocket/jdbc/PeachRocketJdbcAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3091 | 20 | 错误 | `class PeachRocketJdbcAutoConfigurationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/dao/OrderDemoDao.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/dao/OrderDemoDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3098 | 23 | 错误 | `class OrderDemoDao 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/example/AdvancedPublishExample.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/example/AdvancedPublishExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3099 | 23 | 错误 | `class AdvancedPublishExample 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/example/OrderOutboxExample.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/example/OrderOutboxExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3103 | 23 | 错误 | `class OrderOutboxExample 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/example/OrderTransactionHandler.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/example/OrderTransactionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3105 | 25 | 错误 | `class OrderTransactionHandler 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/AdvancedPublishExampleTest.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/AdvancedPublishExampleTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3111 | 33 | 错误 | `class AdvancedPublishExampleTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/OrderOutboxTransactionTest.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/OrderOutboxTransactionTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3114 | 36 | 错误 | `class OrderOutboxTransactionTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |
| PC-3115 | 70 | 错误 | `class Scenario 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/RocketBrokerEndToEndTest.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/RocketBrokerEndToEndTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3117 | 32 | 错误 | `class RocketBrokerEndToEndTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/autoconfigure/PeachAuditAutoConfiguration.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/autoconfigure/PeachAuditAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3135 | 34 | 错误 | `class AuditContextRegistrar 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/config/PeachSaTokenProperties.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/config/PeachSaTokenProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3142 | 41 | 错误 | `class Dao 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3143 | 50 | 错误 | `class SessionStrategy 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3144 | 59 | 错误 | `class TokenStrategy 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3145 | 68 | 错误 | `class SameToken 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/test/java/com/peach/satoken/autoconfigure/PeachAuditAutoConfigurationTest.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/test/java/com/peach/satoken/autoconfigure/PeachAuditAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3189 | 14 | 错误 | `class PeachAuditAutoConfigurationTest 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3190 | 44 | 错误 | `class CustomAuditContextProvider 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/test/java/com/peach/satoken/autoconfigure/PeachSaTokenRedisFactoryCompatibilityTest.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/test/java/com/peach/satoken/autoconfigure/PeachSaTokenRedisFactoryCompatibilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3193 | 20 | 错误 | `class PeachSaTokenRedisFactoryCompatibilityTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/test/java/com/peach/satoken/dao/PeachSaTokenScanTest.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/test/java/com/peach/satoken/dao/PeachSaTokenScanTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3197 | 27 | 错误 | `class PeachSaTokenScanTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-satoken/peach-satoken-starter/src/test/java/com/peach/satoken/starter/SaTokenSearchServerIntegrationTest.java](peach-middleware/peach-satoken/peach-satoken-starter/src/test/java/com/peach/satoken/starter/SaTokenSearchServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3201 | 24 | 错误 | `class SaTokenSearchServerIntegrationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-satoken/peach-satoken-starter/src/test/java/com/peach/satoken/starter/SaTokenSearchTopologyServerIntegrationTest.java](peach-middleware/peach-satoken/peach-satoken-starter/src/test/java/com/peach/satoken/starter/SaTokenSearchTopologyServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3203 | 25 | 错误 | `class SaTokenSearchTopologyServerIntegrationTest 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-middleware/peach-satoken/peach-satoken-starter/src/test/java/com/peach/satoken/starter/SaTokenStarterTestApplication.java](peach-middleware/peach-satoken/peach-satoken-starter/src/test/java/com/peach/satoken/starter/SaTokenStarterTestApplication.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3205 | 19 | 错误 | `class SaTokenStarterTestApplication 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-monitor/peach-monitor-launch/src/main/java/com/peach/monitor/launch/PeachMonitorApplication.java](peach-monitor/peach-monitor-launch/src/main/java/com/peach/monitor/launch/PeachMonitorApplication.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3210 | 19 | 错误 | `class PeachMonitorApplication 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-monitor/peach-monitor-launch/src/main/java/com/peach/monitor/launch/health/HealthController.java](peach-monitor/peach-monitor-launch/src/main/java/com/peach/monitor/launch/health/HealthController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3211 | 28 | 错误 | `class HealthController 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-monitor/peach-monitor-openfeign-external/src/main/java/com/peach/monitor/openfeign/autoconfigure/PeachMonitorFeignAutoConfiguration.java](peach-monitor/peach-monitor-openfeign-external/src/main/java/com/peach/monitor/openfeign/autoconfigure/PeachMonitorFeignAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3213 | 25 | 错误 | `class PeachMonitorFeignAutoConfiguration 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-monitor/peach-monitor-rest/src/main/java/com/peach/monitor/rest/advice/GlobalExceptionHandler.java](peach-monitor/peach-monitor-rest/src/main/java/com/peach/monitor/rest/advice/GlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3214 | 33 | 错误 | `class GlobalExceptionHandler header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-3215 | 33 | 错误 | `class GlobalExceptionHandler header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-3216 | 33 | 错误 | `class GlobalExceptionHandler 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/config/OpenApiConfig.java](peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/config/OpenApiConfig.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3235 | 25 | 错误 | `class OpenApiConfig header keeps a retired javadoc tag` | 已改，规范头部标签与创建时间格式 |
| PC-3236 | 25 | 错误 | `class OpenApiConfig 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/impl/BrokerMetrics.java](peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/impl/BrokerMetrics.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3239 | 26 | 错误 | `class BrokerMetrics header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-3240 | 26 | 错误 | `class BrokerMetrics 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/impl/HostMetrics.java](peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/impl/HostMetrics.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3241 | 19 | 错误 | `class HostMetrics header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-3242 | 19 | 错误 | `class HostMetrics 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/impl/MysqlMetrics.java](peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/impl/MysqlMetrics.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3253 | 16 | 错误 | `class MysqlMetrics header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-3254 | 16 | 错误 | `class MysqlMetrics 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-scheduled/peach-scheduled-common/src/main/java/com/peach/scheduled/common/SyncStatus.java](peach-scheduled/peach-scheduled-common/src/main/java/com/peach/scheduled/common/SyncStatus.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3260 | 10 | 错误 | `enum SyncStatus 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-scheduled/peach-scheduled-rest/src/main/java/com/peach/scheduled/rest/advice/GlobalExceptionHandler.java](peach-scheduled/peach-scheduled-rest/src/main/java/com/peach/scheduled/rest/advice/GlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3313 | 33 | 错误 | `class GlobalExceptionHandler header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-3314 | 33 | 错误 | `class GlobalExceptionHandler header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-3315 | 33 | 错误 | `class GlobalExceptionHandler 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/statemachine/ExecutionStateMachineFactory.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/statemachine/ExecutionStateMachineFactory.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3419 | 11 | 错误 | `class ExecutionStateMachineFactory 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-setting/peach-setting-common/src/main/java/com/peach/setting/common/enums/DictItemGroup.java](peach-setting/peach-setting-common/src/main/java/com/peach/setting/common/enums/DictItemGroup.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3466 | 12 | 错误 | `interface InsertGroup 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3467 | 14 | 错误 | `interface DeleteGroup 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3468 | 16 | 错误 | `interface UpdatetGroup 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-setting/peach-setting-common/src/main/java/com/peach/setting/common/enums/DictTypeGroup.java](peach-setting/peach-setting-common/src/main/java/com/peach/setting/common/enums/DictTypeGroup.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3469 | 12 | 错误 | `interface InsertGroup 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3470 | 14 | 错误 | `interface DeleteGroup 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3471 | 16 | 错误 | `interface UpdatetGroup 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-setting/peach-setting-common/src/main/java/com/peach/setting/common/enums/IpWhitelistGroup.java](peach-setting/peach-setting-common/src/main/java/com/peach/setting/common/enums/IpWhitelistGroup.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3472 | 12 | 错误 | `interface InsertGroup 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3473 | 14 | 错误 | `interface DeleteGroup 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3474 | 16 | 错误 | `interface UpdatetGroup 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-setting/peach-setting-common/src/main/java/com/peach/setting/common/enums/LanguageGroup.java](peach-setting/peach-setting-common/src/main/java/com/peach/setting/common/enums/LanguageGroup.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3475 | 12 | 错误 | `interface InsertGroup 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3476 | 14 | 错误 | `interface DeleteGroup 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3477 | 16 | 错误 | `interface UpdatetGroup 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-setting/peach-setting-common/src/main/java/com/peach/setting/common/enums/MultiMessageGroup.java](peach-setting/peach-setting-common/src/main/java/com/peach/setting/common/enums/MultiMessageGroup.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3478 | 12 | 错误 | `interface InsertGroup 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3479 | 14 | 错误 | `interface DeleteGroup 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3480 | 16 | 错误 | `interface UpdatetGroup 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-setting/peach-setting-common/src/main/java/com/peach/setting/common/enums/NoticeGroup.java](peach-setting/peach-setting-common/src/main/java/com/peach/setting/common/enums/NoticeGroup.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3481 | 12 | 错误 | `interface InsertGroup 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3482 | 14 | 错误 | `interface DeleteGroup 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3483 | 16 | 错误 | `interface UpdatetGroup 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3484 | 18 | 错误 | `interface PublishGroup 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-setting/peach-setting-common/src/main/java/com/peach/setting/common/enums/ValueSetGroup.java](peach-setting/peach-setting-common/src/main/java/com/peach/setting/common/enums/ValueSetGroup.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3497 | 9 | 错误 | `interface ValueSetGroup header keeps a retired javadoc tag` | 已改，规范头部标签与创建时间格式 |
| PC-3498 | 9 | 错误 | `interface ValueSetGroup 说明仅重复类型名` | 已改，补充类型职责和头信息 |
| PC-3499 | 11 | 错误 | `interface InsertGroup 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3500 | 13 | 错误 | `interface DeleteGroup 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3501 | 15 | 错误 | `interface UpdatetGroup 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-setting/peach-setting-common/src/main/java/com/peach/setting/common/enums/ValueSetItemGroup.java](peach-setting/peach-setting-common/src/main/java/com/peach/setting/common/enums/ValueSetItemGroup.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3502 | 12 | 错误 | `interface InsertGroup 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3503 | 14 | 错误 | `interface DeleteGroup 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3504 | 16 | 错误 | `interface UpdatetGroup 缺少类型说明` | 已改，补充类型职责和头信息 |

### [peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/SiteMessageQO.java](peach-setting/peach-setting-entity/src/main/java/com/peach/setting/qo/SiteMessageQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3514 | 23 | 错误 | `class SiteMessageQO header keeps a retired javadoc tag` | 已改，规范头部标签与创建时间格式 |

### [peach-setting/peach-setting-entity/src/main/java/com/peach/setting/vo/DictTypeVO.java](peach-setting/peach-setting-entity/src/main/java/com/peach/setting/vo/DictTypeVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3518 | 25 | 错误 | `class DictTypeVO header keeps a retired javadoc tag` | 已改，规范头部标签与创建时间格式 |

### [peach-setting/peach-setting-entity/src/main/java/com/peach/setting/vo/SiteMessageVO.java](peach-setting/peach-setting-entity/src/main/java/com/peach/setting/vo/SiteMessageVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3519 | 25 | 错误 | `class SiteMessageVO header keeps a retired javadoc tag` | 已改，规范头部标签与创建时间格式 |

### [peach-setting/peach-setting-entity/src/main/java/com/peach/setting/vo/ValueSetItemVO.java](peach-setting/peach-setting-entity/src/main/java/com/peach/setting/vo/ValueSetItemVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3520 | 25 | 错误 | `class ValueSetItemVO header keeps a retired javadoc tag` | 已改，规范头部标签与创建时间格式 |

### [peach-setting/peach-setting-entity/src/main/java/com/peach/setting/vo/ValueSetVO.java](peach-setting/peach-setting-entity/src/main/java/com/peach/setting/vo/ValueSetVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3521 | 25 | 错误 | `class ValueSetVO header keeps a retired javadoc tag` | 已改，规范头部标签与创建时间格式 |

### [peach-setting/peach-setting-openfeign-external/src/main/java/com/peach/setting/openfeign/autoconfigure/PeachSettingFeignAutoConfiguration.java](peach-setting/peach-setting-openfeign-external/src/main/java/com/peach/setting/openfeign/autoconfigure/PeachSettingFeignAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3531 | 25 | 错误 | `class PeachSettingFeignAutoConfiguration 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-setting/peach-setting-rest/src/main/java/com/peach/setting/rest/advice/GlobalExceptionHandler.java](peach-setting/peach-setting-rest/src/main/java/com/peach/setting/rest/advice/GlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3532 | 33 | 错误 | `class GlobalExceptionHandler header must use @Author Mr Shu` | 已改，规范头部标签与创建时间格式 |
| PC-3533 | 33 | 错误 | `class GlobalExceptionHandler header must use @Version 1.0.0` | 已改，规范头部标签与创建时间格式 |
| PC-3534 | 33 | 错误 | `class GlobalExceptionHandler 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-setting/peach-setting-service/src/main/java/com/peach/setting/config/OpenApiConfig.java](peach-setting/peach-setting-service/src/main/java/com/peach/setting/config/OpenApiConfig.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3552 | 25 | 错误 | `class OpenApiConfig header keeps a retired javadoc tag` | 已改，规范头部标签与创建时间格式 |
| PC-3553 | 25 | 错误 | `class OpenApiConfig 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-setting/peach-setting-service/src/main/java/com/peach/setting/dao/IpWhitelistDao.java](peach-setting/peach-setting-service/src/main/java/com/peach/setting/dao/IpWhitelistDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3556 | 19 | 错误 | `interface IpWhitelistDao 说明仅重复类型名` | 已改，补充类型职责和头信息 |

### [peach-setting/peach-setting-service/src/main/java/com/peach/setting/service/impl/ValueSetResolver.java](peach-setting/peach-setting-service/src/main/java/com/peach/setting/service/impl/ValueSetResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3565 | 47 | 错误 | `class OptionCatalog 创建时间格式不完整` | 已改，规范头部标签与创建时间格式 |

### [peach-setting/peach-setting-service/src/main/java/com/peach/setting/service/support/TransactionUtils.java](peach-setting/peach-setting-service/src/main/java/com/peach/setting/service/support/TransactionUtils.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3572 | 6 | 错误 | `class TransactionUtils 缺少类型说明` | 已改，补充类型职责和头信息 |
| PC-3573 | 22 | 错误 | `class AfterCommitSynchronization 缺少类型说明` | 已改，补充类型职责和头信息 |
<a id="batch-10"></a>
## 10 说明常量作用或将字段解释移至 Schema

规则 `javadoc.constant`


### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/UserProfileWriter.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/UserProfileWriter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0240 | 32 | 错误 | `constant MAX_AVATAR_HISTORY 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/constant/CaptchaConst.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/constant/CaptchaConst.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0407 | 16 | 错误 | `constant CAPTCHA_SUFFIX 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/constant/CaptchaPropertiesConst.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/constant/CaptchaPropertiesConst.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0408 | 45 | 错误 | `constant CAPTCHA_FONT_STYLE 缺少注释` | 已改，补充常量用途 |
| PC-0409 | 46 | 错误 | `constant CAPTCHA_FONT_SIZE 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/factory/CaptchaServiceFactory.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/factory/CaptchaServiceFactory.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0410 | 33 | 错误 | `constant PROVIDERS 缺少注释` | 已改，补充常量用途 |
| PC-0411 | 35 | 错误 | `constant INSTANCES 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/AbstractCacheService.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/AbstractCacheService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0428 | 37 | 错误 | `constant DEFAULT_FONT_FILE 缺少注释` | 已改，补充常量用途 |
| PC-0429 | 39 | 错误 | `constant MEMORY_CACHE_TYPE 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/KnowledgeCaptchaServiceImpl.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/KnowledgeCaptchaServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0443 | 37 | 错误 | `constant IMAGE_WIDTH 缺少注释` | 已改，补充常量用途 |
| PC-0444 | 39 | 错误 | `constant IMAGE_HEIGHT 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/RotatePuzzleCaptchaServiceImpl.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/RotatePuzzleCaptchaServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0446 | 35 | 错误 | `constant ANGLE_ATTRIBUTE 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/TextCaptchaServiceImpl.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/TextCaptchaServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0447 | 37 | 错误 | `constant IMAGE_WIDTH 缺少注释` | 已改，补充常量用途 |
| PC-0448 | 39 | 错误 | `constant IMAGE_HEIGHT 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/cache/MemoryCaptchaCacheService.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/cache/MemoryCaptchaCacheService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0454 | 21 | 错误 | `constant DEFAULT_MAX_ENTRIES 缺少注释` | 已改，补充常量用途 |
| PC-0455 | 22 | 错误 | `constant MAX_VALUE_LENGTH 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/cache/RedisCaptchaCacheService.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/cache/RedisCaptchaCacheService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0456 | 22 | 错误 | `constant INCREMENT_SCRIPT 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/util/AesUtil.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/util/AesUtil.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0462 | 25 | 错误 | `constant ALGORITHM 缺少注释` | 已改，补充常量用途 |
| PC-0463 | 27 | 错误 | `constant GCM_IV_LENGTH 缺少注释` | 已改，补充常量用途 |
| PC-0464 | 29 | 错误 | `constant GCM_TAG_LENGTH 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/util/CaptchaImageUtil.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/util/CaptchaImageUtil.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0476 | 35 | 错误 | `constant DEFAULT_IMAGE_COUNT 缺少注释` | 已改，补充常量用途 |
| PC-0477 | 37 | 错误 | `constant IMAGES_SUFFIX 缺少注释` | 已改，补充常量用途 |
| PC-0478 | 39 | 错误 | `constant PATH_SEPARATOR 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-captcha/peach-captcha-quickstart/src/main/java/com/peach/captcha/quickstart/example/CaptchaCheckExample.java](peach-component/peach-captcha/peach-captcha-quickstart/src/main/java/com/peach/captcha/quickstart/example/CaptchaCheckExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0495 | 31 | 错误 | `constant WRONG_ANSWER 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-captcha/peach-captcha-quickstart/src/main/java/com/peach/captcha/quickstart/example/CaptchaGenerateExample.java](peach-component/peach-captcha/peach-captcha-quickstart/src/main/java/com/peach/captcha/quickstart/example/CaptchaGenerateExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0496 | 23 | 错误 | `constant TEXT_TYPE 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-code/peach-code-autoconfigure/src/main/java/com/peach/code/autoconfigure/PeachCodeGenerator.java](peach-component/peach-code/peach-code-autoconfigure/src/main/java/com/peach/code/autoconfigure/PeachCodeGenerator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0520 | 31 | 错误 | `constant SAFE_PART 缺少注释` | 已改，补充常量用途 |
| PC-0521 | 32 | 错误 | `constant TIME_FORMAT 缺少注释` | 已改，补充常量用途 |
| PC-0522 | 33 | 错误 | `constant RULE_SELECT_SQL 缺少注释` | 已改，补充常量用途 |
| PC-0523 | 35 | 错误 | `constant LEDGER_MAX_SQL 缺少注释` | 已改，补充常量用途 |
| PC-0524 | 37 | 错误 | `constant RULE_UPDATE_SQL 缺少注释` | 已改，补充常量用途 |
| PC-0525 | 40 | 错误 | `constant LEDGER_INSERT_SQL 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-code/peach-code-autoconfigure/src/main/java/com/peach/code/autoconfigure/RedisCodeSequenceCoordinator.java](peach-component/peach-code/peach-code-autoconfigure/src/main/java/com/peach/code/autoconfigure/RedisCodeSequenceCoordinator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0527 | 24 | 错误 | `constant ALLOCATE 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-code/peach-code-autoconfigure/src/test/java/com/peach/code/autoconfigure/MysqlCodeConcurrentIntegrationTest.java](peach-component/peach-code/peach-code-autoconfigure/src/test/java/com/peach/code/autoconfigure/MysqlCodeConcurrentIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0549 | 46 | 错误 | `constant MYSQL 缺少注释` | 已改，补充常量用途 |
| PC-0550 | 55 | 错误 | `constant REDIS 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-code/peach-code-autoconfigure/src/test/java/com/peach/code/autoconfigure/RedisCodeCoordinationIntegrationTest.java](peach-component/peach-code/peach-code-autoconfigure/src/test/java/com/peach/code/autoconfigure/RedisCodeCoordinationIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0554 | 29 | 错误 | `constant REDIS 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-code/peach-code-quickstart/src/main/java/com/peach/code/quickstart/example/SequentialCodeExample.java](peach-component/peach-code/peach-code-quickstart/src/main/java/com/peach/code/quickstart/example/SequentialCodeExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0556 | 20 | 错误 | `constant CODE_TYPE 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-code/peach-code-quickstart/src/test/java/com/peach/code/quickstart/generator/InMemoryCodeGenerator.java](peach-component/peach-code/peach-code-quickstart/src/test/java/com/peach/code/quickstart/generator/InMemoryCodeGenerator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0567 | 24 | 错误 | `constant SAFE_PART 缺少注释` | 已改，补充常量用途 |
| PC-0568 | 26 | 错误 | `constant DEFAULT_WIDTH 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/Idempotency/SimpleIdempotencyStore.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/Idempotency/SimpleIdempotencyStore.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0577 | 31 | 错误 | `constant DEFAULT_MAX_ENTRIES 缺少注释` | 已改，补充常量用途 |
| PC-0578 | 33 | 错误 | `constant DEFAULT_RETENTION 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/build/MimeMessageBuilder.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/build/MimeMessageBuilder.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0590 | 39 | 错误 | `constant HTML_UTF8_CONTENT_TYPE 缺少注释` | 已改，补充常量用途 |
| PC-0591 | 41 | 错误 | `constant UTF8_CHARSET 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/constant/EmailConstant.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/constant/EmailConstant.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0592 | 16 | 错误 | `constant DEFAULT_MAX_ATTEMPTS 缺少注释` | 已改，补充常量用途 |
| PC-0593 | 18 | 错误 | `constant DEFAULT_BASE_DELAY_MILLIS 缺少注释` | 已改，补充常量用途 |
| PC-0594 | 20 | 错误 | `constant DEFAULT_DURATION_MILLIS 缺少注释` | 已改，补充常量用途 |
| PC-0595 | 22 | 错误 | `constant DEFAULT_FAILED_MESSAGE 缺少注释` | 已改，补充常量用途 |
| PC-0596 | 24 | 错误 | `constant MAIL_STMP_AUTH 缺少注释` | 已改，补充常量用途 |
| PC-0597 | 26 | 错误 | `constant DEFAULT_MAIL_STMP_AUTH 缺少注释` | 已改，补充常量用途 |
| PC-0598 | 28 | 错误 | `constant MAIL_STMP_HOST 缺少注释` | 已改，补充常量用途 |
| PC-0599 | 30 | 错误 | `constant MAIL_STMP_PORT 缺少注释` | 已改，补充常量用途 |
| PC-0600 | 32 | 错误 | `constant MAIL_STMP_SSL_ENABLE 缺少注释` | 已改，补充常量用途 |
| PC-0601 | 34 | 错误 | `constant DEFAULT_MAIL_STMP_SSL_ENABLE 缺少注释` | 已改，补充常量用途 |
| PC-0602 | 36 | 错误 | `constant MAIL_STMP_STARTTLS_ENABLE 缺少注释` | 已改，补充常量用途 |
| PC-0603 | 38 | 错误 | `constant DEFAULT_MAIL_STMP_STARTTLS_ENABLE 缺少注释` | 已改，补充常量用途 |
| PC-0604 | 40 | 错误 | `constant MAIL_STMP_CONNECTIONTIMEOUT 缺少注释` | 已改，补充常量用途 |
| PC-0605 | 42 | 错误 | `constant DEFAULT_MAIL_STMP_CONNECTIONTIMEOUT 缺少注释` | 已改，补充常量用途 |
| PC-0606 | 44 | 错误 | `constant MAIL_STMP_TIMEOUT 缺少注释` | 已改，补充常量用途 |
| PC-0607 | 46 | 错误 | `constant DEFAULT_MAIL_STMP_TIMEOUT 缺少注释` | 已改，补充常量用途 |
| PC-0608 | 48 | 错误 | `constant MAIL_STMP_WRITETIMEOUE 缺少注释` | 已改，补充常量用途 |
| PC-0609 | 50 | 错误 | `constant DEFAULT_MAIL_STMP_WRITETIMEOUE 缺少注释` | 已改，补充常量用途 |
| PC-0610 | 52 | 错误 | `constant TEMPLATES_PATH 缺少注释` | 已改，补充常量用途 |
| PC-0611 | 54 | 错误 | `constant TEMPLATES_ENCODING 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/retry/SimpleRetryPolicy.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/retry/SimpleRetryPolicy.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0624 | 16 | 错误 | `constant MAX_RETRY_DELAY_MILLIS 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/service/EmailSendService.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/service/EmailSendService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0630 | 39 | 错误 | `constant MAX_CONCURRENT_AUTO_SENDS 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/smtp/SmtpConnections.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/smtp/SmtpConnections.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0636 | 18 | 错误 | `constant PROVIDER 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/smtp/ThreadSmtpConnectionProvider.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/smtp/ThreadSmtpConnectionProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0639 | 21 | 错误 | `constant SEPARATOR_COLON 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/example/AttachmentEmailExample.java](peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/example/AttachmentEmailExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0669 | 28 | 错误 | `constant GUIDE_BYTES 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-email/peach-email-quickstart/src/test/java/com/peach/email/quickstart/config/MockEmailTransportConfiguration.java](peach-component/peach-email/peach-email-quickstart/src/test/java/com/peach/email/quickstart/config/MockEmailTransportConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0693 | 28 | 错误 | `constant PROVIDER_NAME 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-initialize/peach-initialize-autoconfigure/src/main/java/com/peach/initialize/constant/InitializeHandlerType.java](peach-component/peach-initialize/peach-initialize-autoconfigure/src/main/java/com/peach/initialize/constant/InitializeHandlerType.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0696 | 16 | 错误 | `constant APP_INITIALIZING_BEAN 缺少注释` | 已改，补充常量用途 |
| PC-0697 | 18 | 错误 | `constant APP_COMMAND_LINE_RUNNER 缺少注释` | 已改，补充常量用途 |
| PC-0698 | 20 | 错误 | `constant APP_POSTCNSTRUCT 缺少注释` | 已改，补充常量用途 |
| PC-0699 | 22 | 错误 | `constant APP_EVENT_LISTENER 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-initialize/peach-initialize-quickstart/src/main/java/com/peach/initialize/quickstart/status/InitializeStatus.java](peach-component/peach-initialize/peach-initialize-quickstart/src/main/java/com/peach/initialize/quickstart/status/InitializeStatus.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0714 | 22 | 错误 | `constant HANDLER_CACHE_WARMUP 缺少注释` | 已改，补充常量用途 |
| PC-0715 | 24 | 错误 | `constant HANDLER_RESOURCE_CHECK 缺少注释` | 已改，补充常量用途 |
| PC-0716 | 26 | 错误 | `constant WARMUP_PAYLOAD 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/interceptor/SqlCostInterceptor.java](peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/interceptor/SqlCostInterceptor.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0740 | 47 | 错误 | `constant DEFAULT_MAX_SQL_LOG_LENGTH 缺少注释` | 已改，补充常量用途 |
| PC-0741 | 48 | 错误 | `constant HARD_MAX_SQL_LOG_LENGTH 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/sql/ExecutableSqlRenderer.java](peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/sql/ExecutableSqlRenderer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0744 | 29 | 错误 | `constant DATE_TIME 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-scheduler/peach-scheduler-autoconfigure/src/main/java/com/peach/scheduler/runtime/DefaultPeachJobExecutor.java](peach-component/peach-scheduler/peach-scheduler-autoconfigure/src/main/java/com/peach/scheduler/runtime/DefaultPeachJobExecutor.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0831 | 40 | 错误 | `constant SCHEDULER_EXECUTOR_GROUP 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-scheduler/peach-scheduler-provider-quartz/src/main/java/com/peach/scheduler/quartz/QuartzSchedulingProvider.java](peach-component/peach-scheduler/peach-scheduler-provider-quartz/src/main/java/com/peach/scheduler/quartz/QuartzSchedulingProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0899 | 50 | 错误 | `constant CAPABILITIES 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/scheduler/quickstart/example/ExecutorOrchestrationExample.java](peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/scheduler/quickstart/example/ExecutorOrchestrationExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0930 | 30 | 错误 | `constant TIMEOUT_MS 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/manager/impl/DefaultCloudStorageManagerService.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/manager/impl/DefaultCloudStorageManagerService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0970 | 49 | 错误 | `constant DIRECTORY_PLACEHOLDER_FILE 缺少注释` | 已改，补充常量用途 |
| PC-0971 | 51 | 错误 | `constant DIRECTORY_DELETE_BATCH_SIZE 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/provider/MinioStorageProvider.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/provider/MinioStorageProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1111 | 73 | 错误 | `constant UNKNOWN_LENGTH_PART_SIZE 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/spi/support/StorageProviderSupport.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/spi/support/StorageProviderSupport.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1125 | 59 | 错误 | `constant LIST_PAGE_SIZE 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-storage/peach-store-quickstart/src/main/java/com/peach/storage/quickstart/runner/StorageDemoRunner.java](peach-component/peach-storage/peach-store-quickstart/src/main/java/com/peach/storage/quickstart/runner/StorageDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1189 | 31 | 错误 | `constant PUT_GET_KEY 缺少注释` | 已改，补充常量用途 |
| PC-1190 | 32 | 错误 | `constant HEAD_KEY 缺少注释` | 已改，补充常量用途 |
| PC-1191 | 33 | 错误 | `constant DELETE_KEY 缺少注释` | 已改，补充常量用途 |
| PC-1192 | 34 | 错误 | `constant PUT_GET_PAYLOAD 缺少注释` | 已改，补充常量用途 |
| PC-1193 | 35 | 错误 | `constant HEAD_PAYLOAD 缺少注释` | 已改，补充常量用途 |
| PC-1194 | 36 | 错误 | `constant DELETE_PAYLOAD 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-storage/peach-store-quickstart/src/test/java/com/peach/storage/quickstart/StorageCapabilityTest.java](peach-component/peach-storage/peach-store-quickstart/src/test/java/com/peach/storage/quickstart/StorageCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1200 | 31 | 错误 | `constant PUT_GET_KEY 缺少注释` | 已改，补充常量用途 |
| PC-1201 | 32 | 错误 | `constant HEAD_KEY 缺少注释` | 已改，补充常量用途 |
| PC-1202 | 33 | 错误 | `constant DELETE_KEY 缺少注释` | 已改，补充常量用途 |
| PC-1203 | 34 | 错误 | `constant PUT_GET_PAYLOAD 缺少注释` | 已改，补充常量用途 |
| PC-1204 | 35 | 错误 | `constant HEAD_PAYLOAD 缺少注释` | 已改，补充常量用途 |
| PC-1205 | 36 | 错误 | `constant DELETE_PAYLOAD 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/autoconfigure/VirtualExecutorBeanDefinitionRegistrar.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/autoconfigure/VirtualExecutorBeanDefinitionRegistrar.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1224 | 37 | 错误 | `constant BEAN_SUFFIX 缺少注释` | 已改，补充常量用途 |
| PC-1225 | 38 | 错误 | `constant GROUP_NAME 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/concurrency/PermitLedger.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/concurrency/PermitLedger.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1239 | 23 | 错误 | `constant ADMISSION 缺少注释` | 已改，补充常量用途 |
| PC-1240 | 24 | 错误 | `constant EXECUTION 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/registry/VirtualExecutorRegistry.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/registry/VirtualExecutorRegistry.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1312 | 35 | 错误 | `constant DEFAULT_SHUTDOWN_AWAIT 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/example/VirtualCancelExample.java](peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/example/VirtualCancelExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1344 | 23 | 错误 | `constant AWAIT_SECONDS 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/example/VirtualGroupSubmitExample.java](peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/example/VirtualGroupSubmitExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1349 | 23 | 错误 | `constant GROUP 缺少注释` | 已改，补充常量用途 |
| PC-1350 | 25 | 错误 | `constant AWAIT_SECONDS 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/example/VirtualRejectExample.java](peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/example/VirtualRejectExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1358 | 25 | 错误 | `constant GROUP 缺少注释` | 已改，补充常量用途 |
| PC-1359 | 27 | 错误 | `constant AWAIT_SECONDS 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/runner/VirtualThreadDemoRunner.java](peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/runner/VirtualThreadDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1363 | 27 | 错误 | `constant DEMO_PAYLOAD 缺少注释` | 已改，补充常量用途 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/test/java/com/peach/virtualthread/quickstart/VirtualThreadCapabilityTest.java](peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/test/java/com/peach/virtualthread/quickstart/VirtualThreadCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1369 | 23 | 错误 | `constant PAYLOAD 缺少注释` | 已改，补充常量用途 |

### [peach-database/src/test/java/com/peach/database/PeachDatabaseMigrationTest.java](peach-database/src/test/java/com/peach/database/PeachDatabaseMigrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1376 | 47 | 错误 | `constant schemas 缺少注释` | 已改，补充常量用途 |

### [peach-fileservice/peach-fileservice-common/src/main/java/com/peach/fileservice/common/FileApiConstant.java](peach-fileservice/peach-fileservice-common/src/main/java/com/peach/fileservice/common/FileApiConstant.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1377 | 12 | 错误 | `constant INTERNAL_PREFIX 缺少注释` | 已改，补充常量用途 |
| PC-1378 | 13 | 错误 | `constant INTERNAL_TOOLS_PREFIX 缺少注释` | 已改，补充常量用途 |
| PC-1379 | 14 | 错误 | `constant INTERNAL_STORAGE_PREFIX 缺少注释` | 已改，补充常量用途 |
| PC-1380 | 15 | 错误 | `constant INTERNAL_STORAGE_INSTANCE_PREFIX 缺少注释` | 已改，补充常量用途 |
| PC-1381 | 16 | 错误 | `constant INTERNAL_STORAGE_BROWSER_PREFIX 缺少注释` | 已改，补充常量用途 |
| PC-1382 | 18 | 错误 | `constant EXTERNAL_PREFIX 缺少注释` | 已改，补充常量用途 |
| PC-1383 | 19 | 错误 | `constant EXTERNAL_UPLOAD 缺少注释` | 已改，补充常量用途 |
| PC-1384 | 20 | 错误 | `constant EXTERNAL_SHA256 缺少注释` | 已改，补充常量用途 |
| PC-1385 | 21 | 错误 | `constant EXTERNAL_FILE_ID 缺少注释` | 已改，补充常量用途 |
| PC-1386 | 22 | 错误 | `constant EXTERNAL_FILE_URL 缺少注释` | 已改，补充常量用途 |

### [peach-fileservice/peach-fileservice-common/src/main/java/com/peach/fileservice/common/FileDomainConstant.java](peach-fileservice/peach-fileservice-common/src/main/java/com/peach/fileservice/common/FileDomainConstant.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1391 | 17 | 错误 | `constant SYSTEM_OPERATOR 缺少注释` | 已改，补充常量用途 |
| PC-1392 | 18 | 错误 | `constant DEFAULT_FILE_NAME 缺少注释` | 已改，补充常量用途 |
| PC-1393 | 19 | 错误 | `constant DEFAULT_BIZ_TYPE 缺少注释` | 已改，补充常量用途 |
| PC-1394 | 20 | 错误 | `constant DEFAULT_CONTENT_TYPE 缺少注释` | 已改，补充常量用途 |
| PC-1395 | 21 | 错误 | `constant OBJECT_KEY_SEPARATOR 缺少注释` | 已改，补充常量用途 |
| PC-1396 | 22 | 错误 | `constant OBJECT_KEY_DATE_PATTERN 缺少注释` | 已改，补充常量用途 |
| PC-1397 | 23 | 错误 | `constant BIZ_TYPE_ALLOWED_PATTERN 缺少注释` | 已改，补充常量用途 |
| PC-1398 | 24 | 错误 | `constant DIGEST_SHA256_ALGORITHM 缺少注释` | 已改，补充常量用途 |
| PC-1399 | 25 | 错误 | `constant DIGEST_MD5_ALGORITHM 缺少注释` | 已改，补充常量用途 |
| PC-1400 | 26 | 错误 | `constant BUFFER_SIZE 缺少注释` | 已改，补充常量用途 |
| PC-1401 | 33 | 错误 | `constant NO 缺少注释` | 已改，补充常量用途 |
| PC-1402 | 34 | 错误 | `constant YES 缺少注释` | 已改，补充常量用途 |
| PC-1403 | 42 | 错误 | `constant UPLOAD_PENDING 缺少注释` | 已改，补充常量用途 |
| PC-1404 | 43 | 错误 | `constant ACTIVE 缺少注释` | 已改，补充常量用途 |
| PC-1405 | 44 | 错误 | `constant DELETED 缺少注释` | 已改，补充常量用途 |
| PC-1406 | 45 | 错误 | `constant UPLOAD_FAILED 缺少注释` | 已改，补充常量用途 |
| PC-1407 | 53 | 错误 | `constant UPLOADING 缺少注释` | 已改，补充常量用途 |
| PC-1408 | 54 | 错误 | `constant ACTIVE 缺少注释` | 已改，补充常量用途 |
| PC-1409 | 55 | 错误 | `constant DELETE_PENDING 缺少注释` | 已改，补充常量用途 |
| PC-1410 | 56 | 错误 | `constant DELETED 缺少注释` | 已改，补充常量用途 |
| PC-1411 | 57 | 错误 | `constant UPLOAD_FAILED 缺少注释` | 已改，补充常量用途 |
| PC-1412 | 65 | 错误 | `constant INITIATED 缺少注释` | 已改，补充常量用途 |
| PC-1413 | 66 | 错误 | `constant UPLOADING 缺少注释` | 已改，补充常量用途 |
| PC-1414 | 67 | 错误 | `constant COMPLETED 缺少注释` | 已改，补充常量用途 |
| PC-1415 | 68 | 错误 | `constant ABORTED 缺少注释` | 已改，补充常量用途 |
| PC-1416 | 69 | 错误 | `constant EXPIRED 缺少注释` | 已改，补充常量用途 |
| PC-1417 | 70 | 错误 | `constant FAILED 缺少注释` | 已改，补充常量用途 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/dto/CloudStorageListDTO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/dto/CloudStorageListDTO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1424 | 37 | 错误 | `field path has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1425 | 46 | 错误 | `field recursive has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1426 | 58 | 错误 | `field maxKeys has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1427 | 69 | 错误 | `field continuationToken has javadoc` | 已改，将字段含义整合至 Schema |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/qo/CloudStorageInstanceQO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/qo/CloudStorageInstanceQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1436 | 39 | 错误 | `field instanceName has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1437 | 55 | 错误 | `field storeType has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1438 | 70 | 错误 | `field enabled has javadoc` | 已改，将字段含义整合至 Schema |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/CloudStorageObjectNodeVO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/CloudStorageObjectNodeVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1443 | 43 | 错误 | `field name has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1444 | 53 | 错误 | `field path has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1445 | 64 | 错误 | `field objectKey has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1446 | 75 | 错误 | `field directory has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1447 | 86 | 错误 | `field size has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1448 | 97 | 错误 | `field etag has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1449 | 107 | 错误 | `field lastModified has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1450 | 119 | 错误 | `field contentType has javadoc` | 已改，将字段含义整合至 Schema |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/CloudStorageObjectPageVO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/CloudStorageObjectPageVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1451 | 34 | 错误 | `field instanceId has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1452 | 41 | 错误 | `field bucketName has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1453 | 48 | 错误 | `field prefix has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1454 | 56 | 错误 | `field path has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1455 | 64 | 错误 | `field truncated has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1456 | 72 | 错误 | `field nextContinuationToken has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1457 | 80 | 错误 | `field commonPrefixes has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1458 | 88 | 错误 | `field items has javadoc` | 已改，将字段含义整合至 Schema |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/CloudStorageUploadVO.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/vo/CloudStorageUploadVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1460 | 39 | 错误 | `field providerName has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1461 | 50 | 错误 | `field bucketName has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1462 | 61 | 错误 | `field objectKey has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1463 | 71 | 错误 | `field size has javadoc` | 已改，将字段含义整合至 Schema |
| PC-1464 | 86 | 错误 | `field url has javadoc` | 已改，将字段含义整合至 Schema |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/proxy/ClamAVClient.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/proxy/ClamAVClient.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1529 | 29 | 错误 | `constant CHUNK_SIZE 缺少注释` | 已改，补充常量用途 |
| PC-1530 | 30 | 错误 | `constant DEFAULT_TIMEOUT 缺少注释` | 已改，补充常量用途 |
| PC-1531 | 31 | 错误 | `constant PONG_REPLY_LEN 缺少注释` | 已改，补充常量用途 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/AvatarPreview.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/AvatarPreview.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1539 | 24 | 错误 | `constant MAX_BYTES 缺少注释` | 已改，补充常量用途 |
| PC-1540 | 25 | 错误 | `constant EDGE 缺少注释` | 已改，补充常量用途 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/CloudStorageInstanceSupport.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/CloudStorageInstanceSupport.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1553 | 84 | 错误 | `constant EXTRA_MAP_TYPE 缺少注释` | 已改，补充常量用途 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/FileDomainServiceImpl.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/FileDomainServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1584 | 109 | 错误 | `constant DATE_TIME_FORMATTER 缺少注释` | 已改，补充常量用途 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/UploadPolicy.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/UploadPolicy.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1592 | 14 | 错误 | `constant MAX_BYTES 缺少注释` | 已改，补充常量用途 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/exception/GatewayGlobalExceptionHandler.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/exception/GatewayGlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1710 | 52 | 错误 | `constant FALLBACK_ERROR_BYTES 缺少注释` | 已改，补充常量用途 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/filter/GatewayRateLimitGlobalFilter.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/filter/GatewayRateLimitGlobalFilter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1720 | 36 | 错误 | `constant FILTER_ORDER 缺少注释` | 已改，补充常量用途 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/constant/GatewayRateLimitConstants.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/constant/GatewayRateLimitConstants.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1730 | 14 | 错误 | `constant REDIS_KEY_PREFIX 缺少注释` | 已改，补充常量用途 |
| PC-1731 | 16 | 错误 | `constant TOKEN_SESSION_ORG_ID 缺少注释` | 已改，补充常量用途 |
| PC-1732 | 18 | 错误 | `constant RATE_LIMIT_LIMIT_HEADER 缺少注释` | 已改，补充常量用途 |
| PC-1733 | 20 | 错误 | `constant RATE_LIMIT_REMAINING_HEADER 缺少注释` | 已改，补充常量用途 |
| PC-1734 | 22 | 错误 | `constant RATE_LIMIT_RESET_HEADER 缺少注释` | 已改，补充常量用途 |
| PC-1735 | 24 | 错误 | `constant RETRY_AFTER_HEADER 缺少注释` | 已改，补充常量用途 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitLuaScriptValidator.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitLuaScriptValidator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1762 | 21 | 错误 | `constant KEYED_REDIS_COMMANDS 缺少注释` | 已改，补充常量用途 |
| PC-1763 | 32 | 错误 | `constant FORBIDDEN_GLOBALS 缺少注释` | 已改，补充常量用途 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitRemoteScriptAddressValidator.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitRemoteScriptAddressValidator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1784 | 26 | 错误 | `constant BLOCKED_METADATA_HOSTS 缺少注释` | 已改，补充常量用途 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitEnforcementService.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitEnforcementService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1808 | 43 | 错误 | `constant CONFIGURATION_ATTRIBUTE 缺少注释` | 已改，补充常量用途 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitMetrics.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitMetrics.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1819 | 29 | 错误 | `constant SCRIPT_RELOAD_METRIC 缺少注释` | 已改，补充常量用途 |
| PC-1820 | 31 | 错误 | `constant SCRIPT_RELOAD_SUCCESS 缺少注释` | 已改，补充常量用途 |
| PC-1821 | 33 | 错误 | `constant SCRIPT_RELOAD_FAILURE 缺少注释` | 已改，补充常量用途 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitRuleRegistry.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitRuleRegistry.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1836 | 38 | 错误 | `constant MAX_BURST_CAPACITY 缺少注释` | 已改，补充常量用途 |
| PC-1837 | 40 | 错误 | `constant MAX_SLIDING_LOG_LIMIT 缺少注释` | 已改，补充常量用途 |
| PC-1838 | 42 | 错误 | `constant MAX_SLIDING_LOG_COST 缺少注释` | 已改，补充常量用途 |
| PC-1839 | 44 | 错误 | `constant MAX_MATCHED_RULES_PER_REQUEST 缺少注释` | 已改，补充常量用途 |
| PC-1840 | 46 | 错误 | `constant MAX_WINDOW_MILLIS 缺少注释` | 已改，补充常量用途 |
| PC-1841 | 48 | 错误 | `constant MAX_RULE_COUNT 缺少注释` | 已改，补充常量用途 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/TrustedProxyClientIpResolver.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/TrustedProxyClientIpResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1866 | 29 | 错误 | `constant MAX_FORWARDED_HOPS 缺少注释` | 已改，补充常量用途 |
| PC-1867 | 31 | 错误 | `constant X_FORWARDED_FOR_HEADER 缺少注释` | 已改，补充常量用途 |
| PC-1868 | 33 | 错误 | `constant IP_LITERAL_PATTERN 缺少注释` | 已改，补充常量用途 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/security/GatewayTokenContextResolver.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/security/GatewayTokenContextResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1877 | 25 | 错误 | `constant EXCHANGE_ATTRIBUTE 缺少注释` | 已改，补充常量用途 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/support/GatewayTranslations.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/support/GatewayTranslations.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1883 | 24 | 错误 | `constant ATTRIBUTE 缺少注释` | 已改，补充常量用途 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/RateLimitRedisIntegrationTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/RateLimitRedisIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1922 | 58 | 错误 | `constant REDIS 缺少注释` | 已改，补充常量用途 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/script/RateLimitLuaScriptValidatorTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/script/RateLimitLuaScriptValidatorTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1933 | 22 | 错误 | `constant SCRIPT_NAMES 缺少注释` | 已改，补充常量用途 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/NacosRateLimitRefreshIntegrationTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/NacosRateLimitRefreshIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1968 | 44 | 错误 | `constant DATA_ID 缺少注释` | 已改，补充常量用途 |
| PC-1969 | 46 | 错误 | `constant GROUP 缺少注释` | 已改，补充常量用途 |
| PC-1970 | 49 | 错误 | `constant NACOS 缺少注释` | 已改，补充常量用途 |

### [peach-message/peach-message-common/src/main/java/com/peach/message/common/MessageCategoryConfig.java](peach-message/peach-message-common/src/main/java/com/peach/message/common/MessageCategoryConfig.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2055 | 16 | 错误 | `constant MESSAGE_TYPES 缺少注释` | 已改，补充常量用途 |
| PC-2056 | 22 | 错误 | `constant ANNOUNCEMENT_TYPES 缺少注释` | 已改，补充常量用途 |
| PC-2057 | 29 | 错误 | `constant TODO_TYPES 缺少注释` | 已改，补充常量用途 |

### [peach-message/peach-message-common/src/main/java/com/peach/message/common/MessageConst.java](peach-message/peach-message-common/src/main/java/com/peach/message/common/MessageConst.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2058 | 16 | 错误 | `constant MODULE_CODE 缺少注释` | 已改，补充常量用途 |
| PC-2059 | 18 | 错误 | `constant WEBSOCKET_ENDPOINT 缺少注释` | 已改，补充常量用途 |
| PC-2060 | 20 | 错误 | `constant WEBSOCKET_REDIS_TOPIC 缺少注释` | 已改，补充常量用途 |
| PC-2061 | 22 | 错误 | `constant DEFAULT_WEBSOCKET_CHANNEL 缺少注释` | 已改，补充常量用途 |

### [peach-message/peach-message-rest/src/main/java/com/peach/message/rest/internal/MessageController.java](peach-message/peach-message-rest/src/main/java/com/peach/message/rest/internal/MessageController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2104 | 42 | 错误 | `constant USER_NOT_LOGGED_IN_MESSAGE 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/main/java/com/peach/mongo/MongoService.java](peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/main/java/com/peach/mongo/MongoService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2122 | 26 | 错误 | `constant DEFAULT_MAX_MATERIALIZED_DOCUMENTS 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/main/java/com/peach/mongo/log/MongoCommandText.java](peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/main/java/com/peach/mongo/log/MongoCommandText.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2133 | 33 | 错误 | `constant USER_VALUE_KEYS 缺少注释` | 已改，补充常量用途 |
| PC-2134 | 43 | 错误 | `constant USER_DOCUMENT_ARRAY_KEYS 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-mongo/peach-mongo-quickstart/src/main/java/com/peach/mongo/quickstart/example/AuditLogPageDeleteExample.java](peach-middleware/peach-mongo/peach-mongo-quickstart/src/main/java/com/peach/mongo/quickstart/example/AuditLogPageDeleteExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2153 | 29 | 错误 | `constant COLLECTION 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-mongo/peach-mongo-quickstart/src/main/java/com/peach/mongo/quickstart/example/AuditLogUpdateExample.java](peach-middleware/peach-mongo/peach-mongo-quickstart/src/main/java/com/peach/mongo/quickstart/example/AuditLogUpdateExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2156 | 26 | 错误 | `constant COLLECTION 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-mongo/peach-mongo-quickstart/src/main/java/com/peach/mongo/quickstart/example/AuditLogWriteQueryExample.java](peach-middleware/peach-mongo/peach-mongo-quickstart/src/main/java/com/peach/mongo/quickstart/example/AuditLogWriteQueryExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2158 | 26 | 错误 | `constant COLLECTION 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-mongo/peach-mongo-quickstart/src/main/java/com/peach/mongo/quickstart/runner/MongoDemoRunner.java](peach-middleware/peach-mongo/peach-mongo-quickstart/src/main/java/com/peach/mongo/quickstart/runner/MongoDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2162 | 30 | 错误 | `constant WRITE_ACTOR 缺少注释` | 已改，补充常量用途 |
| PC-2163 | 31 | 错误 | `constant UPDATE_ACTOR 缺少注释` | 已改，补充常量用途 |
| PC-2164 | 32 | 错误 | `constant PAGE_ACTOR 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-mongo/peach-mongo-quickstart/src/test/java/com/peach/mongo/quickstart/MongoCapabilityTest.java](peach-middleware/peach-mongo/peach-mongo-quickstart/src/test/java/com/peach/mongo/quickstart/MongoCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2169 | 36 | 错误 | `constant MONGO 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/constant/PeachOpenfeignConstants.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/constant/PeachOpenfeignConstants.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2183 | 20 | 错误 | `constant HEADER_REQUEST_ID 缺少注释` | 已改，补充常量用途 |
| PC-2184 | 22 | 错误 | `constant HEADER_AUTHORIZATION 缺少注释` | 已改，补充常量用途 |
| PC-2185 | 24 | 错误 | `constant HEADER_RELAY_AUTHORIZATION 缺少注释` | 已改，补充常量用途 |
| PC-2186 | 26 | 错误 | `constant MAX_REQUEST_ID_LENGTH 缺少注释` | 已改，补充常量用途 |
| PC-2187 | 28 | 错误 | `constant MAX_AUTHORIZATION_LENGTH 缺少注释` | 已改，补充常量用途 |
| PC-2188 | 30 | 错误 | `constant MAX_SAME_TOKEN_LENGTH 缺少注释` | 已改，补充常量用途 |
| PC-2189 | 32 | 错误 | `constant DEFAULT_RETRY_READ_METHODS 缺少注释` | 已改，补充常量用途 |
| PC-2190 | 37 | 错误 | `constant DEFAULT_RETRYABLE_STATUSES 缺少注释` | 已改，补充常量用途 |
| PC-2191 | 43 | 错误 | `constant DEFAULT_RETRYABLE_EXCEPTIONS 缺少注释` | 已改，补充常量用途 |
| PC-2192 | 50 | 错误 | `constant DEFAULT_PRODUCTION_PROFILES 缺少注释` | 已改，补充常量用途 |
| PC-2193 | 56 | 错误 | `constant MESSAGE_UPLOAD_TOO_LARGE 缺少注释` | 已改，补充常量用途 |
| PC-2194 | 58 | 错误 | `constant MESSAGE_SERVICE_UNAVAILABLE_SUFFIX 缺少注释` | 已改，补充常量用途 |
| PC-2195 | 60 | 错误 | `constant MESSAGE_SERVICE_DEGRADED_PREFIX 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/constant/MultiCacheConstant.java](peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/constant/MultiCacheConstant.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2264 | 16 | 错误 | `constant CACHE_MESSAGE_TOPIC 缺少注释` | 已改，补充常量用途 |
| PC-2265 | 18 | 错误 | `constant REDIS_KEY_SEPARATOR 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/listener/CacheMessageCodec.java](peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/listener/CacheMessageCodec.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2272 | 18 | 错误 | `constant OBJECT_MAPPER 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/manager/MultiCacheManagerService.java](peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/manager/MultiCacheManagerService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2292 | 28 | 错误 | `constant DEFAULT_CACHE_NAME 缺少注释` | 已改，补充常量用途 |
| PC-2293 | 30 | 错误 | `constant ASYNC_CLEAR_GROUP 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/multicache/quickstart/example/ProductAnnotationCacheExample.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/multicache/quickstart/example/ProductAnnotationCacheExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2306 | 23 | 错误 | `constant CACHE_NAME 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/multicache/quickstart/example/ProductManagerCacheExample.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/multicache/quickstart/example/ProductManagerCacheExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2311 | 25 | 错误 | `constant CACHE_NAME 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/multicache/quickstart/example/ScopedCacheResolver.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/multicache/quickstart/example/ScopedCacheResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2316 | 21 | 错误 | `constant SCOPES 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/tool/quickstart/example/RedisToolOperationsExample.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/tool/quickstart/example/RedisToolOperationsExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2334 | 31 | 错误 | `constant TTL 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/multicache/quickstart/MulticacheCapabilityTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/multicache/quickstart/MulticacheCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2357 | 49 | 错误 | `constant REDIS 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/RedisOnlyCapabilityTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/RedisOnlyCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2371 | 35 | 错误 | `constant REDIS 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/stream/quickstart/RedisStreamCapabilityTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/stream/quickstart/RedisStreamCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2380 | 37 | 错误 | `constant REDIS 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/tool/quickstart/RedisToolCapabilityTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/tool/quickstart/RedisToolCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2399 | 94 | 错误 | `constant REDIS 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/main/java/com/peach/redis/stream/RedisStreamPendingRecovery.java](peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/main/java/com/peach/redis/stream/RedisStreamPendingRecovery.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2424 | 45 | 错误 | `constant ORIGINAL_FIELD_PREFIX 缺少注释` | 已改，补充常量用途 |
| PC-2425 | 46 | 错误 | `constant ORIGINAL_FIELDS_MARKER 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/main/java/com/peach/redis/stream/constant/RedisStreamContant.java](peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/main/java/com/peach/redis/stream/constant/RedisStreamContant.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2428 | 16 | 错误 | `constant GROUP 缺少注释` | 已改，补充常量用途 |
| PC-2429 | 18 | 错误 | `constant BROADCAST 缺少注释` | 已改，补充常量用途 |
| PC-2430 | 20 | 错误 | `constant REDIS_STREAM_PREFIX 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/test/java/com/peach/redis/stream/RedisStreamPendingRecoveryTest.java](peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/test/java/com/peach/redis/stream/RedisStreamPendingRecoveryTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2442 | 35 | 错误 | `constant STREAM 缺少注释` | 已改，补充常量用途 |
| PC-2443 | 36 | 错误 | `constant GROUP 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/main/java/com/peach/redis/tool/RedisDaoImpl.java](peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/main/java/com/peach/redis/tool/RedisDaoImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2449 | 45 | 错误 | `constant REDIS_CLUSTER_MODE 缺少注释` | 已改，补充常量用途 |
| PC-2450 | 47 | 错误 | `constant DEFAULT_SCAN_MAX_RESULTS 缺少注释` | 已改，补充常量用途 |
| PC-2451 | 49 | 错误 | `constant DEFAULT_SCAN_TIMEOUT_MILLIS 缺少注释` | 已改，补充常量用途 |
| PC-2452 | 51 | 错误 | `constant SCAN_BATCH_MAX_HINT 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/main/java/com/peach/redis/tool/RedisTextDao.java](peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/main/java/com/peach/redis/tool/RedisTextDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2464 | 23 | 错误 | `constant REPLACE_SET 缺少注释` | 已改，补充常量用途 |
| PC-2465 | 28 | 错误 | `constant UPDATE_EXISTING_HASH 缺少注释` | 已改，补充常量用途 |
| PC-2466 | 33 | 错误 | `constant REPLACE_HASH 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/constant/KeyConstant.java](peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/constant/KeyConstant.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2476 | 16 | 错误 | `constant SEGMENT_KEY 缺少注释` | 已改，补充常量用途 |
| PC-2477 | 18 | 错误 | `constant LOCK_KEY 缺少注释` | 已改，补充常量用途 |
| PC-2478 | 20 | 错误 | `constant SEGMENT_NAME_KEY 缺少注释` | 已改，补充常量用途 |
| PC-2479 | 22 | 错误 | `constant SEGMENT_COUNT_KEY 缺少注释` | 已改，补充常量用途 |
| PC-2480 | 24 | 错误 | `constant CAPACITY_MAP_KEY 缺少注释` | 已改，补充常量用途 |
| PC-2481 | 26 | 错误 | `constant FPP_MAP_KEY 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/constant/SpiConstant.java](peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/constant/SpiConstant.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2482 | 21 | 错误 | `constant CODEC_SPI_NAME 缺少注释` | 已改，补充常量用途 |
| PC-2483 | 23 | 错误 | `constant KEY_NAMING_SPI_NAME 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/spi/CodecProvider.java](peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/spi/CodecProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2520 | 33 | 错误 | `constant INSTANCE 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-common/src/main/java/com/peach/redission/common/AbstractLockInfoHandle.java](peach-middleware/peach-redission/peach-redission-common/src/main/java/com/peach/redission/common/AbstractLockInfoHandle.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2549 | 20 | 错误 | `constant LOCK_PREFIX_NAME 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-common/src/main/java/com/peach/redission/common/LocalCacheLock.java](peach-middleware/peach-redission/peach-redission-common/src/main/java/com/peach/redission/common/LocalCacheLock.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2553 | 17 | 错误 | `constant LOCK_STRIPES 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-delayqueue-autoconfigure/src/main/java/com/peach/redission/delayqueue/autoconfigure/DelayQueueProperties.java](peach-middleware/peach-redission/peach-redission-delayqueue-autoconfigure/src/main/java/com/peach/redission/delayqueue/autoconfigure/DelayQueueProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2570 | 22 | 错误 | `constant PREFIX 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-delayqueue-autoconfigure/src/main/java/com/peach/redission/delayqueue/core/RedisDelayQueue.java](peach-middleware/peach-redission/peach-redission-delayqueue-autoconfigure/src/main/java/com/peach/redission/delayqueue/core/RedisDelayQueue.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2604 | 49 | 错误 | `constant SCRIPT_ROOT 缺少注释` | 已改，补充常量用途 |
| PC-2605 | 53 | 错误 | `constant TOPIC_PATTERN 缺少注释` | 已改，补充常量用途 |
| PC-2606 | 54 | 错误 | `constant ID_PATTERN 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-distributedlock-autoconfigure/src/main/java/com/peach/redission/distrbutedlock/aspect/DistrbutedLockAspect.java](peach-middleware/peach-redission/peach-redission-distributedlock-autoconfigure/src/main/java/com/peach/redission/distrbutedlock/aspect/DistrbutedLockAspect.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2612 | 50 | 错误 | `constant PRIMITIVE_WRAPPER_MAP 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-distributedlock-autoconfigure/src/main/java/com/peach/redission/distrbutedlock/lockinfo/impl/DistributedLockInfoHandle.java](peach-middleware/peach-redission/peach-redission-distributedlock-autoconfigure/src/main/java/com/peach/redission/distrbutedlock/lockinfo/impl/DistributedLockInfoHandle.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2613 | 14 | 错误 | `constant LOCK_PREFIX_NAME 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-distributedlock-autoconfigure/src/main/java/com/peach/redission/distrbutedlock/support/DistributedLockTemplate.java](peach-middleware/peach-redission/peach-redission-distributedlock-autoconfigure/src/main/java/com/peach/redission/distrbutedlock/support/DistributedLockTemplate.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2621 | 24 | 错误 | `constant DEFAULT_WAIT_SECONDS 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/bloomfilter/quickstart/example/SkuBatchExample.java](peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/bloomfilter/quickstart/example/SkuBatchExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2631 | 22 | 错误 | `constant NAMESPACE 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/bloomfilter/quickstart/example/SkuMembershipExample.java](peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/bloomfilter/quickstart/example/SkuMembershipExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2633 | 20 | 错误 | `constant NAMESPACE 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/bloomfilter/quickstart/example/SkuStatusClearExample.java](peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/bloomfilter/quickstart/example/SkuStatusClearExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2636 | 21 | 错误 | `constant NAMESPACE 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/delayqueue/quickstart/consumer/OrderTimeoutConsumerTask.java](peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/delayqueue/quickstart/consumer/OrderTimeoutConsumerTask.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2642 | 25 | 错误 | `constant TOPIC 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/bloomfilter/quickstart/BloomFilterCapabilityTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/bloomfilter/quickstart/BloomFilterCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2659 | 42 | 错误 | `constant REDIS 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueCapabilityTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2670 | 32 | 错误 | `constant REDIS 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueReliabilityTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueReliabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2681 | 36 | 错误 | `constant REDIS 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/distributedlock/quickstart/DistributedLockCapabilityTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/distributedlock/quickstart/DistributedLockCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2699 | 34 | 错误 | `constant REDIS 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/repeat/quickstart/RepeatCapabilityTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/repeat/quickstart/RepeatCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2710 | 31 | 错误 | `constant REDIS 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redisson/quickstart/RedissonOnlyCapabilityTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redisson/quickstart/RedissonOnlyCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2714 | 29 | 错误 | `constant REDIS 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-repeat-autoconfigure/src/main/java/com/peach/redission/repeat/aspect/RepeatExecuteLimitAspect.java](peach-middleware/peach-redission/peach-redission-repeat-autoconfigure/src/main/java/com/peach/redission/repeat/aspect/RepeatExecuteLimitAspect.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2721 | 34 | 错误 | `constant PREFIX_NAME 缺少注释` | 已改，补充常量用途 |
| PC-2722 | 36 | 错误 | `constant SUCCESS_FLAG 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-redission/peach-redission-repeat-autoconfigure/src/main/java/com/peach/redission/repeat/lockinfo/impl/RepeatExecuteLimitHandle.java](peach-middleware/peach-redission/peach-redission-repeat-autoconfigure/src/main/java/com/peach/redission/repeat/lockinfo/impl/RepeatExecuteLimitHandle.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2723 | 14 | 错误 | `constant LOCK_PREFIX_NAME 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/consumer/MqLeaseRenewer.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/consumer/MqLeaseRenewer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2800 | 132 | 错误 | `constant NOOP 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqDelayLevels.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqDelayLevels.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2811 | 16 | 错误 | `constant LEVELS 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/error/MqFailureRecorder.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/error/MqFailureRecorder.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2843 | 19 | 错误 | `constant NOOP 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/idempotent/InMemoryMqIdempotentStore.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/idempotent/InMemoryMqIdempotentStore.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2855 | 27 | 错误 | `constant DEFAULT_MAX_ENTRIES 缺少注释` | 已改，补充常量用途 |
| PC-2856 | 28 | 错误 | `constant CLEANUP_INTERVAL 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/metrics/MqMetrics.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/metrics/MqMetrics.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2863 | 15 | 错误 | `constant NOOP 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/InMemoryMqOutboxStore.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/InMemoryMqOutboxStore.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2876 | 30 | 错误 | `constant DEFAULT_MAX_ENTRIES 缺少注释` | 已改，补充常量用途 |
| PC-2877 | 31 | 错误 | `constant DEFAULT_MAX_PAYLOAD_BYTES 缺少注释` | 已改，补充常量用途 |
| PC-2878 | 32 | 错误 | `constant MAX_BATCH_SIZE 缺少注释` | 已改，补充常量用途 |
| PC-2879 | 33 | 错误 | `constant MAX_ATTEMPTS 缺少注释` | 已改，补充常量用途 |
| PC-2880 | 34 | 错误 | `constant DEFAULT_RETENTION 缺少注释` | 已改，补充常量用途 |
| PC-2881 | 35 | 错误 | `constant DEFAULT_LEASE 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/producer/MqProducerMessageGuard.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/producer/MqProducerMessageGuard.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2902 | 24 | 错误 | `constant TRANSACTION_KEY_HEADER 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/AesGcmMqPayloadEncryptor.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/AesGcmMqPayloadEncryptor.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2920 | 20 | 错误 | `constant IV_LENGTH 缺少注释` | 已改，补充常量用途 |
| PC-2921 | 22 | 错误 | `constant TAG_LENGTH_BIT 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-rocket/peach-rocket-jdbc/src/main/java/com/peach/rocket/jdbc/JdbcLocalTransactionVerifier.java](peach-middleware/peach-rocket/peach-rocket-jdbc/src/main/java/com/peach/rocket/jdbc/JdbcLocalTransactionVerifier.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3058 | 23 | 错误 | `constant TRANSACTION_ACTIVE 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-rocket/peach-rocket-jdbc/src/main/java/com/peach/rocket/jdbc/JdbcMqOutboxStore.java](peach-middleware/peach-rocket/peach-rocket-jdbc/src/main/java/com/peach/rocket/jdbc/JdbcMqOutboxStore.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3073 | 41 | 错误 | `constant MAX_RETRY_COUNT 缺少注释` | 已改，补充常量用途 |
| PC-3074 | 42 | 错误 | `constant MAX_BATCH_SIZE 缺少注释` | 已改，补充常量用途 |
| PC-3075 | 45 | 错误 | `constant INSERT_SQL 缺少注释` | 已改，补充常量用途 |
| PC-3076 | 51 | 错误 | `constant MAPPER 缺少注释` | 已改，补充常量用途 |
| PC-3077 | 52 | 错误 | `constant HEADER_TYPE 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/example/ConsumeIdempotentExample.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/example/ConsumeIdempotentExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3101 | 27 | 错误 | `constant EXPIRE 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/RocketBrokerEndToEndTest.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/RocketBrokerEndToEndTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3120 | 34 | 错误 | `constant TIMEOUT 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/config/InProcessMqPublisher.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/config/InProcessMqPublisher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3132 | 39 | 错误 | `constant RAW_STATUS 缺少注释` | 已改，补充常量用途 |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/filter/RequestIdFilter.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/filter/RequestIdFilter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3176 | 34 | 错误 | `constant REQUEST_ID_PATTERN 缺少注释` | 已改，补充常量用途 |

### [peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/impl/HostMetrics.java](peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/impl/HostMetrics.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3244 | 21 | 错误 | `constant SYSTEM 缺少注释` | 已改，补充常量用途 |

### [peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/impl/MonitorRuntimeServiceImpl.java](peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/impl/MonitorRuntimeServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3252 | 202 | 错误 | `constant REDIS_FIELDS 缺少注释` | 已改，补充常量用途 |

### [peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/impl/MysqlMetrics.java](peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/impl/MysqlMetrics.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3256 | 18 | 错误 | `constant STATUS 缺少注释` | 已改，补充常量用途 |
| PC-3257 | 23 | 错误 | `constant TABLES 缺少注释` | 已改，补充常量用途 |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/dto/HandlerRegistrationDTO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/dto/HandlerRegistrationDTO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3263 | 54 | 错误 | `field task has javadoc` | 已改，将字段含义整合至 Schema |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/dto/SchedulerJobSaveDTO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/dto/SchedulerJobSaveDTO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3266 | 64 | 错误 | `field startAt has javadoc` | 已改，将字段含义整合至 Schema |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/entity/SchedulerExecutionDO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/entity/SchedulerExecutionDO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3270 | 65 | 错误 | `field attempt has javadoc` | 已改，将字段含义整合至 Schema |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/entity/SchedulerJobDO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/entity/SchedulerJobDO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3271 | 74 | 错误 | `field startAt has javadoc` | 已改，将字段含义整合至 Schema |
| PC-3272 | 95 | 错误 | `field maxAttempts has javadoc` | 已改，将字段含义整合至 Schema |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/vo/SchedulerExecutionVO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/vo/SchedulerExecutionVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3289 | 44 | 错误 | `field attempt has javadoc` | 已改，将字段含义整合至 Schema |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/vo/SchedulerJobVO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/vo/SchedulerJobVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3294 | 51 | 错误 | `field startAt has javadoc` | 已改，将字段含义整合至 Schema |
| PC-3295 | 67 | 错误 | `field maxAttempts has javadoc` | 已改，将字段含义整合至 Schema |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/SchedulerExecutionLifecycleService.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/SchedulerExecutionLifecycleService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3370 | 28 | 错误 | `constant ENTITY_TYPE_EXECUTION 缺少注释` | 已改，补充常量用途 |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/SchedulerRetryRecoveryService.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/SchedulerRetryRecoveryService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3378 | 29 | 错误 | `constant ERROR_MESSAGE_LEASE_EXPIRED 缺少注释` | 已改，补充常量用途 |
| PC-3379 | 31 | 错误 | `constant ERROR_TYPE_LEASE_EXPIRED 缺少注释` | 已改，补充常量用途 |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/SchedulerTriggerService.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/SchedulerTriggerService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3384 | 37 | 错误 | `constant SYSTEM_OPERATOR 缺少注释` | 已改，补充常量用途 |
| PC-3385 | 39 | 错误 | `constant SCHEDULER_JOB_LOCK 缺少注释` | 已改，补充常量用途 |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/impl/SchedulerExecutionServiceImpl.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/impl/SchedulerExecutionServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3397 | 36 | 错误 | `constant MAX_REASON_LENGTH 缺少注释` | 已改，补充常量用途 |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/impl/SchedulerJobServiceImpl.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/impl/SchedulerJobServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3416 | 47 | 错误 | `constant MAX_PARAMETER_LENGTH 缺少注释` | 已改，补充常量用途 |
| PC-3417 | 48 | 错误 | `constant DENIED_PARAMETER_NAMES 缺少注释` | 已改，补充常量用途 |

### [peach-setting/peach-setting-common/src/main/java/com/peach/setting/common/enums/SettingConst.java](peach-setting/peach-setting-common/src/main/java/com/peach/setting/common/enums/SettingConst.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3485 | 16 | 错误 | `constant MODULE_CODE 缺少注释` | 已改，补充常量用途 |
| PC-3486 | 18 | 错误 | `constant CACHE_DICT_TYPE 缺少注释` | 已改，补充常量用途 |
| PC-3487 | 20 | 错误 | `constant CACHE_DICT_ITEM 缺少注释` | 已改，补充常量用途 |
| PC-3488 | 22 | 错误 | `constant CACHE_VALUE_SET 缺少注释` | 已改，补充常量用途 |
| PC-3489 | 24 | 错误 | `constant CACHE_VALUE_SET_ITEM 缺少注释` | 已改，补充常量用途 |
| PC-3490 | 26 | 错误 | `constant CACHE_LANGUAGE 缺少注释` | 已改，补充常量用途 |
| PC-3491 | 28 | 错误 | `constant CACHE_MESSAGE 缺少注释` | 已改，补充常量用途 |
| PC-3492 | 30 | 错误 | `constant CACHE_NOTICE 缺少注释` | 已改，补充常量用途 |
| PC-3493 | 32 | 错误 | `constant GATEWAY_IP_WHITELIST_KEY 缺少注释` | 已改，补充常量用途 |
| PC-3494 | 34 | 错误 | `constant NOTICE_READ_PENDING_LIST 缺少注释` | 已改，补充常量用途 |
| PC-3495 | 36 | 错误 | `constant NOTICE_READ_PENDING_KEY_PREFIX 缺少注释` | 已改，补充常量用途 |
| PC-3496 | 38 | 错误 | `constant NOTICE_READ_PENDING_EXPIRE_SECONDS 缺少注释` | 已改，补充常量用途 |

### [peach-setting/peach-setting-service/src/main/java/com/peach/setting/config/OpenApiConfig.java](peach-setting/peach-setting-service/src/main/java/com/peach/setting/config/OpenApiConfig.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3555 | 27 | 错误 | `constant AUTHORIZATION_HEADER 缺少注释` | 已改，补充常量用途 |
<a id="batch-11"></a>
## 11 明确接口参数、结果与失败契约

规则 `javadoc.interface-method`


### [peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/core/IUserOperLogService.java](peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/core/IUserOperLogService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0036 | 18 | 错误 | `pageList(UserOperLogQO userOperLogQO) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0037 | 20 | 错误 | `insert(UserOperLogVO userOperLogVO) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0038 | 22 | 错误 | `batchInsert(List<UserOperLogVO> userOperLogVOList) 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/AuthFunctionDao.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/AuthFunctionDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0139 | 22 | 错误 | `selectByPartyCodes(String orgId, Collection<String> partyCodes) 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/AuthResourceDao.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/AuthResourceDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0140 | 22 | 错误 | `selectByPartyCodes(String orgId, Collection<String> partyCodes) 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/DashboardDao.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/DashboardDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0142 | 21 | 错误 | `authorized(UserContext actor, String resource) is missing @param actor` | 已改，补全接口参数或返回语义 |
| PC-0143 | 21 | 错误 | `authorized(UserContext actor, String resource) is missing @param resource` | 已改，补全接口参数或返回语义 |
| PC-0144 | 21 | 错误 | `authorized(UserContext actor, String resource) is missing @return` | 已改，补全接口参数或返回语义 |
| PC-0145 | 24 | 错误 | `recordVisit(UserContext actor, String time) is missing @param actor` | 已改，补全接口参数或返回语义 |
| PC-0146 | 24 | 错误 | `recordVisit(UserContext actor, String time) is missing @param time` | 已改，补全接口参数或返回语义 |
| PC-0147 | 27 | 错误 | `totals(String orgId, String previous, String start, String end) is missing @param orgId` | 已改，补全接口参数或返回语义 |
| PC-0148 | 27 | 错误 | `totals(String orgId, String previous, String start, String end) is missing @param previous` | 已改，补全接口参数或返回语义 |
| PC-0149 | 27 | 错误 | `totals(String orgId, String previous, String start, String end) is missing @param start` | 已改，补全接口参数或返回语义 |
| PC-0150 | 27 | 错误 | `totals(String orgId, String previous, String start, String end) is missing @param end` | 已改，补全接口参数或返回语义 |
| PC-0151 | 27 | 错误 | `totals(String orgId, String previous, String start, String end) is missing @return` | 已改，补全接口参数或返回语义 |
| PC-0152 | 31 | 错误 | `trend(String orgId, String start, String end) is missing @param orgId` | 已改，补全接口参数或返回语义 |
| PC-0153 | 31 | 错误 | `trend(String orgId, String start, String end) is missing @param start` | 已改，补全接口参数或返回语义 |
| PC-0154 | 31 | 错误 | `trend(String orgId, String start, String end) is missing @param end` | 已改，补全接口参数或返回语义 |
| PC-0155 | 31 | 错误 | `trend(String orgId, String start, String end) is missing @return` | 已改，补全接口参数或返回语义 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/FunctionDao.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/FunctionDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0156 | 28 | 错误 | `lockByCode(FunctionDO query) is missing @param query` | 已改，补全接口参数或返回语义 |
| PC-0157 | 28 | 错误 | `lockByCode(FunctionDO query) is missing @return` | 已改，补全接口参数或返回语义 |
| PC-0158 | 31 | 错误 | `countReferences(FunctionDO query) is missing @param query` | 已改，补全接口参数或返回语义 |
| PC-0159 | 31 | 错误 | `countReferences(FunctionDO query) is missing @return` | 已改，补全接口参数或返回语义 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/MenuDao.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/MenuDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0160 | 23 | 错误 | `selectByQO(MenuQO menuQO) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0161 | 25 | 错误 | `selectByFuncCodes(Collection<String> funcCodes) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0162 | 28 | 错误 | `selectCatalogs() is missing @return` | 已改，补全接口参数或返回语义 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/OrganizationDao.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/OrganizationDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0163 | 22 | 错误 | `selectByQO(OrganizationQO organizationQO) 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/ResourceDao.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/ResourceDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0164 | 21 | 错误 | `selectByQO(ResourceQO resourceQO) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0165 | 23 | 错误 | `countReferences(ResourceDO query) is missing @param query` | 已改，补全接口参数或返回语义 |
| PC-0166 | 23 | 错误 | `countReferences(ResourceDO query) is missing @return` | 已改，补全接口参数或返回语义 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/RoleDao.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/RoleDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0167 | 22 | 错误 | `selectByUser(RoleQO roleQO) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0168 | 24 | 错误 | `selectByQO(RoleQO roleQO) 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/RouterDao.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/RouterDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0169 | 23 | 错误 | `selectByQO(RouterQO routerQO) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0170 | 25 | 错误 | `countByRouterCode(RouterDO routerDO) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0171 | 27 | 错误 | `selectByFuncCodes(Collection<String> funcCodes) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0172 | 29 | 错误 | `selectPublicRouters() 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/UserAvatarHistoryDao.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/UserAvatarHistoryDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0173 | 21 | 错误 | `selectActiveByUserId(String userId) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0174 | 23 | 错误 | `updateOrder(String avatarHistoryId, String userId, Integer sortNo, Integer isCurrent, String modifyTime, String modifierId) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0175 | 31 | 错误 | `markDeleted(List<String> avatarHistoryIds, String userId, String modifyTime, String modifierId) 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/UserDao.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/UserDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0176 | 23 | 错误 | `login(String username, String password) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0177 | 25 | 错误 | `selectByQO(UserQO userQO) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0178 | 27 | 错误 | `updateProfileBasic(String userId, String userName, String mobilePhone, String email, String modifyTime, String modifierId) 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/UserOrgDao.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/dao/UserOrgDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0179 | 22 | 错误 | `selectByUserId(String userId) 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/IAuthFunctionService.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/IAuthFunctionService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0180 | 17 | 错误 | `pageList(AuthFunctionQO authFunctionQO) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0181 | 19 | 错误 | `saveRoleFunctions(RoleFunctionAuthDTO roleFunctionAuthDTO) 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/IAuthLogService.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/IAuthLogService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0182 | 17 | 错误 | `pageList(AuthLogQO authLogQO) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0183 | 19 | 错误 | `saveLog(AuthLogDO authLogDO) 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/IAuthPartyService.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/IAuthPartyService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0187 | 14 | 错误 | `listUserRoles(AuthPartyQO authPartyQO) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0188 | 16 | 错误 | `saveUserRoles(UserRoleAuthDTO userRoleAuthDTO) 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/IAuthResourceService.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/IAuthResourceService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0189 | 17 | 错误 | `pageList(AuthResourceQO authResourceQO) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0190 | 19 | 错误 | `saveRoleResources(RoleResourceAuthDTO roleResourceAuthDTO) 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/IRouterService.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/IRouterService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0191 | 17 | 错误 | `delById(String id) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0192 | 19 | 错误 | `update(RouterDTO routerDTO) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0193 | 21 | 错误 | `add(RouterDTO routerDTO) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0194 | 23 | 错误 | `selectById(String id) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0195 | 25 | 错误 | `pageList(RouterQO routerQO) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0196 | 27 | 错误 | `uniqueRouterCode(RouterDTO routerDTO) 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/IUserProfileService.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/IUserProfileService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0197 | 18 | 错误 | `getCurrentProfile() 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0198 | 20 | 错误 | `updateCurrentProfile(UserProfileUpdateDTO updateDTO) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0199 | 22 | 错误 | `uploadAvatar(MultipartFile file) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-0200 | 24 | 错误 | `selectAvatar(String avatarHistoryId) 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-code/peach-code-autoconfigure/src/main/java/com/peach/code/autoconfigure/CodeSequenceCoordinator.java](peach-component/peach-code/peach-code-autoconfigure/src/main/java/com/peach/code/autoconfigure/CodeSequenceCoordinator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0509 | 13 | 错误 | `next(String codeType, long durable, long maximum) is missing @param codeType` | 已改，补全接口参数或返回语义 |
| PC-0510 | 13 | 错误 | `next(String codeType, long durable, long maximum) is missing @param durable` | 已改，补全接口参数或返回语义 |
| PC-0511 | 13 | 错误 | `next(String codeType, long durable, long maximum) is missing @param maximum` | 已改，补全接口参数或返回语义 |
| PC-0512 | 13 | 错误 | `next(String codeType, long durable, long maximum) is missing @return` | 已改，补全接口参数或返回语义 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/Idempotency/IdempotencyStore.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/Idempotency/IdempotencyStore.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0571 | 25 | 错误 | `storeSendResult(String key, SendResult result) is missing @param result` | 已改，补全接口参数或返回语义 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/retry/RetryPolicy.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/retry/RetryPolicy.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0621 | 28 | 错误 | `isRetryable(Throwable e) is missing @param e` | 已改，补全接口参数或返回语义 |
| PC-0622 | 28 | 错误 | `isRetryable(Throwable e) is missing @return` | 已改，补全接口参数或返回语义 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/smtp/SmtpConnectionProvider.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/smtp/SmtpConnectionProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0632 | 18 | 错误 | `acquire(Session session, EmailContext context) is missing @param session` | 已改，补全接口参数或返回语义 |
| PC-0633 | 18 | 错误 | `acquire(Session session, EmailContext context) is missing @param context` | 已改，补全接口参数或返回语义 |
| PC-0634 | 18 | 错误 | `acquire(Session session, EmailContext context) is missing @return` | 已改，补全接口参数或返回语义 |
| PC-0635 | 20 | 错误 | `release(Transport transport) is missing @param transport` | 已改，补全接口参数或返回语义 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/template/TemplateRenderer.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/template/TemplateRenderer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0643 | 18 | 错误 | `render(String templatePath, Map<String,Object> data) is missing @param templatePath` | 已改，补全接口参数或返回语义 |
| PC-0644 | 18 | 错误 | `render(String templatePath, Map<String,Object> data) is missing @param data` | 已改，补全接口参数或返回语义 |
| PC-0645 | 18 | 错误 | `render(String templatePath, Map<String,Object> data) is missing @return` | 已改，补全接口参数或返回语义 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/template/TemplateResolver.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/template/TemplateResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0646 | 16 | 错误 | `resolve(String templateId) is missing @param templateId` | 已改，补全接口参数或返回语义 |
| PC-0647 | 16 | 错误 | `resolve(String templateId) is missing @return` | 已改，补全接口参数或返回语义 |

### [peach-component/peach-initialize/peach-initialize-autoconfigure/src/main/java/com/peach/initialize/base/InitializeHandler.java](peach-component/peach-initialize/peach-initialize-autoconfigure/src/main/java/com/peach/initialize/base/InitializeHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0695 | 29 | 错误 | `executeInitialize(ConfigurableApplicationContext context) is missing @param context` | 已改，补全接口参数或返回语义 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/content/UploadContent.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/content/UploadContent.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0954 | 46 | 错误 | `close() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/spi/StorageProvider.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/spi/StorageProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1119 | 337 | 错误 | `close() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1120 | 597 | 错误 | `resolveDelimiter(ListObjectsRequest request) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-1121 | 604 | 错误 | `toStorageException(String message, Exception ex) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-1122 | 620 | 错误 | `fallbackList(StorageProperties.StorageProvider config, AmazonS3 client) 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/api/VirtualExecutorService.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/api/VirtualExecutorService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1213 | 46 | 错误 | `submit(Callable<T> task) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1214 | 57 | 错误 | `submit(Runnable task) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1215 | 70 | 错误 | `submit(Runnable task, T result) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-message/peach-message-common/src/main/java/com/peach/message/common/enums/MessageEnum.java](peach-message/peach-message-common/src/main/java/com/peach/message/common/enums/MessageEnum.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2064 | 12 | 错误 | `getCode() 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-2065 | 14 | 错误 | `getValue() 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-message/peach-message-openfeign-external/src/main/java/com/peach/message/openfeign/MessageFeignClient.java](peach-message/peach-message-openfeign-external/src/main/java/com/peach/message/openfeign/MessageFeignClient.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2072 | 29 | 错误 | `publish(MessagePublishDTO data) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-2073 | 32 | 错误 | `publishMessage(MessagePublishDTO data) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-2074 | 35 | 错误 | `publishAnnouncement(MessagePublishDTO data) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-2075 | 38 | 错误 | `publishTodo(MessagePublishDTO data) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-2076 | 41 | 错误 | `revoke(MessageRevokeDTO data) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-2077 | 44 | 错误 | `revokeMessage(MessageRevokeDTO data) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-2078 | 47 | 错误 | `revokeAnnouncement(MessageRevokeDTO data) 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-2079 | 50 | 错误 | `revokeTodo(MessageRevokeDTO data) 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/main/java/com/peach/mongo/IMongoService.java](peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/main/java/com/peach/mongo/IMongoService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2114 | 215 | 错误 | `insertOne(String collectionName, Document document) is missing @return` | 已改，补全接口参数或返回语义 |
| PC-2115 | 222 | 错误 | `insertMany(String collectionName, List<Document> documents) is missing @return` | 已改，补全接口参数或返回语义 |

### [peach-middleware/peach-openfeign/peach-openfeign-starter/src/test/java/com/peach/openfeign/quickstart/client/LocalStubClient.java](peach-middleware/peach-openfeign/peach-openfeign-starter/src/test/java/com/peach/openfeign/quickstart/client/LocalStubClient.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2243 | 32 | 错误 | `fail() is missing @return` | 已改，补全接口参数或返回语义 |
| PC-2244 | 38 | 错误 | `timeout() is missing @return` | 已改，补全接口参数或返回语义 |

### [peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/main/java/com/peach/redis/stream/MessageConsumer.java](peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/main/java/com/peach/redis/stream/MessageConsumer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2410 | 15 | 错误 | `accept(ObjectRecord<String, String> message) 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/core/BloomFilterService.java](peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/core/BloomFilterService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2484 | 19 | 错误 | `add(String namespace, Object value) is missing @param namespace` | 已改，补全接口参数或返回语义 |
| PC-2485 | 19 | 错误 | `add(String namespace, Object value) is missing @param value` | 已改，补全接口参数或返回语义 |
| PC-2486 | 24 | 错误 | `mightContain(String namespace, Object value) is missing @param namespace` | 已改，补全接口参数或返回语义 |
| PC-2487 | 24 | 错误 | `mightContain(String namespace, Object value) is missing @param value` | 已改，补全接口参数或返回语义 |
| PC-2488 | 24 | 错误 | `mightContain(String namespace, Object value) is missing @return` | 已改，补全接口参数或返回语义 |
| PC-2489 | 29 | 错误 | `addAll(String namespace, Collection<?> values) is missing @param namespace` | 已改，补全接口参数或返回语义 |
| PC-2490 | 29 | 错误 | `addAll(String namespace, Collection<?> values) is missing @param values` | 已改，补全接口参数或返回语义 |
| PC-2491 | 34 | 错误 | `mightContainAll(String namespace, Collection<?> values) is missing @param namespace` | 已改，补全接口参数或返回语义 |
| PC-2492 | 34 | 错误 | `mightContainAll(String namespace, Collection<?> values) is missing @param values` | 已改，补全接口参数或返回语义 |
| PC-2493 | 34 | 错误 | `mightContainAll(String namespace, Collection<?> values) is missing @return` | 已改，补全接口参数或返回语义 |
| PC-2494 | 39 | 错误 | `clear(String namespace) is missing @param namespace` | 已改，补全接口参数或返回语义 |
| PC-2495 | 44 | 错误 | `segments(String namespace) is missing @param namespace` | 已改，补全接口参数或返回语义 |
| PC-2496 | 44 | 错误 | `segments(String namespace) is missing @return` | 已改，补全接口参数或返回语义 |
| PC-2497 | 49 | 错误 | `initNamespace(String namespace, Long initialCapacityOverride, Double falsePositiveProbabilityOverride) is missing @param namespace` | 已改，补全接口参数或返回语义 |
| PC-2498 | 49 | 错误 | `initNamespace(String namespace, Long initialCapacityOverride, Double falsePositiveProbabilityOverride) is missing @param initialCapacityOverride` | 已改，补全接口参数或返回语义 |
| PC-2499 | 49 | 错误 | `initNamespace(String namespace, Long initialCapacityOverride, Double falsePositiveProbabilityOverride) is missing @param falsePositiveProbabilityOverride` | 已改，补全接口参数或返回语义 |
| PC-2500 | 54 | 错误 | `status(String namespace) is missing @param namespace` | 已改，补全接口参数或返回语义 |
| PC-2501 | 54 | 错误 | `status(String namespace) is missing @return` | 已改，补全接口参数或返回语义 |

### [peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/spi/BloomScalePolicy.java](peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/spi/BloomScalePolicy.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2508 | 14 | 错误 | `capacityOf(String segmentName, long initialCapacity, int segmentIndex) is missing @param segmentName` | 已改，补全接口参数或返回语义 |
| PC-2509 | 14 | 错误 | `capacityOf(String segmentName, long initialCapacity, int segmentIndex) is missing @param initialCapacity` | 已改，补全接口参数或返回语义 |
| PC-2510 | 14 | 错误 | `capacityOf(String segmentName, long initialCapacity, int segmentIndex) is missing @param segmentIndex` | 已改，补全接口参数或返回语义 |
| PC-2511 | 14 | 错误 | `capacityOf(String segmentName, long initialCapacity, int segmentIndex) is missing @return` | 已改，补全接口参数或返回语义 |
| PC-2512 | 19 | 错误 | `nextCapacity(long currentCapacity, double scaleFactor) is missing @param currentCapacity` | 已改，补全接口参数或返回语义 |
| PC-2513 | 19 | 错误 | `nextCapacity(long currentCapacity, double scaleFactor) is missing @param scaleFactor` | 已改，补全接口参数或返回语义 |
| PC-2514 | 19 | 错误 | `nextCapacity(long currentCapacity, double scaleFactor) is missing @return` | 已改，补全接口参数或返回语义 |
| PC-2515 | 21 | 错误 | `getName() 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-2516 | 23 | 错误 | `defaultPolicy() 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/spi/CodecProvider.java](peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/spi/CodecProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2517 | 15 | 错误 | `codec() 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-2518 | 17 | 错误 | `getName() 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-2519 | 19 | 错误 | `defaultJacksonCodec() 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/spi/KeyNamingStrategy.java](peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/spi/KeyNamingStrategy.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2521 | 18 | 错误 | `segmentsKey(String prefix, String namespace) is missing @param prefix` | 已改，补全接口参数或返回语义 |
| PC-2522 | 18 | 错误 | `segmentsKey(String prefix, String namespace) is missing @param namespace` | 已改，补全接口参数或返回语义 |
| PC-2523 | 18 | 错误 | `segmentsKey(String prefix, String namespace) is missing @return` | 已改，补全接口参数或返回语义 |
| PC-2524 | 20 | 错误 | `lockKey(String prefix, String namespace) is missing @param prefix` | 已改，补全接口参数或返回语义 |
| PC-2525 | 20 | 错误 | `lockKey(String prefix, String namespace) is missing @param namespace` | 已改，补全接口参数或返回语义 |
| PC-2526 | 20 | 错误 | `lockKey(String prefix, String namespace) is missing @return` | 已改，补全接口参数或返回语义 |
| PC-2527 | 22 | 错误 | `segmentName(String prefix, String namespace, int index) is missing @param prefix` | 已改，补全接口参数或返回语义 |
| PC-2528 | 22 | 错误 | `segmentName(String prefix, String namespace, int index) is missing @param namespace` | 已改，补全接口参数或返回语义 |
| PC-2529 | 22 | 错误 | `segmentName(String prefix, String namespace, int index) is missing @param index` | 已改，补全接口参数或返回语义 |
| PC-2530 | 22 | 错误 | `segmentName(String prefix, String namespace, int index) is missing @return` | 已改，补全接口参数或返回语义 |
| PC-2531 | 24 | 错误 | `segmentCountKey(String prefix, String namespace, String segmentName) is missing @param prefix` | 已改，补全接口参数或返回语义 |
| PC-2532 | 24 | 错误 | `segmentCountKey(String prefix, String namespace, String segmentName) is missing @param namespace` | 已改，补全接口参数或返回语义 |
| PC-2533 | 24 | 错误 | `segmentCountKey(String prefix, String namespace, String segmentName) is missing @param segmentName` | 已改，补全接口参数或返回语义 |
| PC-2534 | 24 | 错误 | `segmentCountKey(String prefix, String namespace, String segmentName) is missing @return` | 已改，补全接口参数或返回语义 |
| PC-2535 | 26 | 错误 | `capacityMapKey(String prefix, String namespace) is missing @param prefix` | 已改，补全接口参数或返回语义 |
| PC-2536 | 26 | 错误 | `capacityMapKey(String prefix, String namespace) is missing @param namespace` | 已改，补全接口参数或返回语义 |
| PC-2537 | 26 | 错误 | `capacityMapKey(String prefix, String namespace) is missing @return` | 已改，补全接口参数或返回语义 |
| PC-2538 | 28 | 错误 | `fppMapKey(String prefix, String namespace) is missing @param prefix` | 已改，补全接口参数或返回语义 |
| PC-2539 | 28 | 错误 | `fppMapKey(String prefix, String namespace) is missing @param namespace` | 已改，补全接口参数或返回语义 |
| PC-2540 | 28 | 错误 | `fppMapKey(String prefix, String namespace) is missing @return` | 已改，补全接口参数或返回语义 |
| PC-2541 | 30 | 错误 | `getName() 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-2542 | 32 | 错误 | `defaultStrategy() 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-common/src/main/java/com/peach/redission/common/AbstractLockInfoHandle.java](peach-middleware/peach-redission/peach-redission-common/src/main/java/com/peach/redission/common/AbstractLockInfoHandle.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2548 | 52 | 错误 | `getLockPrefixName() 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/consumer/MqLeaseRenewer.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/consumer/MqLeaseRenewer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2799 | 142 | 错误 | `checkValid() 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/context/MqTraceContextPropagator.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/context/MqTraceContextPropagator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2803 | 57 | 错误 | `close() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/MqOutboxPublisher.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/MqOutboxPublisher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2888 | 24 | 错误 | `publishStandalone(T payload, MqSendOptions options) is missing @param payload` | 已改，补全接口参数或返回语义 |
| PC-2889 | 24 | 错误 | `publishStandalone(T payload, MqSendOptions options) is missing @param options` | 已改，补全接口参数或返回语义 |
| PC-2890 | 24 | 错误 | `publishStandalone(T payload, MqSendOptions options) is missing @return` | 已改，补全接口参数或返回语义 |

### [peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/IMonitorRuntimeService.java](peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/IMonitorRuntimeService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3232 | 15 | 错误 | `snapshot() 缺少接口契约` | 已改，补充方法用途与调用契约 |
| PC-3233 | 18 | 错误 | `snapshot(String section) is missing @param section` | 已改，补全接口参数或返回语义 |
| PC-3234 | 18 | 错误 | `snapshot(String section) is missing @return` | 已改，补全接口参数或返回语义 |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/dao/SchedulerExecutionDao.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/dao/SchedulerExecutionDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3363 | 86 | 错误 | `complete(ExecutionCompletionCommand command) is missing @param command` | 已改，补全接口参数或返回语义 |

### [peach-setting/peach-setting-openfeign-external/src/main/java/com/peach/setting/openfeign/SettingFeignClient.java](peach-setting/peach-setting-openfeign-external/src/main/java/com/peach/setting/openfeign/SettingFeignClient.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3530 | 27 | 错误 | `listValueSetItems(String valueSetCode) 缺少接口契约` | 已改，补充方法用途与调用契约 |

### [peach-setting/peach-setting-service/src/main/java/com/peach/setting/dao/NoticeDao.java](peach-setting/peach-setting-service/src/main/java/com/peach/setting/dao/NoticeDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3557 | 30 | 错误 | `selectByNoticeCode(String noticeCode) 缺少接口契约` | 已改，补充方法用途与调用契约 |
<a id="batch-12"></a>
## 12 补充方法契约，复核短方法注释

规则 `javadoc.local-method`


### [peach-auth/peach-auth-common/src/main/java/com/peach/auth/common/RsaPasswordUtil.java](peach-auth/peach-auth-common/src/main/java/com/peach/auth/common/RsaPasswordUtil.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0005 | 121 | 复核 | `RsaPasswordUtil() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（私有构造方法，防止工具类被实例化） |
| PC-0006 | 154 | 复核 | `md5HexPasswd(String encryptedPassword) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（解密前端传递的 RSA 密码密文，并生成 MD5 十六进制摘要） |

### [peach-auth/peach-auth-common/src/main/java/com/peach/auth/common/SensitiveFieldCipher.java](peach-auth/peach-auth-common/src/main/java/com/peach/auth/common/SensitiveFieldCipher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0007 | 119 | 复核 | `isPhone(String value) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（判断是否为大陆手机号格式） |
| PC-0008 | 129 | 复核 | `isEmail(String value) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（判断是否为常见邮箱格式） |

### [peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/InterceptorConfig.java](peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/InterceptorConfig.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0033 | 25 | 错误 | `userOperLogAdvisor() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0034 | 31 | 错误 | `buildAdvisor(Advice advice, Pointcut pointcut) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/core/UserOperLogQueue.java](peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/core/UserOperLogQueue.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0039 | 39 | 复核 | `addOperLogQueue(UserOperLogVO userOperLog) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（添加数据到队列中） |

### [peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/enums/UserLogEnum.java](peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/enums/UserLogEnum.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0050 | 51 | 错误 | `getModuleEnumByModuleCode(String moduleCode) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0051 | 88 | 错误 | `getOptTypeEnumByOptTypeCode(String optTypeCode) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0052 | 125 | 错误 | `getLogLevelEnumByLogLevelCode(String logLevelCode) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/util/IpUtil.java](peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/util/IpUtil.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0054 | 48 | 错误 | `isValidIpv4(String ip) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0055 | 69 | 错误 | `getIpAddr(HttpServletRequest request) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0056 | 86 | 错误 | `resolveForwardedIp(HttpServletRequest request) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0057 | 109 | 错误 | `resolveLocalHostIp(HttpServletRequest request) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0058 | 122 | 错误 | `firstForwardedIp(String ip) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/util/SpelParse.java](peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/util/SpelParse.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0059 | 93 | 复核 | `create() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建实例） |

### [peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/util/TransferUtil.java](peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/util/TransferUtil.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0061 | 31 | 复核 | `transferToOperLog(MethodInvocation invocation, UserOperLog annotation, long elapsed, Response response) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（保留既有调用签名，委托白名单采集） |
| PC-0062 | 136 | 错误 | `bound(String value, int length) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-launch/src/main/java/com/peach/auth/launch/PeachAuthServiceApplication.java](peach-auth/peach-auth-launch/src/main/java/com/peach/auth/launch/PeachAuthServiceApplication.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0078 | 62 | 错误 | `sqlSessionFactoryBean(DataSource dataSource) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-launch/src/main/java/com/peach/auth/launch/health/HealthController.java](peach-auth/peach-auth-launch/src/main/java/com/peach/auth/launch/health/HealthController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0080 | 30 | 错误 | `health() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/AdminWorkspaceDatabaseTest.java](peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/AdminWorkspaceDatabaseTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0081 | 65 | 错误 | `workflowsAndAuditActuallyReachMysql() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/AuthMapperBootstrapTest.java](peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/AuthMapperBootstrapTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0082 | 21 | 错误 | `shouldParseEveryAuthMapper() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/BusinessCodeTest.java](peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/BusinessCodeTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0083 | 51 | 错误 | `setup() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0084 | 70 | 错误 | `createsServerCodesAndIdsUsingTrustedContext() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0085 | 88 | 错误 | `menuCannotReadUpdateOrDeleteADeletedMenu() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0086 | 98 | 错误 | `menuPreservesCodeAndRejectsForeignParentOrFunction() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0087 | 111 | 错误 | `menuQueryPassesOnlyClientFiltersToDao() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0088 | 117 | 错误 | `insertValidationDoesNotRequireServerGeneratedCodesOrMenuId() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0089 | 126 | 错误 | `roleUpdatePreservesOmittedCodeAndRejectsChanges() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0090 | 135 | 错误 | `exhaustedSequencesDoNotInsertBusinessRows() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0091 | 145 | 错误 | `menuMapperKeepsOnlyClientFilters() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0092 | 165 | 错误 | `invalidFunctionParentDoesNotConsumeASequence() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/FunctionDefinitionDatabaseTest.java](peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/FunctionDefinitionDatabaseTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0093 | 45 | 错误 | `definitionAndResourceWorkflowRollsBack() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/FunctionDefinitionTest.java](peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/FunctionDefinitionTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0094 | 42 | 错误 | `context() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0095 | 56 | 错误 | `rejectsChangingAnExistingCode() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0096 | 68 | 错误 | `existing() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0097 | 81 | 错误 | `refusesDeletingReferencedFunctions() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0098 | 89 | 错误 | `deletesUnreferencedLeaf() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0099 | 96 | 错误 | `refusesDescendantAsParent() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0100 | 110 | 错误 | `listPassesClientFiltersOnly() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0101 | 118 | 错误 | `generatesIdAndDefaultsOnCreate() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/LoginAuditAuthenticationTest.java](peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/LoginAuditAuthenticationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0102 | 50 | 错误 | `captchaFailureIsRecordedBeforeAccountLookup() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0103 | 57 | 错误 | `lockedAccountIsRecordedWithoutCredentialProcessing() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/LoginAuditDatabaseTest.java](peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/LoginAuditDatabaseTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0104 | 48 | 错误 | `requiresNewPersistsAcrossOuterRollbackAndMapperScopesAreEnforced() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0105 | 99 | 错误 | `record(String id, String org, LocalDateTime time) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/LoginAuditTest.java](peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/LoginAuditTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0106 | 38 | 错误 | `contextOnlyStoresMaskedAccountAndClearsBetweenRequests() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0107 | 52 | 错误 | `rejectsUnassignedScopeWithoutSeparatePlatformPermission() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0108 | 63 | 错误 | `recordDetailCannotCrossOrganizationEvenWithPlatformPermission() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0109 | 73 | 错误 | `writerFailureNeverChangesAuthenticationResponseAndContextIsCleared() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0110 | 93 | 错误 | `trustedProxyParsingStopsAtFirstUntrustedHop() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0111 | 101 | 错误 | `onlyFailedCaptchaEventsAreWritten() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0112 | 111 | 错误 | `genericExceptionIsRecordedWithoutExceptionTextAndRethrown() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0113 | 121 | 错误 | `accountDigestIsNotSerializedInResponses() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/LoginMenuHierarchyTest.java](peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/LoginMenuHierarchyTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0114 | 23 | 错误 | `snapshotIncludesOnlyAuthorisedLeavesAndTheirAncestors() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/OperationLogRegressionTest.java](peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/OperationLogRegressionTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0115 | 32 | 错误 | `context() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0116 | 39 | 错误 | `clear() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0117 | 47 | 错误 | `mapperInsertIncludesMandatoryOrganisation() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0118 | 57 | 错误 | `failedBatchRemainsAvailableForRetry() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0119 | 69 | 错误 | `exceptionalBusinessResultIsStillRecordedWithoutReplacingException() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/RoleWorkspaceSecurityTest.java](peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/RoleWorkspaceSecurityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0120 | 29 | 错误 | `setup() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0121 | 59 | 错误 | `defaultMenuRejectsExternalAndUnassignedPages() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0122 | 68 | 错误 | `cacheRefreshWaitsForCommit() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0123 | 75 | 错误 | `loginDefaultIsOnlyUsedForASingleRoleAndAnAuthorisedLocalPage() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/RouterCodeTest.java](peach-auth/peach-auth-launch/src/test/java/com/peach/auth/launch/RouterCodeTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0124 | 32 | 错误 | `allocationIgnoresClientCodeAndUpdateRetainsHistory() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-auth/peach-auth-rest/src/main/java/com/peach/auth/rest/advice/GlobalExceptionHandler.java](peach-auth/peach-auth-rest/src/main/java/com/peach/auth/rest/advice/GlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0125 | 128 | 错误 | `handleRequestBody(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0126 | 154 | 复核 | `handleHttpRequestMethodNotSupportedException(HttpRequestMethodNotSupportedException exception) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（请求方法不被接口支持时返回英文提示） |
| PC-0127 | 166 | 复核 | `handleHttpMediaTypeNotSupportedException(HttpMediaTypeNotSupportedException exception) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（请求内容类型不被接口支持时返回英文提示） |
| PC-0128 | 178 | 复核 | `handleNoHandlerFoundException(NoHandlerFoundException exception) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（请求路径不存在时返回英文提示） |

### [peach-auth/peach-auth-rest/src/main/java/com/peach/auth/rest/audit/LoginAuditFilter.java](peach-auth/peach-auth-rest/src/main/java/com/peach/auth/rest/audit/LoginAuditFilter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0131 | 117 | 错误 | `safeIp(String value) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0132 | 132 | 错误 | `browser(String value) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-rest/src/main/java/com/peach/auth/rest/internal/DashboardController.java](peach-auth/peach-auth-rest/src/main/java/com/peach/auth/rest/internal/DashboardController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0134 | 34 | 复核 | `visit() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（上报当前页面浏览，不接受外部身份或计数） |
| PC-0135 | 42 | 复核 | `organization(int days) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（查询当前机构最近一周或三十天的统计） |
| PC-0136 | 49 | 复核 | `global(int days) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（查询全系统最近一周或三十天的统计） |

### [peach-auth/peach-auth-rest/src/test/java/com/peach/auth/rest/internal/LoginControllerUnsupportedOperationsTest.java](peach-auth/peach-auth-rest/src/test/java/com/peach/auth/rest/internal/LoginControllerUnsupportedOperationsTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0137 | 32 | 复核 | `shouldRejectUnavailableAccountOperations(String name, Supplier<Response> operation) 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（直接调用真实控制器，验证每个占位入口都不返回成功响应） |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/config/OpenApiConfig.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/config/OpenApiConfig.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0138 | 55 | 错误 | `completeOpenApi() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/assembler/LoginPermissionAssembler.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/assembler/LoginPermissionAssembler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0204 | 38 | 错误 | `assemble(UserOrgVO currentUserOrg, List<RoleVO> roleList) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0205 | 63 | 错误 | `collectRoleCodes(List<RoleVO> roleList) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0206 | 73 | 错误 | `loadAuthorizedFunctionCodes(String orgId, Set<String> roleCodes) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0207 | 89 | 错误 | `loadAuthorizedResources(String orgId, Set<String> roleCodes) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0208 | 110 | 错误 | `buildPermissionList(List<AuthResourceVO> resourceList) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0209 | 123 | 错误 | `extractResourceCodes(List<AuthResourceVO> resourceList, String opType) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/assembler/NavigationCatalog.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/assembler/NavigationCatalog.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0212 | 57 | 复核 | `inTransaction() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（写事务内直接查库，避免把未提交的定义放进共享缓存） |
| PC-0213 | 61 | 错误 | `loadMenus(Set<String> funcCodes) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0214 | 108 | 错误 | `loadRouters(Set<String> funcCodes) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/AuthLogServiceImpl.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/AuthLogServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0215 | 53 | 错误 | `buildQuery(AuthLogQO authLogQO) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/DashboardService.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/DashboardService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0217 | 32 | 复核 | `visit() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（仅记录本人在当前机构的一次业务页面浏览） |
| PC-0218 | 39 | 复核 | `organization(int days) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（查询当前机构成员和该机构内的浏览记录） |
| PC-0219 | 45 | 复核 | `global(int days) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（只有独立授予全局接口资源的角色才能查询全系统） |
| PC-0220 | 50 | 错误 | `requireAccess(String resource) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/FunctionServiceImpl.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/FunctionServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0221 | 132 | 错误 | `validateParent(FunctionDO row) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/LoginLockServiceImpl.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/LoginLockServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0222 | 145 | 错误 | `populateStatus(LoginLockStatusVO status, List<?> result, boolean afterFailure) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0223 | 185 | 错误 | `sha256(String value) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/MenuServiceImpl.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/MenuServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0224 | 119 | 错误 | `validateRelations(MenuDO row) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/ResouceServceImpl.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/ResouceServceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0225 | 117 | 错误 | `lockFunction(ResourceDO row) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/RoleWorkspaceService.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/RoleWorkspaceService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0226 | 180 | 复核 | `get(String id) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（完整快照，不将界面筛选后的子集作为全量授权事实） |
| PC-0227 | 436 | 复核 | `key(String function, String type, String code) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（长度前缀身份编码，与前端一致，避免分隔符出现在资源编码时发生碰撞） |
| PC-0228 | 463 | 复核 | `afterCommit(Runnable refresh) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（事务提交后刷新权限缓存；失败向调用方传播，避免把缓存未更新报告为成功） |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/RouterServiceImpl.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/RouterServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0229 | 123 | 错误 | `validateFunction(RouterDO row) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/UserProfileServiceImpl.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/UserProfileServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0230 | 151 | 错误 | `validateAvatar(MultipartFile file) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0231 | 180 | 错误 | `loadAvatarHistory(String userId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0232 | 191 | 错误 | `resolveAvatarUrl(String fileId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0233 | 202 | 错误 | `safeDeleteFile(String fileId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0234 | 213 | 错误 | `normalizeRequired(String value, String message) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0235 | 225 | 错误 | `findCurrent(List<AvatarHistoryVO> history) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0236 | 234 | 错误 | `requireCurrent(List<AvatarHistoryVO> history) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0237 | 242 | 错误 | `requireData(Response response, Class<T> type, String message) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0238 | 249 | 错误 | `putProfileCacheField(String userId, String field, String value) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/scheduler/AuthSchedulerConsumer.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/scheduler/AuthSchedulerConsumer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0242 | 31 | 复核 | `AuthSchedulerConsumer(PeachJobExecutor executor) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建命令消费者） |
| PC-0243 | 41 | 错误 | `handle(JobExecutionCommand command, MqConsumeContext context) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/AuthLogSupport.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/AuthLogSupport.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0245 | 35 | 错误 | `recordRoleGrant(String orgId, String roleCode, String authDescribe) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0246 | 43 | 错误 | `recordUserRoleGrant(String orgId, String userCode, String authDescribe) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0247 | 51 | 错误 | `baseLog(String orgId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0248 | 57 | 错误 | `fillOperator(AuthLogDO authLogDO) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0249 | 64 | 错误 | `fillRoleTarget(AuthLogDO authLogDO, String orgId, String roleCode) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0250 | 79 | 错误 | `fillUserTarget(AuthLogDO authLogDO, String userCode) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0251 | 96 | 错误 | `resolveOperator() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/CommonValidator.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/CommonValidator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0252 | 40 | 错误 | `validate(Object target, Class<?>... groups) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0253 | 67 | 错误 | `getValidationMessages(Object target, Class<?>... groups) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0254 | 85 | 错误 | `getValidationErrors(Object target, Class<?>... groups) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0255 | 105 | 错误 | `isValid(Object target, Class<?>... groups) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0256 | 123 | 错误 | `validateProperty(Object target, String propertyName, Class<?>... groups) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0257 | 150 | 错误 | `validateAll(Class<?>[] groups, Object... objects) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0258 | 159 | 错误 | `collectAndThrowErrors(Object[] objects, Class<?>[] groups) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0259 | 172 | 错误 | `resolveValidationGroups(Class<?>[] groups) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0260 | 178 | 错误 | `createErrorMessage(Set<ValidationException.ValidationDetail> errors) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0261 | 186 | 错误 | `convertToMessage(Set<ConstraintViolation<Object>> violations) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/LogRetentionPolicy.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/LogRetentionPolicy.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0262 | 22 | 复核 | `cutoff(String now) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（计算保守到秒的截止时间，保留截止点及之后的数据） |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/LoginAuditContext.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/LoginAuditContext.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0263 | 110 | 复核 | `clear() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（线程复用前清除记录，防止身份串联） |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/LoginInitConfigCache.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/LoginInitConfigCache.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0264 | 62 | 复核 | `load(long version) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（按配置版本缓存已成功加载的登录值集，失败结果不进入缓存） |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/LoginInitConfigSupport.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/LoginInitConfigSupport.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0265 | 42 | 错误 | `buildLoginInit(String publicKey) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0266 | 74 | 错误 | `loadLoginConfigMap() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0267 | 92 | 错误 | `defaultConfig() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0268 | 102 | 错误 | `parseBoolean(String value, boolean defaultValue) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/LoginPermissionCacheRefresher.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/LoginPermissionCacheRefresher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0270 | 68 | 错误 | `refreshUsersByRole(String orgId, String roleCode) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0271 | 84 | 错误 | `refreshUserByCode(String orgId, String userCode) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0272 | 122 | 错误 | `writeCache(UserVO userVO, UserOrgVO currentUserOrg, LoginPermissionSnapshotVO snapshot) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0273 | 166 | 错误 | `clearSharedKeys(String userId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0274 | 173 | 复核 | `renameAfterCommit(String userId, String userName) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（管理端改名后只更新现有登录资料，不为离线用户组装残缺资料） |
| PC-0275 | 178 | 错误 | `resolveUserOrg(String userId, String orgId) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/NavigationVersion.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/NavigationVersion.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0277 | 59 | 复核 | `changed() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（事务回滚不切换版本，旧查询仅能回填原键） |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/UserSensitiveFieldSupport.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/support/UserSensitiveFieldSupport.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0281 | 17 | 错误 | `encryptUserFields(UserDO user) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0282 | 26 | 错误 | `decryptUserFields(UserVO user) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0283 | 50 | 复核 | `decryptAndMaskUserFields(UserVO user) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（解密后按展示规则脱敏） |

### [peach-auth/peach-auth-service/src/test/java/com/peach/auth/service/impl/RoleAssignmentBoundaryTest.java](peach-auth/peach-auth-service/src/test/java/com/peach/auth/service/impl/RoleAssignmentBoundaryTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0326 | 50 | 错误 | `setUp() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0327 | 58 | 错误 | `clear() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0328 | 66 | 错误 | `shouldRejectAForgedOrganizationBeforeLookingUpTargets() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0329 | 75 | 错误 | `shouldRejectUnknownRolesBeforeReplacingExistingBindings() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0330 | 82 | 错误 | `shouldUseTheActualRoleTypeAndRefreshOnlyTheTargetOrganizationAfterCommit() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-auth/peach-auth-service/src/test/java/com/peach/auth/service/impl/UserAdministrationTest.java](peach-auth/peach-auth-service/src/test/java/com/peach/auth/service/impl/UserAdministrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0331 | 41 | 错误 | `setUp() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0332 | 54 | 错误 | `shouldGenerateIdentityAndBindTheNewAccountToTheTrustedOrganization() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0333 | 76 | 错误 | `shouldRejectAUserOutsideTheCurrentOrganization() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-auth/peach-auth-service/src/test/java/com/peach/auth/service/impl/UserServiceImplCredentialTest.java](peach-auth/peach-auth-service/src/test/java/com/peach/auth/service/impl/UserServiceImplCredentialTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0334 | 78 | 复核 | `shouldRejectUnavailableSelfRegistration() 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（自助注册尚未实现持久化时必须明确失败，不可返回虚假的注册成功） |

### [peach-auth/peach-auth-service/src/test/java/com/peach/auth/service/support/AdministratorProvisionerTest.java](peach-auth/peach-auth-service/src/test/java/com/peach/auth/service/support/AdministratorProvisionerTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0335 | 27 | 错误 | `clear() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0336 | 35 | 错误 | `shouldProvisionRealBindingsAndRefreshOnlyAfterCommit() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-auth/peach-auth-service/src/test/java/com/peach/auth/service/support/LoginPermissionCacheRefresherTest.java](peach-auth/peach-auth-service/src/test/java/com/peach/auth/service/support/LoginPermissionCacheRefresherTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0337 | 31 | 错误 | `shouldClearTheTargetContextInsteadOfFallingBackToAnotherOrganization() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-auth/peach-auth-service/src/test/java/com/peach/auth/vo/LoginInfoSerializationTest.java](peach-auth/peach-auth-service/src/test/java/com/peach/auth/vo/LoginInfoSerializationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0338 | 21 | 错误 | `shouldPreserveEmptyCollectionsWhenGlobalSerializationOmitsEmptyValues() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-common/src/main/java/com/peach/common/PeachDO.java](peach-common/src/main/java/com/peach/common/PeachDO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0339 | 264 | 复核 | `fillCurrentOrg() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（用当前审计上下文填充机构 ID（若实体存在对应可写属性）） |
| PC-0340 | 274 | 复核 | `fillOrg(String orgId) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（显式填充组织 ID（若实体存在对应可写属性），并触发非空校验） |

### [peach-common/src/main/java/com/peach/common/SpringContextHolder.java](peach-common/src/main/java/com/peach/common/SpringContextHolder.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0341 | 40 | 复核 | `getApplicationContext() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（返回当前容器） |

### [peach-common/src/main/java/com/peach/common/util/desensitize/DesensitizeUtil.java](peach-common/src/main/java/com/peach/common/util/desensitize/DesensitizeUtil.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0342 | 172 | 复核 | `maskSecret(String secret) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（密钥和密码完全遮蔽；空值与空白保持原值，任何非空秘密均不保留原字符） |

### [peach-common/src/test/java/com/peach/common/PageResultTest.java](peach-common/src/test/java/com/peach/common/PageResultTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0346 | 12 | 错误 | `shouldHoldPagedResultAndTotals() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0347 | 22 | 错误 | `shouldSlicePageListByIndexAndSize() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-common/src/test/java/com/peach/common/audit/PeachAuditFillerTest.java](peach-common/src/test/java/com/peach/common/audit/PeachAuditFillerTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0349 | 11 | 错误 | `shouldRejectNullArgumentsWithReadableMessage() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-common/src/test/java/com/peach/common/constant/SaTokenConstantTest.java](peach-common/src/test/java/com/peach/common/constant/SaTokenConstantTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0351 | 10 | 错误 | `shouldIsolateApiPermissionCacheByOrganization() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-common/src/test/java/com/peach/common/exception/BusinessExceptionTest.java](peach-common/src/test/java/com/peach/common/exception/BusinessExceptionTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0353 | 10 | 错误 | `integerCodeConstructorKeepsProvidedCode() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-common/src/test/java/com/peach/common/key/KeyBuilderTest.java](peach-common/src/test/java/com/peach/common/key/KeyBuilderTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0357 | 94 | 错误 | `shouldExposePublicKeyDefinitionMetadata() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0358 | 106 | 错误 | `shouldRejectBlankKeyAndPattern() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0359 | 116 | 错误 | `shouldRejectNullTemplate() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0360 | 38 | 错误 | `MaintainedKey(String pattern, String moduleCode, String keyIntroduce, String valueIntroduce, String author) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-common/src/test/java/com/peach/common/loader/CustomServiceLoaderTest.java](peach-common/src/test/java/com/peach/common/loader/CustomServiceLoaderTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0365 | 34 | 错误 | `shouldLoadStandardSpiProviders() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0366 | 44 | 错误 | `shouldCacheLoadedProviders() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0367 | 55 | 错误 | `shouldSupportFindFirstAndLoadFirst() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0368 | 83 | 错误 | `shouldLoadFromFileWithCommentsAndDeduplication() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0369 | 108 | 错误 | `shouldValidateArguments() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-common/src/test/java/com/peach/common/response/ResponseTest.java](peach-common/src/test/java/com/peach/common/response/ResponseTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0371 | 10 | 错误 | `shouldCreateSuccessResponseWithData() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0372 | 20 | 错误 | `shouldCreateFailResponseFromStatusEnum() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0373 | 29 | 错误 | `shouldCreateParamErrorResponse() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-common/src/test/java/com/peach/common/unique/IdGeneratorTest.java](peach-common/src/test/java/com/peach/common/unique/IdGeneratorTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0377 | 21 | 错误 | `shouldGenerateValidUuidWithoutHyphen() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0378 | 34 | 错误 | `shouldGenerateValidNanoId() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0379 | 46 | 错误 | `shouldGenerateValidSnowflakeId() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0380 | 58 | 错误 | `shouldFallbackGracefullyToDefaultGenerator() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0381 | 71 | 错误 | `shouldSupportManualProviderRegistration() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0382 | 100 | 错误 | `shouldValidateSnowflakeConstructorBounds() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0383 | 118 | 错误 | `shouldGenerateUniqueIdsUnderConcurrency() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-common/src/test/java/com/peach/common/unique/SnowflakeIdGeneratorConfigTest.java](peach-common/src/test/java/com/peach/common/unique/SnowflakeIdGeneratorConfigTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0385 | 18 | 错误 | `shouldRejectOutOfRangeConfiguredWorkerId() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0386 | 27 | 错误 | `shouldRejectOutOfRangeConfiguredDatacenterId() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-common/src/test/java/com/peach/common/util/Base64UtilTest.java](peach-common/src/test/java/com/peach/common/util/Base64UtilTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0388 | 12 | 错误 | `shouldEncodeAndDecodeStandardBase64String() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-common/src/test/java/com/peach/common/util/PeachCollectionUtilTest.java](peach-common/src/test/java/com/peach/common/util/PeachCollectionUtilTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0391 | 13 | 错误 | `shouldCheckCollectionAndMapEmptiness() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-common/src/test/java/com/peach/common/util/StringUtilCompatibilityTest.java](peach-common/src/test/java/com/peach/common/util/StringUtilCompatibilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0393 | 10 | 错误 | `shouldKeepLegacyHelpersAndHandleNullSafely() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-common/src/test/java/com/peach/common/util/ThrowUtilTest.java](peach-common/src/test/java/com/peach/common/util/ThrowUtilTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0395 | 12 | 错误 | `shouldThrowProvidedExceptionWhenConditionIsTrue() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0396 | 26 | 错误 | `shouldThrowBusinessExceptionForMessage() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-common/src/test/java/com/peach/common/util/encrypt/EncryptRegisterTest.java](peach-common/src/test/java/com/peach/common/util/encrypt/EncryptRegisterTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0398 | 10 | 错误 | `shouldRejectBlankTypeWithReadableException() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-common/src/test/java/com/peach/common/util/encrypt/EncryptServiceTest.java](peach-common/src/test/java/com/peach/common/util/encrypt/EncryptServiceTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0400 | 17 | 错误 | `clearKeys() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0401 | 24 | 错误 | `aesEncryptIncludesRandomIvAndDecryptsPayload() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0402 | 38 | 错误 | `sm4EncryptIncludesRandomIvAndDecryptsPayload() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0403 | 52 | 错误 | `aesDecryptKeepsLegacyCbcCipherTextReadable() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0404 | 62 | 错误 | `missingConfiguredKeyFallsBackToClasspathDefaultKey() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0405 | 69 | 错误 | `legacyAesCbcEncrypt(String plainText) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/CaptchaCacheAutoconfigure.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/CaptchaCacheAutoconfigure.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0406 | 26 | 错误 | `captchaCacheService(CaptchaProperties captchaProperties, BeanFactory beanFactory) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/key/CaptchaRedisKey.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/key/CaptchaRedisKey.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0412 | 43 | 错误 | `CaptchaRedisKey(String pattern, String moduleCode, String keyIntroduce, String valueIntroduce, String author) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/limit/DefaultFrequencyLimitHandler.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/limit/DefaultFrequencyLimitHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0413 | 57 | 错误 | `validateGet(CaptchaVO captchaVO) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0414 | 145 | 复核 | `incrementOrInit(String key, long expireSeconds) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取key对应的值，不存在则初始化） |
| PC-0415 | 154 | 复核 | `getLongConfig(String key, String defaultValue) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取配置值，不存在则返回默认值） |
| PC-0416 | 162 | 复核 | `validateParams(CaptchaVO captchaVO) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（校验参数是否合法） |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/model/PointVO.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/model/PointVO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0417 | 38 | 错误 | `parseJson(String jsonStr) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/AbstractCacheService.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/AbstractCacheService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0418 | 127 | 复核 | `bindCacheService(CaptchaCacheService cacheService) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（当前上下文绑定的缓存 Service；自动配置注入同一个 Bean，避免静态工厂重复建实例） |
| PC-0419 | 150 | 错误 | `applyConfig(Properties config) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0420 | 186 | 错误 | `invokeFrequencyLimit(CaptchaVO captchaVO, boolean check) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0421 | 224 | 错误 | `getValidateClientId(CaptchaVO captchaVO) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0422 | 239 | 复核 | `validatedReq(Response resp) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（验证请求结果   Verify request result） |
| PC-0423 | 276 | 复核 | `setCaptchaCahche(String captchaKey,String captchaValue) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（设置验证码缓存   Set verification code cache） |
| PC-0424 | 286 | 复核 | `existCaptchaKey(String captchaKey) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（验证码缓存是否存在   Captcha cache exists） |
| PC-0425 | 295 | 复核 | `deleteCaptchKey(String captchaKey) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（删除验证码缓存   Delete verification code cache） |
| PC-0426 | 311 | 复核 | `consumeCaptchaByKey(String captchaKey) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（原子消费验证码，防止并发验证重复使用相同凭证） |
| PC-0427 | 315 | 错误 | `getEnOrChLength(String s) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/BlockPuzzleCaptchaServiceImpl.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/BlockPuzzleCaptchaServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0430 | 225 | 错误 | `extracted(final BufferedImage slidingOriginalImage, final String slidingBlockingBase64, final int slidingOriginalWidth, final int slidingBlockingWidth, final int x) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0431 | 296 | 错误 | `cutByTemplate(BufferedImage oriImage, BufferedImage templateImage, BufferedImage newImage, int x) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0432 | 334 | 错误 | `readPixel(BufferedImage img, int x, int y, int[] pixels) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0433 | 359 | 错误 | `fillMatrix(int[][] matrix, int[] values) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0434 | 368 | 错误 | `avgMatrix(int[][] matrix) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0435 | 402 | 错误 | `generateSlidingPoint(int slidingOriginalWidth, int slidingOriginalHeight, int slidingBlockingWidth, int slidingBlockingHeight) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/ClickWordCaptchServiceImpl.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/ClickWordCaptchServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0436 | 62 | 错误 | `init(Properties config) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0437 | 94 | 错误 | `get(CaptchaVO captchaVO) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0438 | 122 | 错误 | `check(CaptchaVO captchaVO) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/KnowledgeCaptchaServiceImpl.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/KnowledgeCaptchaServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0440 | 173 | 错误 | `checkAnswer(String right, String user) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0441 | 182 | 错误 | `generateImage(String text) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0442 | 212 | 错误 | `drawInterference(Graphics2D g) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/RotatePuzzleCaptchaServiceImpl.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/RotatePuzzleCaptchaServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0445 | 206 | 错误 | `parseUserAngle(String pointJson, String secretKey) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/cache/MemoryCaptchaCacheService.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/cache/MemoryCaptchaCacheService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0450 | 100 | 复核 | `cleanExpired() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（清理过期键，只有内部显式调用和写入超限时才触发扫描） |
| PC-0451 | 109 | 错误 | `readCurrent(String key) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0452 | 121 | 错误 | `enforceCapacity(Instant now) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0453 | 131 | 错误 | `validateWrite(String key, String value, long ttl) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/util/AesUtil.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/util/AesUtil.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0458 | 39 | 复核 | `getKey() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取随机key） |
| PC-0459 | 50 | 复核 | `binary(byte[] bytes, int radix) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（将byte[]转为各种进制的字符串） |
| PC-0460 | 60 | 复核 | `base64Encode(byte[] bytes) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（base 64 encode） |
| PC-0461 | 69 | 复核 | `base64Decode(String base64Code) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（base 64 decode） |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/util/CaptchaImageUtil.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/util/CaptchaImageUtil.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0468 | 242 | 错误 | `openClasspathResource(ClassLoader classLoader, String completePath) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0469 | 321 | 复核 | `getPicClickImage() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取图片点击验证码图片   Get image click verification code ） |
| PC-0470 | 329 | 复核 | `getSlidingImage() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取滑动验证码图片   Get sliding verification code image） |
| PC-0471 | 337 | 复核 | `getSlidingBlockImage() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取滑动验证码图片   Get sliding verification code image） |
| PC-0472 | 345 | 复核 | `getRotateImage() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取旋转验证码图片   Get rotation verification code image） |
| PC-0473 | 353 | 复核 | `getRotateBlockImage() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取旋转验证码图片   Get rotation verification code image） |
| PC-0474 | 156 | 错误 | `ImageSet(Map<String, String> slidingOriginal, Map<String, String> slidingBlock, Map<String, String> rotateOriginal, Map<String, String> rotateBlock, Map<String, String> picClick) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0475 | 199 | 错误 | `sample(Map<String, String> values) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/util/FileCopyUtil.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/util/FileCopyUtil.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0479 | 32 | 复核 | `FileCopyUtil() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（Utility class: prevent instantiation   工具类禁止实例化） |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/util/JsonUtil.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/util/JsonUtil.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0481 | 64 | 错误 | `toJsonString(Object object) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/test/java/com/peach/captcha/key/CaptchaRedisKeyTest.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/test/java/com/peach/captcha/key/CaptchaRedisKeyTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0483 | 18 | 错误 | `shouldBuildRunningCaptchaKeys() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/test/java/com/peach/captcha/service/CaptchaCacheAtomicityTest.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/test/java/com/peach/captcha/service/CaptchaCacheAtomicityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0485 | 37 | 错误 | `shouldConsumeCredentialOnlyOnceAcrossConcurrentRequests() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0486 | 58 | 错误 | `shouldApplyGetLimitUsingAtomicCounter() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/test/java/com/peach/captcha/service/CaptchaContextIsolationTest.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/test/java/com/peach/captcha/service/CaptchaContextIsolationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0488 | 32 | 错误 | `shouldCreateIndependentServicesPerContextWithoutSharingSettings() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0489 | 51 | 错误 | `capacityLimitMustRejectWithoutClearingActiveCredentials() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0490 | 113 | 错误 | `config(String watermark) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/test/java/com/peach/captcha/service/CaptchaImageResourcesTest.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/test/java/com/peach/captcha/service/CaptchaImageResourcesTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0491 | 22 | 错误 | `defaultImagesLoadWithoutErrorsAndKeepRotationImageAvailable() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-captcha/peach-captcha-quickstart/src/main/java/com/peach/captcha/quickstart/example/CaptchaCheckExample.java](peach-component/peach-captcha/peach-captcha-quickstart/src/main/java/com/peach/captcha/quickstart/example/CaptchaCheckExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0492 | 89 | 错误 | `newCheckRequest(CaptchaVO generated, String plainAnswer) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0493 | 98 | 错误 | `readCachedAnswer(String token) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0494 | 110 | 错误 | `encrypt(String plainAnswer, String secretKey) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-captcha/peach-captcha-quickstart/src/main/java/com/peach/captcha/quickstart/runner/CaptchaDemoRunner.java](peach-component/peach-captcha/peach-captcha-quickstart/src/main/java/com/peach/captcha/quickstart/runner/CaptchaDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0497 | 39 | 错误 | `runGenerateAndPass() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0498 | 53 | 错误 | `runReject() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-captcha/peach-captcha-quickstart/src/test/java/com/peach/captcha/quickstart/CaptchaCapabilityTest.java](peach-component/peach-captcha/peach-captcha-quickstart/src/test/java/com/peach/captcha/quickstart/CaptchaCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0499 | 42 | 错误 | `shouldGenerateThenCheckAndVerify() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0500 | 64 | 错误 | `shouldRejectWrongAnswer() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0501 | 72 | 错误 | `shouldRejectExpiredAndMissingToken() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-captcha/peach-captcha-quickstart/src/test/java/com/peach/quickstart/QuickstartBootstrapTest.java](peach-component/peach-captcha/peach-captcha-quickstart/src/test/java/com/peach/quickstart/QuickstartBootstrapTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0502 | 23 | 错误 | `shouldExposeSingleSpringBootApplicationEntryPoint() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-code/peach-code-autoconfigure/src/main/java/com/peach/code/CodeGeneratorException.java](peach-component/peach-code/peach-code-autoconfigure/src/main/java/com/peach/code/CodeGeneratorException.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0503 | 19 | 复核 | `CodeGeneratorException(String message) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用指定消息创建异常） |
| PC-0504 | 29 | 复核 | `CodeGeneratorException(String message, Throwable cause) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用指定消息和原始异常创建异常） |

### [peach-component/peach-code/peach-code-autoconfigure/src/main/java/com/peach/code/autoconfigure/CodeProperties.java](peach-component/peach-code/peach-code-autoconfigure/src/main/java/com/peach/code/autoconfigure/CodeProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0505 | 39 | 复核 | `isRedisEnabled() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（Redis 水位同步开关） |
| PC-0506 | 45 | 复核 | `setRedisEnabled(boolean redisEnabled) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0507 | 51 | 复核 | `getRedisKeyPrefix() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0508 | 57 | 复核 | `setRedisKeyPrefix(String redisKeyPrefix) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |

### [peach-component/peach-code/peach-code-autoconfigure/src/main/java/com/peach/code/autoconfigure/PeachCodeAutoConfiguration.java](peach-component/peach-code/peach-code-autoconfigure/src/main/java/com/peach/code/autoconfigure/PeachCodeAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0513 | 47 | 复核 | `codeGenerator(JdbcTemplate jdbcTemplate, CodeProperties properties, ObjectProvider<CodeSequenceCoordinator> coordinatorProvider) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建默认 MySQL 唯一事实源编码生成器） |

### [peach-component/peach-code/peach-code-autoconfigure/src/main/java/com/peach/code/autoconfigure/PeachCodeGenerator.java](peach-component/peach-code/peach-code-autoconfigure/src/main/java/com/peach/code/autoconfigure/PeachCodeGenerator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0514 | 55 | 复核 | `PeachCodeGenerator(JdbcTemplate jdbcTemplate, CodeProperties properties, PlatformTransactionManager transactionManager) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建仅使用数据库持久化分配的实例） |
| PC-0515 | 60 | 错误 | `PeachCodeGenerator(JdbcTemplate jdbcTemplate, CodeProperties properties, PlatformTransactionManager transactionManager, CodeSequenceCoordinator coordinator) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0516 | 82 | 错误 | `next(String codeType) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0517 | 95 | 错误 | `allocate(String codeType) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0518 | 132 | 错误 | `maxValue(int width) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0519 | 140 | 错误 | `validatePart(String value, String name) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-code/peach-code-autoconfigure/src/main/java/com/peach/code/autoconfigure/RedisCodeSequenceCoordinator.java](peach-component/peach-code/peach-code-autoconfigure/src/main/java/com/peach/code/autoconfigure/RedisCodeSequenceCoordinator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0526 | 44 | 错误 | `RedisCodeSequenceCoordinator(StringRedisTemplate redis, CodeProperties properties) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-code/peach-code-autoconfigure/src/test/java/com/peach/code/autoconfigure/CodeAutoConfigurationStartupTest.java](peach-component/peach-code/peach-code-autoconfigure/src/test/java/com/peach/code/autoconfigure/CodeAutoConfigurationStartupTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0529 | 31 | 错误 | `shouldBackOffWithoutJdbcInsteadOfFailingApplicationContext() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0530 | 39 | 错误 | `shouldProvideCodeGeneratorWhenJdbcAndTransactionsExist() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0531 | 49 | 错误 | `optionalRedisClassesMayBeAbsent() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-code/peach-code-autoconfigure/src/test/java/com/peach/code/autoconfigure/MysqlCodeAllocationTest.java](peach-component/peach-code/peach-code-autoconfigure/src/test/java/com/peach/code/autoconfigure/MysqlCodeAllocationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0532 | 44 | 错误 | `setup() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0533 | 59 | 错误 | `directRuleEditsApplyWithoutRestartAndDoNotResetSequence() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0534 | 70 | 错误 | `collisionWithHistoricalFormatFailsAndRollsBackWatermark() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0535 | 80 | 错误 | `overflowRejectsWithoutReservingAnything() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0536 | 88 | 错误 | `businessRollbackDoesNotRecycleCommittedAllocation() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0537 | 97 | 错误 | `redisAheadValueMustBeCommittedAndLossCannotRecycleIt() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0538 | 107 | 错误 | `redisFailureKeepsUsingTheSameDurableAllocatorAndRecoversFromItsWatermark() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0539 | 120 | 错误 | `databaseFailureAfterRedisReservationRollsBackLedgerAndRecoverySkipsReservation() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0540 | 135 | 错误 | `disabledMissingAndInvalidRulesFailClosed() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0541 | 145 | 错误 | `eighteenDigitNumbersRemainExact() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0542 | 152 | 错误 | `twoInstancesSerializeAllocationsForTheSameType() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-code/peach-code-autoconfigure/src/test/java/com/peach/code/autoconfigure/MysqlCodeConcurrentIntegrationTest.java](peach-component/peach-code/peach-code-autoconfigure/src/test/java/com/peach/code/autoconfigure/MysqlCodeConcurrentIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0544 | 66 | 错误 | `prepareRule() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0545 | 105 | 错误 | `twoInstancesMustAllocateEachNumberExactlyOnce() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0546 | 134 | 错误 | `injectedDatabaseUpdateFailureMustNotReturnASequenceOrFallbackToRedis() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0547 | 150 | 错误 | `redisLossAndMysqlOnlyInstanceKeepOneDurableSequence() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0548 | 160 | 错误 | `changedMysqlRulesAndResetWatermarkNeverRewriteOrReuseIssuedCodes() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-code/peach-code-autoconfigure/src/test/java/com/peach/code/autoconfigure/RedisCodeCoordinationIntegrationTest.java](peach-component/peach-code/peach-code-autoconfigure/src/test/java/com/peach/code/autoconfigure/RedisCodeCoordinationIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0551 | 37 | 错误 | `setup() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0552 | 55 | 错误 | `lossBehindAndAheadStatesReconcileWithoutReusingDurableNumbers() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0553 | 65 | 错误 | `eighteenDigitRedisSequenceIsExactAndOverflowIsRejected() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-code/peach-code-quickstart/src/main/java/com/peach/code/quickstart/PeachCodeQuickstartApplication.java](peach-component/peach-code/peach-code-quickstart/src/main/java/com/peach/code/quickstart/PeachCodeQuickstartApplication.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0555 | 21 | 复核 | `main(String[] args) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（启动业务编码生成器示例应用） |

### [peach-component/peach-code/peach-code-quickstart/src/main/java/com/peach/code/quickstart/runner/CodeDemoRunner.java](peach-component/peach-code/peach-code-quickstart/src/main/java/com/peach/code/quickstart/runner/CodeDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0557 | 35 | 错误 | `runSequentialDemo() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0558 | 42 | 错误 | `runIsolationDemo() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-code/peach-code-quickstart/src/test/java/com/peach/code/quickstart/CodeCapabilityTest.java](peach-component/peach-code/peach-code-quickstart/src/test/java/com/peach/code/quickstart/CodeCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0559 | 48 | 错误 | `shouldAllocateSequentialCodesForTheSameType() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0560 | 57 | 错误 | `shouldIsolateSequencesByType() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0561 | 66 | 错误 | `shouldRejectIllegalType() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-code/peach-code-quickstart/src/test/java/com/peach/code/quickstart/config/InMemoryCodeGeneratorConfiguration.java](peach-component/peach-code/peach-code-quickstart/src/test/java/com/peach/code/quickstart/config/InMemoryCodeGeneratorConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0562 | 24 | 复核 | `codeGenerator() 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（提供可重置的内存发号器，同时作为 {@link CodeGenerator} 注入点） |

### [peach-component/peach-code/peach-code-quickstart/src/test/java/com/peach/code/quickstart/generator/InMemoryCodeGenerator.java](peach-component/peach-code/peach-code-quickstart/src/test/java/com/peach/code/quickstart/generator/InMemoryCodeGenerator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0563 | 38 | 错误 | `next(String codeType) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0564 | 58 | 复核 | `reset() 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（清空全部内存序号，供测试隔离） |
| PC-0565 | 62 | 错误 | `format(String prefix, long value, int width) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0566 | 72 | 错误 | `validatePart(String value, String name) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-code/peach-code-quickstart/src/test/java/com/peach/quickstart/QuickstartBootstrapTest.java](peach-component/peach-code/peach-code-quickstart/src/test/java/com/peach/quickstart/QuickstartBootstrapTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0570 | 23 | 错误 | `shouldExposeSingleSpringBootApplicationEntryPoint() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/Idempotency/SimpleIdempotencyStore.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/Idempotency/SimpleIdempotencyStore.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0574 | 164 | 错误 | `removeExpired(String key, Entry expected) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0575 | 170 | 错误 | `cleanExpired(Instant now) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0576 | 179 | 错误 | `requireCurrentClaim(Entry current, String token) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/autoconfigure/EmailAutoConfiguration.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/autoconfigure/EmailAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0579 | 46 | 错误 | `providerRouter(EmailProperties props) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0580 | 78 | 错误 | `idempotencyStore(EmailProperties properties) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0581 | 108 | 错误 | `smtpConnectionProvider() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/autoconfigure/EmailProperties.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/autoconfigure/EmailProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0584 | 39 | 复核 | `getDefaultProvider() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（默认提供商名称，自动发送时优先尝试该提供商） |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/build/MimeMessageBuilder.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/build/MimeMessageBuilder.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0585 | 53 | 错误 | `applyHeaders(MimeMessage mime, EmailMessage message) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0586 | 76 | 错误 | `applyBody(MimeMessage mime, EmailMessage message) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0587 | 89 | 错误 | `buildMixedContent(EmailMessage message, boolean hasAttachments, boolean hasInline, boolean hasHtml, boolean hasText) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0588 | 102 | 错误 | `buildAlternativeContent(EmailMessage message, boolean hasInline, boolean hasHtml, boolean hasText) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0589 | 129 | 错误 | `applySimpleBody(MimeMessage mime, EmailMessage message, boolean hasHtml, boolean hasText) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/core/Attachment.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/core/Attachment.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0613 | 40 | 复核 | `Attachment(String filename, String contentType, String disposition) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用数据源（流式读取）的构造方法，适合大附件场景） |
| PC-0614 | 50 | 错误 | `content() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/core/EmailContext.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/core/EmailContext.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0615 | 46 | 错误 | `EmailContext(String host, int port, boolean ssl, String username, String password, Properties extra) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0616 | 67 | 错误 | `getExtra() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/core/EmailMessage.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/core/EmailMessage.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0617 | 76 | 错误 | `EmailMessage(Builder b) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0618 | 283 | 复核 | `build() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（生成不可变的邮件对象） |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/core/InlineResource.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/core/InlineResource.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0619 | 29 | 复核 | `content() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（返回二进制内容的防御性拷贝） |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/enums/EmailProviderEnum.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/enums/EmailProviderEnum.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0620 | 23 | 错误 | `EmailProviderEnum(String name, String smtpServer,String port) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/retry/SimpleRetryPolicy.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/retry/SimpleRetryPolicy.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0623 | 22 | 错误 | `SimpleRetryPolicy(int maxAttempts, long delayMillis) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/router/ProviderRouter.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/router/ProviderRouter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0625 | 46 | 错误 | `ProviderRouter() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0626 | 64 | 复核 | `setContext(String name, EmailContext context) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（设置提供商上下文（主机、端口、账号）） |
| PC-0627 | 69 | 复核 | `setPriority(String name, int priority) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（设置提供商优先级（越小越优先）） |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/service/EmailSendService.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/service/EmailSendService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0628 | 46 | 错误 | `EmailSendService(ProviderRouter router, IdempotencyStore idempotencyStore, RetryPolicy retryPolicy, String defaultProvider) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0629 | 106 | 错误 | `sendWithClaim(EmailMessage message, String key, ClaimingIdempotencyStore claims) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/smtp/AbstractTransport.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/smtp/AbstractTransport.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0631 | 40 | 错误 | `send(EmailMessage emailMessage, EmailContext context) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/smtp/ThreadSmtpConnectionProvider.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/smtp/ThreadSmtpConnectionProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0637 | 71 | 错误 | `resetTransportIfStale(Holder holder, String key) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0638 | 83 | 错误 | `closeTransportQuietly(Transport transport) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/template/FreeMarkerTemplateRenderer.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/template/FreeMarkerTemplateRenderer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0640 | 22 | 错误 | `FreeMarkerTemplateRenderer() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0641 | 28 | 错误 | `render(String templatePath, Map<String, Object> data) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/template/TemplateManager.java](peach-component/peach-email/peach-email-autoconfigure/src/main/java/com/peach/email/template/TemplateManager.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0642 | 26 | 错误 | `TemplateManager(TemplateRenderer renderer, List<TemplateResolver> extraResolvers) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-email/peach-email-autoconfigure/src/test/java/com/peach/email/build/MimeMessageBuilderResourceTest.java](peach-component/peach-email/peach-email-autoconfigure/src/test/java/com/peach/email/build/MimeMessageBuilderResourceTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0648 | 28 | 错误 | `shouldRejectMissingAttachmentPayload() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0649 | 39 | 错误 | `shouldRejectMissingInlineResourceFile() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0650 | 51 | 错误 | `basicMessage() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-email/peach-email-autoconfigure/src/test/java/com/peach/email/idempotency/EmailAtomicIdempotencyTest.java](peach-component/peach-email/peach-email-autoconfigure/src/test/java/com/peach/email/idempotency/EmailAtomicIdempotencyTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0652 | 50 | 错误 | `sameKeyMustNotSendTwiceWhileFirstCallIsInFlight() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0653 | 85 | 错误 | `unknownStateShouldBlockReclaimUntilExpiryAndCapacityShouldBeBounded() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0654 | 102 | 错误 | `staleTokenCannotCompleteAnotherClaim() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0655 | 113 | 错误 | `independentKeysShouldRespectCapacityAndReleaseClaimTokensConcurrently() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0656 | 152 | 错误 | `message(String key) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-email/peach-email-autoconfigure/src/test/java/com/peach/email/service/EmailDeliveryClassificationTest.java](peach-component/peach-email/peach-email-autoconfigure/src/test/java/com/peach/email/service/EmailDeliveryClassificationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0658 | 35 | 错误 | `unknownDeliveryMustStopRetryAndFallback() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0659 | 59 | 错误 | `permanentPreSendFailureMustNotRetry() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0660 | 82 | 错误 | `message() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-email/peach-email-autoconfigure/src/test/java/com/peach/email/template/TemplateManagerTest.java](peach-component/peach-email/peach-email-autoconfigure/src/test/java/com/peach/email/template/TemplateManagerTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0662 | 22 | 错误 | `shouldRenderFirstNonBlankResolvedPath() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0663 | 34 | 错误 | `shouldFallBackToBuiltInTemplate() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0664 | 42 | 错误 | `shouldRejectUnknownTemplateBeforeRendering() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/config/EmailExtensionConfiguration.java](peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/config/EmailExtensionConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0666 | 33 | 复核 | `retryPolicy(int attempts, long delayMillis) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（固定延迟策略仍服从发送服务对失败分类的约束） |
| PC-0667 | 46 | 复核 | `idempotencyStore(Duration retention, int maxEntries) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（进程内 TTL 演示；多实例必须提供共享持久化 ClaimingIdempotencyStore） |

### [peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/example/AttachmentEmailExample.java](peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/example/AttachmentEmailExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0668 | 35 | 错误 | `AttachmentEmailExample(EmailSendService emailSendService, String from, String to, String provider) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/example/IdempotentSendExample.java](peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/example/IdempotentSendExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0670 | 29 | 错误 | `IdempotentSendExample(EmailSendService emailSendService, String from, String to) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/example/TemplateEmailExample.java](peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/example/TemplateEmailExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0672 | 30 | 错误 | `TemplateEmailExample(TemplateManager templates, EmailSendService sender, String from, String to) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/example/WelcomeEmailExample.java](peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/example/WelcomeEmailExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0673 | 31 | 错误 | `WelcomeEmailExample(EmailSendService emailSendService, String from, String to, String provider) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/retry/FixedDelayRetryPolicy.java](peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/retry/FixedDelayRetryPolicy.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0675 | 21 | 错误 | `FixedDelayRetryPolicy(int maxAttempts, long delayMillis) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/runner/EmailDemoRunner.java](peach-component/peach-email/peach-email-quickstart/src/main/java/com/peach/email/quickstart/runner/EmailDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0677 | 34 | 错误 | `EmailDemoRunner(WelcomeEmailExample welcome, AttachmentEmailExample attachments, TemplateEmailExample templates, IdempotentSendExample idempotency, String scenario, String notificationId, String displayName) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0678 | 60 | 错误 | `requireSuccess(SendResult result) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-email/peach-email-quickstart/src/test/java/com/peach/email/quickstart/EmailCapabilityTest.java](peach-component/peach-email/peach-email-quickstart/src/test/java/com/peach/email/quickstart/EmailCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0681 | 54 | 错误 | `welcomeShouldSendTextAndHtmlOnce() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0682 | 65 | 错误 | `sendAutoShouldSkipDuplicateIdempotencyKey() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0683 | 72 | 错误 | `attachmentShouldReachMockTransport() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-email/peach-email-quickstart/src/test/java/com/peach/email/quickstart/FixedDelayRetryPolicyTest.java](peach-component/peach-email/peach-email-quickstart/src/test/java/com/peach/email/quickstart/FixedDelayRetryPolicyTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0685 | 22 | 错误 | `shouldAcceptTheServicesClassifiedBeforeSendFailure() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0686 | 31 | 错误 | `shouldRejectAuthenticationAddressAndUnclassifiedFailures() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-email/peach-email-quickstart/src/test/java/com/peach/email/quickstart/TemplateEmailCapabilityTest.java](peach-component/peach-email/peach-email-quickstart/src/test/java/com/peach/email/quickstart/TemplateEmailCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0688 | 49 | 错误 | `shouldSendRenderedTemplateThroughConfiguredService() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-email/peach-email-quickstart/src/test/java/com/peach/email/quickstart/config/MockEmailTransportConfiguration.java](peach-component/peach-email/peach-email-quickstart/src/test/java/com/peach/email/quickstart/config/MockEmailTransportConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0689 | 36 | 复核 | `MockEmailTransportConfiguration(ProviderRouter providerRouter) 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（提供商路由器） |
| PC-0690 | 41 | 错误 | `registerMockProvider() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0691 | 51 | 复核 | `getMockEmailTransport() 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（Mock 传输，供测试断言发送次数） |
| PC-0692 | 115 | 错误 | `reset() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-email/peach-email-quickstart/src/test/java/com/peach/quickstart/QuickstartBootstrapTest.java](peach-component/peach-email/peach-email-quickstart/src/test/java/com/peach/quickstart/QuickstartBootstrapTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0694 | 23 | 错误 | `shouldExposeSingleSpringBootApplicationEntryPoint() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-initialize/peach-initialize-autoconfigure/src/main/java/com/peach/initialize/impl/composite/AbstractComposite.java](peach-component/peach-initialize/peach-initialize-autoconfigure/src/main/java/com/peach/initialize/impl/composite/AbstractComposite.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0700 | 57 | 复核 | `add(AbstractComposite<T> abstractComposite) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（将子组件添加到当前组件的子列表中） |

### [peach-component/peach-initialize/peach-initialize-autoconfigure/src/main/java/com/peach/initialize/impl/composite/CompositeContainer.java](peach-component/peach-initialize/peach-initialize-autoconfigure/src/main/java/com/peach/initialize/impl/composite/CompositeContainer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0701 | 26 | 错误 | `init(ConfigurableApplicationContext context) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-initialize/peach-initialize-quickstart/src/main/java/com/peach/initialize/quickstart/example/HandlerOrderExample.java](peach-component/peach-initialize/peach-initialize-quickstart/src/main/java/com/peach/initialize/quickstart/example/HandlerOrderExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0702 | 33 | 复核 | `executedHandlers() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（业务 Handler 的实际执行顺序） |
| PC-0703 | 40 | 复核 | `warmupOrder() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（预热 Handler 的编排顺序） |
| PC-0704 | 47 | 复核 | `resourceCheckOrder() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（资源检查 Handler 的编排顺序） |

### [peach-component/peach-initialize/peach-initialize-quickstart/src/main/java/com/peach/initialize/quickstart/example/WarmupStatusExample.java](peach-component/peach-initialize/peach-initialize-quickstart/src/main/java/com/peach/initialize/quickstart/example/WarmupStatusExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0706 | 25 | 复核 | `isWarmedUp() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（预热是否已在启动编排中完成） |
| PC-0707 | 32 | 复核 | `warmupPayload() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（预热结果摘要，未完成时为 {@code null}） |

### [peach-component/peach-initialize/peach-initialize-quickstart/src/main/java/com/peach/initialize/quickstart/runner/InitializeDemoRunner.java](peach-component/peach-initialize/peach-initialize-quickstart/src/main/java/com/peach/initialize/quickstart/runner/InitializeDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0708 | 39 | 错误 | `runWarmupDemo() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0709 | 49 | 错误 | `runOrderDemo() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-initialize/peach-initialize-quickstart/src/main/java/com/peach/initialize/quickstart/status/InitializeStatus.java](peach-component/peach-initialize/peach-initialize-quickstart/src/main/java/com/peach/initialize/quickstart/status/InitializeStatus.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0710 | 40 | 复核 | `recordStage(String stage) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（记录已实际到达的生命周期阶段，不将不同阶段的顺序当成 executeOrder 契约） |
| PC-0711 | 49 | 复核 | `lifecycleStages() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取已实际执行的阶段快照） |
| PC-0712 | 58 | 复核 | `record(String handlerName) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（记录一次 Handler 执行，顺序即编排结果） |
| PC-0713 | 85 | 复核 | `executedHandlers() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（已按实际执行顺序记录的 Handler 标识） |

### [peach-component/peach-initialize/peach-initialize-quickstart/src/test/java/com/peach/initialize/quickstart/AppStartedEventOnceTest.java](peach-component/peach-initialize/peach-initialize-quickstart/src/test/java/com/peach/initialize/quickstart/AppStartedEventOnceTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0717 | 27 | 错误 | `shouldExecuteOnlyOnceForOwnedContext() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0718 | 45 | 错误 | `shouldIgnoreEventsFromOtherContexts() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-initialize/peach-initialize-quickstart/src/test/java/com/peach/initialize/quickstart/InitializeCapabilityTest.java](peach-component/peach-initialize/peach-initialize-quickstart/src/test/java/com/peach/initialize/quickstart/InitializeCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0719 | 53 | 错误 | `shouldMarkWarmupSuccessAfterStartedEvent() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0720 | 60 | 错误 | `shouldExecuteSameTypeHandlersByExecuteOrder() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-initialize/peach-initialize-quickstart/src/test/java/com/peach/quickstart/QuickstartBootstrapTest.java](peach-component/peach-initialize/peach-initialize-quickstart/src/test/java/com/peach/quickstart/QuickstartBootstrapTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0721 | 23 | 错误 | `shouldExposeSingleSpringBootApplicationEntryPoint() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/autoconfigure/PeachMybatisMetricsAutoConfiguration.java](peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/autoconfigure/PeachMybatisMetricsAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0722 | 32 | 错误 | `sqlMetricRecorder(MeterRegistry meterRegistry) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/autoconfigure/PeachMybatisPageHelperAutoConfiguration.java](peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/autoconfigure/PeachMybatisPageHelperAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0723 | 32 | 错误 | `peachMybatisPageInterceptor(PeachMybatisProperties properties) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/autoconfigure/PeachMybatisSqlSessionFactoryPostProcessor.java](peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/autoconfigure/PeachMybatisSqlSessionFactoryPostProcessor.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0724 | 69 | 错误 | `applyJdbcTypeForNull(SqlSessionFactoryBean factoryBean) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/dialect/PeachDatabaseIdProvider.java](peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/dialect/PeachDatabaseIdProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0725 | 49 | 错误 | `productName(DataSource dataSource) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/interceptor/SqlCostInterceptor.java](peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/interceptor/SqlCostInterceptor.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0732 | 56 | 错误 | `SqlCostInterceptor(PeachMybatisProperties properties, SqlMetricRecorder metricRecorder) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0733 | 96 | 错误 | `writeLog(SqlDetail sqlDetail, StopWatch watch, boolean slow) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0734 | 133 | 错误 | `writeStatement(boolean warn, String statementId, StatementText text, StopWatch watch) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0735 | 165 | 错误 | `warnMissingWhere(SqlDetail sqlDetail) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0736 | 172 | 错误 | `warnLargeResult(String statementId, Object result) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0737 | 179 | 错误 | `detail(Object statementHandler) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0738 | 214 | 错误 | `SqlDetail(String id, String sql, MappedStatement mappedStatement, BoundSql boundSql) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0739 | 221 | 错误 | `values() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/sql/ExecutableSqlRenderer.java](peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/sql/ExecutableSqlRenderer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0742 | 134 | 错误 | `hex(byte[] bytes) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0743 | 155 | 错误 | `indexOfQuotedEnd(String sql, int openIndex, char quote) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/sql/SqlParameters.java](peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/sql/SqlParameters.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0747 | 103 | 错误 | `read(Configuration configuration, BoundSql boundSql, TypeHandlerRegistry typeHandlerRegistry, Object parameterObject, String property) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/sql/SqlTexts.java](peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/sql/SqlTexts.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0748 | 34 | 错误 | `stripLiteralsAndComments(String sql) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0749 | 69 | 错误 | `indexOfQuotedEnd(String sql, int openIndex, char quote) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/test/java/com/peach/mybatis/autoconfigure/PeachMybatisAutoConfigurationTest.java](peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/test/java/com/peach/mybatis/autoconfigure/PeachMybatisAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0752 | 28 | 错误 | `shouldRegisterDatabaseIdAndInterceptors() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0753 | 38 | 错误 | `shouldBackOffWhenDisabled() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/test/java/com/peach/mybatis/sql/DatabaseIdsTest.java](peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/test/java/com/peach/mybatis/sql/DatabaseIdsTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0754 | 17 | 错误 | `shouldMatchKnownProducts() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/test/java/com/peach/mybatis/sql/ExecutableSqlRendererTest.java](peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/test/java/com/peach/mybatis/sql/ExecutableSqlRendererTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0755 | 19 | 错误 | `shouldInlineParameters() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0756 | 29 | 错误 | `shouldKeepPlaceholderInsideLiteralAndComment() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/test/java/com/peach/mybatis/sql/SqlParameterLogSafetyTest.java](peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/test/java/com/peach/mybatis/sql/SqlParameterLogSafetyTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0757 | 20 | 错误 | `shouldExposeTypesWithoutCredentials() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0758 | 27 | 错误 | `shouldLimitDisplayedParameterTypes() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/test/java/com/peach/mybatis/sql/SqlTextsTest.java](peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/test/java/com/peach/mybatis/sql/SqlTextsTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0759 | 17 | 错误 | `shouldDetectWriteWithoutWhere() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/autoconfigure/PeachObservabilityAutoConfiguration.java](peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/autoconfigure/PeachObservabilityAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0760 | 34 | 复核 | `requestIdGenerator() 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建默认请求 ID 生成器） |
| PC-0761 | 47 | 复核 | `requestIdResolver(PeachObservabilityProperties properties, RequestIdGenerator generator) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建请求 ID 解析器） |

### [peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/autoconfigure/PeachRocketMetricsAutoConfiguration.java](peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/autoconfigure/PeachRocketMetricsAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0763 | 39 | 复核 | `mqMetrics(MeterRegistry registry) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（在监控端与 RocketMQ SPI 均存在时注册低基数指标收集器） |

### [peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/autoconfigure/PeachRocketObservabilityAutoConfiguration.java](peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/autoconfigure/PeachRocketObservabilityAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0764 | 40 | 复核 | `mqTraceContextPropagator(Tracer tracer, Propagator propagator) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建 RocketMQ 的 Micrometer 链路上下文传播器） |

### [peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/autoconfigure/PeachServletObservabilityAutoConfiguration.java](peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/autoconfigure/PeachServletObservabilityAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0765 | 44 | 复核 | `peachRequestIdServletFilter(PeachObservabilityProperties properties, RequestIdResolver resolver) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建 Servlet 请求 ID 过滤器） |

### [peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/core/RequestIdResolver.java](peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/core/RequestIdResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0766 | 76 | 错误 | `validateProperties(PeachObservabilityProperties.RequestId properties) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/core/UuidRequestIdGenerator.java](peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/core/UuidRequestIdGenerator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0767 | 20 | 错误 | `generate() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/messaging/MicrometerMqMetrics.java](peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/messaging/MicrometerMqMetrics.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0769 | 55 | 错误 | `safeOutcome(String value) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/messaging/MicrometerMqTraceContextPropagator.java](peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/messaging/MicrometerMqTraceContextPropagator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0770 | 30 | 复核 | `MicrometerMqTraceContextPropagator(Tracer tracer, Propagator propagator) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建 Micrometer MQ 链路传播器） |

### [peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/web/RequestIdServletFilter.java](peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/web/RequestIdServletFilter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0772 | 36 | 复核 | `RequestIdServletFilter(PeachObservabilityProperties.RequestId properties, RequestIdResolver resolver) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建 Servlet 请求 ID 过滤器） |
| PC-0773 | 45 | 错误 | `shouldNotFilterAsyncDispatch() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0774 | 67 | 错误 | `restoreMdc(String previousRequestId) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-observability/peach-observability-autoconfigure/src/test/java/com/peach/observability/autoconfigure/PeachObservabilityAutoConfigurationTest.java](peach-component/peach-observability/peach-observability-autoconfigure/src/test/java/com/peach/observability/autoconfigure/PeachObservabilityAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0775 | 25 | 错误 | `shouldCreateDefaultRequestIdInfrastructure() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0776 | 39 | 错误 | `shouldAllowCustomRequestIdGenerator() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-observability/peach-observability-autoconfigure/src/test/java/com/peach/observability/autoconfigure/PeachServletObservabilityAutoConfigurationTest.java](peach-component/peach-observability/peach-observability-autoconfigure/src/test/java/com/peach/observability/autoconfigure/PeachServletObservabilityAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0778 | 25 | 错误 | `shouldNotRegisterServletFilterWhenRequestIdDisabled() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0779 | 35 | 错误 | `shouldRegisterServletFilterWhenEnabled() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-observability/peach-observability-autoconfigure/src/test/java/com/peach/observability/core/RequestIdResolverTest.java](peach-component/peach-observability/peach-observability-autoconfigure/src/test/java/com/peach/observability/core/RequestIdResolverTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0780 | 20 | 错误 | `shouldReuseTrustedValidRequestId() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0781 | 28 | 错误 | `shouldGenerateRequestIdWhenIncomingValueIsUntrusted() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0782 | 37 | 错误 | `shouldRejectGeneratorWithUnsafeValue() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-observability/peach-observability-autoconfigure/src/test/java/com/peach/observability/messaging/MicrometerMqMetricsTest.java](peach-component/peach-observability/peach-observability-autoconfigure/src/test/java/com/peach/observability/messaging/MicrometerMqMetricsTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0784 | 19 | 错误 | `shouldRecordCountersAndTimersWithoutDynamicIdentifiers() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0785 | 37 | 错误 | `shouldReduceUnknownValuesToStableLowCardinalityLabels() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-observability/peach-observability-autoconfigure/src/test/java/com/peach/observability/web/RequestIdServletFilterTest.java](peach-component/peach-observability/peach-observability-autoconfigure/src/test/java/com/peach/observability/web/RequestIdServletFilterTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0786 | 26 | 错误 | `asyncRedispatchPreservesOriginalRequestIdAndRestoresThreadMdc() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0787 | 53 | 错误 | `shouldExposeRequestIdAndRestoreMdc() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-scheduler/peach-scheduler-autoconfigure/src/main/java/com/peach/scheduler/PeachJobExecutorAutoConfiguration.java](peach-component/peach-scheduler/peach-scheduler-autoconfigure/src/main/java/com/peach/scheduler/PeachJobExecutorAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0788 | 44 | 复核 | `peachJobExecutor(JobRegistry registry, VirtualExecutorRegistry virtualExecutorRegistry, ExecutionLeaseClient leaseClient, ExecutionResultReporter resultReporter, PeachSchedulerProperties properties) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建默认执行器；业务自定义执行器存在时保留业务实现） |

### [peach-component/peach-scheduler/peach-scheduler-autoconfigure/src/main/java/com/peach/scheduler/PeachSchedulerAutoConfiguration.java](peach-component/peach-scheduler/peach-scheduler-autoconfigure/src/main/java/com/peach/scheduler/PeachSchedulerAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0789 | 43 | 复核 | `jobRegistry() 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建业务 Handler 注册表） |
| PC-0790 | 56 | 复核 | `peachJobRegistrationInitializer(JobRegistry registry, List<JobHandler> handlers) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建启动期 Handler 注册初始化器） |

### [peach-component/peach-scheduler/peach-scheduler-autoconfigure/src/main/java/com/peach/scheduler/config/JobRegistrationDefinition.java](peach-component/peach-scheduler/peach-scheduler-autoconfigure/src/main/java/com/peach/scheduler/config/JobRegistrationDefinition.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0791 | 24 | 复核 | `getScheduleType() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0792 | 27 | 复核 | `setScheduleType(String scheduleType) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0793 | 30 | 复核 | `getCronExpression() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0794 | 33 | 复核 | `setCronExpression(String cronExpression) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0795 | 36 | 复核 | `getIntervalSeconds() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0796 | 39 | 复核 | `setIntervalSeconds(Long intervalSeconds) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0797 | 42 | 复核 | `getStartAt() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0798 | 45 | 复核 | `setStartAt(String startAt) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0799 | 48 | 复核 | `getTimeZone() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0800 | 51 | 复核 | `setTimeZone(String timeZone) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0801 | 54 | 复核 | `getMisfirePolicy() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0802 | 57 | 复核 | `setMisfirePolicy(String misfirePolicy) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0803 | 60 | 复核 | `getConcurrencyPolicy() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0804 | 63 | 复核 | `setConcurrencyPolicy(String concurrencyPolicy) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0805 | 66 | 复核 | `getTimeoutMs() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0806 | 69 | 复核 | `setTimeoutMs(Long timeoutMs) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0807 | 72 | 复核 | `getMaxAttempts() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0808 | 75 | 复核 | `setMaxAttempts(Integer maxAttempts) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0809 | 78 | 复核 | `getRetryIntervalSeconds() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0810 | 81 | 复核 | `setRetryIntervalSeconds(Integer retryIntervalSeconds) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0811 | 84 | 复核 | `getParametersJson() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0812 | 87 | 复核 | `setParametersJson(String parametersJson) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |

### [peach-component/peach-scheduler/peach-scheduler-autoconfigure/src/main/java/com/peach/scheduler/config/PeachSchedulerProperties.java](peach-component/peach-scheduler/peach-scheduler-autoconfigure/src/main/java/com/peach/scheduler/config/PeachSchedulerProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0813 | 34 | 复核 | `PeachSchedulerProperties() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建默认 Scheduler 配置） |
| PC-0814 | 43 | 复核 | `isEnabled() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0815 | 52 | 复核 | `setEnabled(boolean enabled) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0816 | 61 | 复核 | `getExecutor() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0817 | 77 | 复核 | `getJobs() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（首次登记定义映射；管理端配置优先于后续心跳） |
| PC-0818 | 104 | 复核 | `Executor() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建默认业务执行器配置） |
| PC-0819 | 113 | 复核 | `getApplicationName() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0820 | 122 | 复核 | `setApplicationName(String applicationName) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0821 | 131 | 复核 | `getInstanceId() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0822 | 140 | 复核 | `setInstanceId(String instanceId) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0823 | 149 | 复核 | `getDefaultTimeoutMs() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取默认任务超时时间） |
| PC-0824 | 158 | 复核 | `setDefaultTimeoutMs(long defaultTimeoutMs) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（设置默认任务超时时间） |
| PC-0825 | 167 | 复核 | `getMaxErrorMessageLength() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取错误摘要最大字符数） |
| PC-0826 | 176 | 复核 | `setMaxErrorMessageLength(int maxErrorMessageLength) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（设置错误摘要最大字符数） |

### [peach-component/peach-scheduler/peach-scheduler-autoconfigure/src/main/java/com/peach/scheduler/runtime/DefaultPeachJobExecutor.java](peach-component/peach-scheduler/peach-scheduler-autoconfigure/src/main/java/com/peach/scheduler/runtime/DefaultPeachJobExecutor.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0827 | 77 | 错误 | `execute(JobExecutionCommand command) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0828 | 152 | 错误 | `waitFor(Future<JobResult> future, long commandTimeoutMs) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0829 | 161 | 错误 | `validate(JobExecutionCommand command) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0830 | 172 | 错误 | `resolveInstanceId() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-scheduler/peach-scheduler-autoconfigure/src/main/java/com/peach/scheduler/runtime/PeachJobRegistrationInitializer.java](peach-component/peach-scheduler/peach-scheduler-autoconfigure/src/main/java/com/peach/scheduler/runtime/PeachJobRegistrationInitializer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0832 | 25 | 复核 | `PeachJobRegistrationInitializer(JobRegistry registry, List<JobHandler> handlers) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建任务注册初始化器） |
| PC-0833 | 34 | 错误 | `afterSingletonsInstantiated() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-component/peach-scheduler/peach-scheduler-core/src/main/java/com/peach/scheduler/core/JobDescriptor.java](peach-component/peach-scheduler/peach-scheduler-core/src/main/java/com/peach/scheduler/core/JobDescriptor.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0834 | 20 | 复核 | `JobDescriptor(String handlerName, String description) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（兼容只声明 Handler 能力的已有调用方） |

### [peach-component/peach-scheduler/peach-scheduler-core/src/main/java/com/peach/scheduler/core/JobRegistry.java](peach-component/peach-scheduler/peach-scheduler-core/src/main/java/com/peach/scheduler/core/JobRegistry.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0835 | 62 | 复核 | `descriptors() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取已注册任务处理器描述） |

### [peach-component/peach-scheduler/peach-scheduler-core/src/main/java/com/peach/scheduler/core/JobResult.java](peach-component/peach-scheduler/peach-scheduler-core/src/main/java/com/peach/scheduler/core/JobResult.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0836 | 16 | 错误 | `JobResult(boolean success, String code, String message) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0837 | 27 | 复核 | `success() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建成功结果） |
| PC-0838 | 38 | 复核 | `failure(String code, String message) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建失败结果） |
| PC-0839 | 47 | 复核 | `isSuccess() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0840 | 56 | 复核 | `getCode() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0841 | 65 | 复核 | `getMessage() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |

### [peach-component/peach-scheduler/peach-scheduler-core/src/main/java/com/peach/scheduler/exception/JobExecutionException.java](peach-component/peach-scheduler/peach-scheduler-core/src/main/java/com/peach/scheduler/exception/JobExecutionException.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0842 | 19 | 复核 | `JobExecutionException(String message) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建任务执行异常） |
| PC-0843 | 29 | 复核 | `JobExecutionException(String message, Throwable cause) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建带根因的任务执行异常） |

### [peach-component/peach-scheduler/peach-scheduler-core/src/main/java/com/peach/scheduler/exception/SchedulerCapabilityException.java](peach-component/peach-scheduler/peach-scheduler-core/src/main/java/com/peach/scheduler/exception/SchedulerCapabilityException.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0844 | 19 | 复核 | `SchedulerCapabilityException(String message) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建 Provider 能力异常） |
| PC-0845 | 29 | 复核 | `SchedulerCapabilityException(String message, Throwable cause) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建带根因的 Provider 能力异常） |

### [peach-component/peach-scheduler/peach-scheduler-core/src/main/java/com/peach/scheduler/exception/SchedulerConfigurationException.java](peach-component/peach-scheduler/peach-scheduler-core/src/main/java/com/peach/scheduler/exception/SchedulerConfigurationException.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0846 | 19 | 复核 | `SchedulerConfigurationException(String message) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建调度配置异常） |
| PC-0847 | 29 | 复核 | `SchedulerConfigurationException(String message, Throwable cause) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建带根因的调度配置异常） |

### [peach-component/peach-scheduler/peach-scheduler-core/src/main/java/com/peach/scheduler/exception/SchedulerException.java](peach-component/peach-scheduler/peach-scheduler-core/src/main/java/com/peach/scheduler/exception/SchedulerException.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0848 | 19 | 复核 | `SchedulerException(String message) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建调度异常） |
| PC-0849 | 29 | 复核 | `SchedulerException(String message, Throwable cause) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建带根因的调度异常） |

### [peach-component/peach-scheduler/peach-scheduler-core/src/main/java/com/peach/scheduler/model/JobDefinition.java](peach-component/peach-scheduler/peach-scheduler-core/src/main/java/com/peach/scheduler/model/JobDefinition.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0850 | 61 | 复核 | `getJobCode() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0851 | 69 | 复核 | `setJobCode(String jobCode) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0852 | 77 | 复核 | `getApplicationName() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0853 | 85 | 复核 | `setApplicationName(String applicationName) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0854 | 93 | 复核 | `getHandlerName() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0855 | 101 | 复核 | `setHandlerName(String handlerName) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0856 | 109 | 复核 | `getScheduleType() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0857 | 117 | 复核 | `setScheduleType(ScheduleType scheduleType) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0858 | 125 | 复核 | `getCronExpression() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0859 | 133 | 复核 | `setCronExpression(String cronExpression) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0860 | 141 | 复核 | `getIntervalSeconds() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取固定间隔秒数） |
| PC-0861 | 149 | 复核 | `setIntervalSeconds(long intervalSeconds) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（设置固定间隔秒数） |
| PC-0862 | 157 | 复核 | `getStartAt() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取一次性调度开始时间） |
| PC-0863 | 165 | 复核 | `setStartAt(Instant startAt) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（设置一次性调度开始时间） |
| PC-0864 | 173 | 复核 | `getTimezone() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取调度时区） |
| PC-0865 | 181 | 复核 | `setTimezone(String timezone) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（设置调度时区） |
| PC-0866 | 189 | 复核 | `getMisfirePolicy() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0867 | 197 | 复核 | `setMisfirePolicy(MisfirePolicy misfirePolicy) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0868 | 205 | 复核 | `getConcurrencyPolicy() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取并发触发策略） |
| PC-0869 | 213 | 复核 | `setConcurrencyPolicy(ConcurrencyPolicy concurrencyPolicy) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（设置并发触发策略） |
| PC-0870 | 221 | 复核 | `getParameters() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0871 | 229 | 复核 | `setParameters(String parameters) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0872 | 237 | 复核 | `isEnabled() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0873 | 245 | 复核 | `setEnabled(boolean enabled) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |

### [peach-component/peach-scheduler/peach-scheduler-core/src/main/java/com/peach/scheduler/provider/SchedulingProviderResolver.java](peach-component/peach-scheduler/peach-scheduler-core/src/main/java/com/peach/scheduler/provider/SchedulingProviderResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0874 | 65 | 复核 | `getProviders() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取已注册 Provider 的只读视图） |
| PC-0875 | 69 | 错误 | `normalizeProviderId(String providerId) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-scheduler/peach-scheduler-provider-quartz/src/main/java/com/peach/scheduler/quartz/AbstractPeachQuartzJob.java](peach-component/peach-scheduler/peach-scheduler-provider-quartz/src/main/java/com/peach/scheduler/quartz/AbstractPeachQuartzJob.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0876 | 34 | 复核 | `AbstractPeachQuartzJob() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建 Quartz Job 基类实例） |
| PC-0877 | 41 | 错误 | `execute(JobExecutionContext context) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-component/peach-scheduler/peach-scheduler-provider-quartz/src/main/java/com/peach/scheduler/quartz/PeachQuartzAutoConfiguration.java](peach-component/peach-scheduler/peach-scheduler-provider-quartz/src/main/java/com/peach/scheduler/quartz/PeachQuartzAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0878 | 32 | 复核 | `quartzTriggerHandlerRegistrar(Scheduler scheduler, ScheduleTriggerHandler triggerHandler) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（注册相关能力） |
| PC-0879 | 44 | 复核 | `quartzSchedulingProvider(Scheduler scheduler, PeachQuartzProperties properties) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建实例） |

### [peach-component/peach-scheduler/peach-scheduler-provider-quartz/src/main/java/com/peach/scheduler/quartz/PeachQuartzConcurrentJob.java](peach-component/peach-scheduler/peach-scheduler-provider-quartz/src/main/java/com/peach/scheduler/quartz/PeachQuartzConcurrentJob.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0880 | 15 | 复核 | `PeachQuartzConcurrentJob() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建允许并发触发的 Quartz Job） |

### [peach-component/peach-scheduler/peach-scheduler-provider-quartz/src/main/java/com/peach/scheduler/quartz/PeachQuartzDisallowConcurrentJob.java](peach-component/peach-scheduler/peach-scheduler-provider-quartz/src/main/java/com/peach/scheduler/quartz/PeachQuartzDisallowConcurrentJob.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0881 | 18 | 复核 | `PeachQuartzDisallowConcurrentJob() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建禁止并发触发的 Quartz Job） |

### [peach-component/peach-scheduler/peach-scheduler-provider-quartz/src/main/java/com/peach/scheduler/quartz/PeachQuartzProperties.java](peach-component/peach-scheduler/peach-scheduler-provider-quartz/src/main/java/com/peach/scheduler/quartz/PeachQuartzProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0882 | 24 | 复核 | `PeachQuartzProperties() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建默认 Quartz Provider 配置） |
| PC-0883 | 33 | 复核 | `getGroup() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0884 | 42 | 复核 | `setGroup(String group) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |

### [peach-component/peach-scheduler/peach-scheduler-provider-quartz/src/main/java/com/peach/scheduler/quartz/QuartzSchedulingProvider.java](peach-component/peach-scheduler/peach-scheduler-provider-quartz/src/main/java/com/peach/scheduler/quartz/QuartzSchedulingProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0886 | 64 | 复核 | `QuartzSchedulingProvider(Scheduler scheduler, PeachQuartzProperties properties) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建 Quartz Provider） |
| PC-0887 | 73 | 错误 | `getProviderId() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0888 | 81 | 错误 | `getCapabilities() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0889 | 89 | 错误 | `schedule(JobDefinition definition) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0890 | 112 | 错误 | `reschedule(JobDefinition definition) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0891 | 147 | 错误 | `pause(String jobCode) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0892 | 155 | 错误 | `resume(String jobCode) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0893 | 163 | 错误 | `delete(String jobCode) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0894 | 171 | 错误 | `trigger(String jobCode, String parameters) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0895 | 186 | 错误 | `exists(String jobCode) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0896 | 194 | 错误 | `buildJobDetail(JobDefinition definition) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0897 | 208 | 错误 | `buildTrigger(JobDefinition definition) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0898 | 250 | 错误 | `call(String jobCode, QuartzCall call, String action) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-scheduler/peach-scheduler-provider-quartz/src/main/java/com/peach/scheduler/quartz/QuartzTriggerHandlerRegistrar.java](peach-component/peach-scheduler/peach-scheduler-provider-quartz/src/main/java/com/peach/scheduler/quartz/QuartzTriggerHandlerRegistrar.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0901 | 24 | 复核 | `QuartzTriggerHandlerRegistrar(Scheduler scheduler, ScheduleTriggerHandler triggerHandler) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建 Quartz 触发处理器注册器） |
| PC-0902 | 33 | 错误 | `afterPropertiesSet() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-component/peach-scheduler/peach-scheduler-quickstart/src/main/java/com/peach/scheduler/quickstart/example/JobHandlerExecuteExample.java](peach-component/peach-scheduler/peach-scheduler-quickstart/src/main/java/com/peach/scheduler/quickstart/example/JobHandlerExecuteExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0903 | 53 | 复核 | `handlerName() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（{@link PeachJob#value()} 声明的 Handler 名称） |

### [peach-component/peach-scheduler/peach-scheduler-quickstart/src/main/java/com/peach/scheduler/quickstart/job/DemoCleanupJob.java](peach-component/peach-scheduler/peach-scheduler-quickstart/src/main/java/com/peach/scheduler/quickstart/job/DemoCleanupJob.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0904 | 36 | 错误 | `execute(JobContext context) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0905 | 47 | 复核 | `executeCount() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（已执行次数） |
| PC-0906 | 54 | 复核 | `lastExecutionId() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（最近一次执行的 executionId，未执行时为 {@code null}） |
| PC-0907 | 61 | 复核 | `reset() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（清空执行计数，保证演示与测试互相隔离） |

### [peach-component/peach-scheduler/peach-scheduler-quickstart/src/main/java/com/peach/scheduler/quickstart/rocket/DemoSchedulerExecutionConsumer.java](peach-component/peach-scheduler/peach-scheduler-quickstart/src/main/java/com/peach/scheduler/quickstart/rocket/DemoSchedulerExecutionConsumer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0908 | 37 | 错误 | `handle(JobExecutionCommand message, MqConsumeContext context) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/quickstart/QuickstartBootstrapTest.java](peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/quickstart/QuickstartBootstrapTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0909 | 23 | 错误 | `shouldExposeSingleSpringBootApplicationEntryPoint() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/scheduler/quickstart/SchedulerCapabilityTest.java](peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/scheduler/quickstart/SchedulerCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0910 | 68 | 错误 | `shouldRegisterPeachJobAndExecuteHandler() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0911 | 83 | 错误 | `claimShouldAllowThenReject() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0912 | 91 | 错误 | `executorShouldRunHandlerAfterClaimAndSkipWhenRejected() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/scheduler/quickstart/SchedulerIntegrationModeTest.java](peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/scheduler/quickstart/SchedulerIntegrationModeTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0913 | 23 | 错误 | `integrationModeShouldExcludeLocalStubsAndTheirExamples() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/scheduler/quickstart/SchedulerSliceTest.java](peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/scheduler/quickstart/SchedulerSliceTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0914 | 22 | 错误 | `handlerShouldSucceedAndDeclarePeachJob() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0915 | 43 | 错误 | `claimClientShouldAllowThenReject() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/scheduler/quickstart/SchedulerTransportAssemblyTest.java](peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/scheduler/quickstart/SchedulerTransportAssemblyTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0916 | 31 | 错误 | `shouldCreateExecutorAfterTransportBeansBecomeAvailable() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/scheduler/quickstart/config/DemoExecutionLeaseClient.java](peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/scheduler/quickstart/config/DemoExecutionLeaseClient.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0917 | 26 | 错误 | `claim(String executionId, String executorInstance) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0918 | 38 | 复核 | `setAllow(boolean allow) 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（设置下一次及之后 claim 是否允许） |
| PC-0919 | 45 | 复核 | `claimAttempts() 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（已调用 claim 的次数） |
| PC-0920 | 52 | 复核 | `reset() 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（恢复为允许并清空计数） |

### [peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/scheduler/quickstart/config/DemoExecutionResultReporter.java](peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/scheduler/quickstart/config/DemoExecutionResultReporter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0921 | 27 | 错误 | `report(JobExecutionResultEvent event) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0922 | 57 | 复核 | `reset() 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（清空已记录事件） |

### [peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/scheduler/quickstart/config/DemoSchedulerIntegrationConfiguration.java](peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/scheduler/quickstart/config/DemoSchedulerIntegrationConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0923 | 27 | 复核 | `demoExecutionLeaseClient() 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（可切换允许   拒绝的 Claim 桩；生产环境由 Feign 控制面客户端覆盖） |
| PC-0924 | 36 | 复核 | `demoExecutionResultReporter() 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（内存结果上报桩；生产环境由 RocketMQ Outbox Reporter 覆盖） |

### [peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/scheduler/quickstart/example/ExecutorOrchestrationExample.java](peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/scheduler/quickstart/example/ExecutorOrchestrationExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0925 | 43 | 复核 | `runWhenClaimed(String executionId) 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（Claim 成功后执行 Handler 并上报结果） |
| PC-0926 | 53 | 复核 | `skipWhenClaimRejected(String executionId) 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（Claim 失败时丢弃命令：Handler 不执行，也不上报结果） |
| PC-0927 | 57 | 错误 | `execute(String executionId, boolean allowClaim) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0928 | 74 | 错误 | `command(String executionId) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0929 | 101 | 错误 | `OrchestrationObservation(int handlerRuns, String lastExecutionId, int reportCount, ExecutionResultStatus status, String resultCode) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/scheduler/quickstart/runner/SchedulerDemoRunner.java](peach-component/peach-scheduler/peach-scheduler-quickstart/src/test/java/com/peach/scheduler/quickstart/runner/SchedulerDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0931 | 44 | 错误 | `runHandlerDemo() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0932 | 53 | 错误 | `runClaimDemo() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-0933 | 60 | 错误 | `runExecutorDemo() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-scheduler/peach-scheduler-transport-rocket/src/main/java/com/peach/scheduler/rocket/PeachSchedulerRocketAutoConfiguration.java](peach-component/peach-scheduler/peach-scheduler-transport-rocket/src/main/java/com/peach/scheduler/rocket/PeachSchedulerRocketAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0934 | 29 | 复核 | `schedulerExecutionResultReporter(MqOutboxPublisher outboxPublisher) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建实例） |

### [peach-component/peach-scheduler/peach-scheduler-transport-rocket/src/main/java/com/peach/scheduler/rocket/RocketExecutionResultReporter.java](peach-component/peach-scheduler/peach-scheduler-transport-rocket/src/main/java/com/peach/scheduler/rocket/RocketExecutionResultReporter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0935 | 23 | 复核 | `RocketExecutionResultReporter(MqOutboxPublisher outboxPublisher) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建执行结果上报器） |
| PC-0936 | 31 | 错误 | `report(JobExecutionResultEvent event) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-component/peach-scheduler/peach-scheduler-transport-rocket/src/main/java/com/peach/scheduler/rocket/RocketJobExecutionMessageHandler.java](peach-component/peach-scheduler/peach-scheduler-transport-rocket/src/main/java/com/peach/scheduler/rocket/RocketJobExecutionMessageHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0937 | 23 | 复核 | `RocketJobExecutionMessageHandler(PeachJobExecutor executor) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建执行命令消息处理器） |
| PC-0938 | 31 | 错误 | `handle(JobExecutionCommand message, MqConsumeContext context) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-component/peach-scheduler/peach-scheduler-transport-rocket/src/main/java/com/peach/scheduler/rocket/SchedulerRocketTopics.java](peach-component/peach-scheduler/peach-scheduler-transport-rocket/src/main/java/com/peach/scheduler/rocket/SchedulerRocketTopics.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0939 | 26 | 复核 | `executionTopic(String applicationName) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（根据应用名称构建执行命令 topic） |

### [peach-component/peach-scheduler/peach-scheduler-transport-rocket/src/main/java/com/peach/scheduler/rocket/jdbc/SchedulerRocketJdbcAutoConfiguration.java](peach-component/peach-scheduler/peach-scheduler-transport-rocket/src/main/java/com/peach/scheduler/rocket/jdbc/SchedulerRocketJdbcAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0940 | 48 | 复核 | `schedulerJdbcMqOutboxStore(JdbcTemplate jdbcTemplate, PeachRocketProperties properties) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建基于 JDBC 的 Outbox 持久化存储） |
| PC-0941 | 62 | 复核 | `schedulerJdbcMqIdempotentStore(JdbcTemplate jdbcTemplate, PeachRocketProperties properties) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建基于 JDBC 的消费幂等存储） |

### [peach-component/peach-scheduler/peach-scheduler-transport-rocket/src/test/java/com/peach/scheduler/rocket/jdbc/SchedulerRocketJdbcAutoConfigurationTest.java](peach-component/peach-scheduler/peach-scheduler-transport-rocket/src/test/java/com/peach/scheduler/rocket/jdbc/SchedulerRocketJdbcAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0943 | 63 | 复核 | `dataSource() 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（创建测试数据源） |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/PeachStorageAutoConfiguration.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/PeachStorageAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0944 | 118 | 复核 | `multiZoneStorage(StorageTemplate storageTemplate, StorageProperties properties) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建多区域存储默认服务） |
| PC-0945 | 138 | 复核 | `runtimeStorageProviderFactory(List<StorageProviderFactory> storageProviderFactories) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（配置运行时存储提供者工厂） |
| PC-0946 | 163 | 复核 | `defaultCloudStorageManagerService(RuntimeStorageProviderFactory runtimeStorageProviderFactory) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（配置默认的云存储管理器服务） |
| PC-0947 | 168 | 错误 | `createProviders(StorageProperties properties, List<StorageProviderFactory> factories) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0948 | 199 | 错误 | `createProvider(String name, StorageProperties.StorageProvider config, List<StorageProviderFactory> factories) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0949 | 227 | 错误 | `validateBaseConfig(String name, StorageProperties.StorageProvider config) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0950 | 239 | 错误 | `registerProvider(Map<String, StorageProvider> providers, String name, StorageProvider provider) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0951 | 252 | 错误 | `validateProperties(StorageProperties properties) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/content/FileContent.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/content/FileContent.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0952 | 32 | 错误 | `FileContent(File file) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/content/PathContent.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/content/PathContent.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0953 | 31 | 错误 | `PathContent(Path path) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/enums/StorageContentType.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/enums/StorageContentType.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0955 | 120 | 复核 | `value() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（MIME 字符串） |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/manager/impl/DefaultCloudStorageManagerService.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/manager/impl/DefaultCloudStorageManagerService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0958 | 70 | 错误 | `testConnection(StorageProperties.StorageProvider providerConfig) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0959 | 82 | 错误 | `bucketExists(StorageProperties.StorageProvider providerConfig) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0960 | 99 | 错误 | `objectExists(StorageProperties.StorageProvider providerConfig, String objectKey) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0961 | 122 | 错误 | `list(StorageProperties.StorageProvider providerConfig, ListObjectsRequest request) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0962 | 147 | 错误 | `stat(StorageProperties.StorageProvider providerConfig, DownloadObjectRequest request) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0963 | 166 | 错误 | `upload(StorageProperties.StorageProvider providerConfig, UploadObjectRequest request) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0964 | 189 | 错误 | `createDirectory(StorageProperties.StorageProvider providerConfig, String path) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0965 | 215 | 错误 | `deleteObject(StorageProperties.StorageProvider providerConfig, DeleteObjectRequest request) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0966 | 237 | 错误 | `deleteDirectory(StorageProperties.StorageProvider providerConfig, String path) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-0967 | 634 | 复核 | `isDirectoryPlaceholder(String objectKey) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（判断对象键是否为目录占位符） |
| PC-0968 | 647 | 复核 | `isLocalLike(StorageType storageType) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（判断存储类型是否为本地类存储） |
| PC-0969 | 682 | 错误 | `findPageStartIndex(List<ObjectInfo> allObjects, String continuationToken) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/AbortMultipartUploadRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/AbortMultipartUploadRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0974 | 30 | 复核 | `builder() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0975 | 39 | 复核 | `getUploadId() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/BatchDeleteObjectsRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/BatchDeleteObjectsRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0977 | 34 | 错误 | `BatchDeleteObjectsRequest(Builder builder) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0978 | 45 | 复核 | `getBucketName() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0979 | 52 | 复核 | `getObjectKeys() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取需要删除的对象 key 集合） |
| PC-0980 | 59 | 复核 | `isQuiet() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（判断是否启用静默模式） |
| PC-0981 | 66 | 复核 | `builder() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0982 | 83 | 错误 | `validate() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/CompleteMultipartUploadRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/CompleteMultipartUploadRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0983 | 28 | 错误 | `CompleteMultipartUploadRequest(Builder builder) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0984 | 39 | 复核 | `builder() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0985 | 48 | 复核 | `getUploadId() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0986 | 57 | 复核 | `getParts() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取已上传分片的完成信息集合） |
| PC-0987 | 141 | 复核 | `getPartNumber() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0988 | 150 | 复核 | `getETag() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/CopyObjectRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/CopyObjectRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0990 | 22 | 复核 | `builder() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/DeleteObjectRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/DeleteObjectRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0992 | 22 | 复核 | `builder() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/DownloadObjectRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/DownloadObjectRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0994 | 22 | 复核 | `builder() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/FrontendUploadTokenRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/FrontendUploadTokenRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0996 | 25 | 错误 | `FrontendUploadTokenRequest(Builder builder) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-0997 | 36 | 复核 | `builder() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-0998 | 45 | 复核 | `getExpireSeconds() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取令牌有效期） |
| PC-0999 | 54 | 复核 | `getMaxSize() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取前端允许上传的最大对象大小） |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/InitiateMultipartUploadRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/InitiateMultipartUploadRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1002 | 30 | 错误 | `InitiateMultipartUploadRequest(Builder builder) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1003 | 46 | 复核 | `getContentType() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-1004 | 55 | 复核 | `getMetadata() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-1005 | 64 | 复核 | `isPublicRead() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/ListObjectsRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/ListObjectsRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1007 | 45 | 错误 | `ListObjectsRequest(Builder builder) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1008 | 116 | 错误 | `recursive(boolean recursive) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1009 | 124 | 错误 | `build() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/StorageObjectRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/StorageObjectRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1013 | 61 | 错误 | `validate() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/StorageTransferRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/StorageTransferRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1015 | 46 | 错误 | `StorageTransferRequest(Builder<?> builder) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1016 | 122 | 错误 | `validate() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1017 | 135 | 错误 | `sameBucket(String sourceBucketName, String targetBucketName) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/UploadObjectRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/UploadObjectRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1020 | 40 | 错误 | `UploadObjectRequest(Builder builder) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/UploadPartRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/UploadPartRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1022 | 30 | 错误 | `UploadPartRequest(Builder builder) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/AbortMultipartUploadResult.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/AbortMultipartUploadResult.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1023 | 37 | 错误 | `AbortMultipartUploadResult(String providerName, String bucketName, String objectKey, String uploadId, boolean aborted) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/BatchDeleteResult.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/BatchDeleteResult.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1024 | 34 | 错误 | `BatchDeleteResult(String providerName, String bucketName, List<String> objectKeys, int deletedCount) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/CompleteMultipartUploadResult.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/CompleteMultipartUploadResult.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1025 | 42 | 错误 | `CompleteMultipartUploadResult(String providerName, String bucketName, String objectKey, String uploadId, String eTag, String location) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/CopyResult.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/CopyResult.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1026 | 42 | 错误 | `CopyResult(String providerName, String sourceBucketName, String sourceObjectKey, String targetBucketName, String targetObjectKey, boolean copied) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/DeleteResult.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/DeleteResult.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1027 | 33 | 错误 | `DeleteResult(String providerName, String bucketName, String objectKey, boolean deleted) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/FrontendUploadTokenResult.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/FrontendUploadTokenResult.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1031 | 54 | 错误 | `FrontendUploadTokenResult(Builder builder) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/InitiateMultipartUploadResult.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/InitiateMultipartUploadResult.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1032 | 32 | 错误 | `InitiateMultipartUploadResult(String providerName, String bucketName, String objectKey, String uploadId) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/ListObjectsResult.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/ListObjectsResult.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1033 | 29 | 错误 | `ListObjectsResult(Builder builder) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1034 | 119 | 错误 | `commonPrefixes(List<String> commonPrefixes) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/MoveResult.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/MoveResult.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1035 | 42 | 错误 | `MoveResult(String providerName, String sourceBucketName, String sourceObjectKey, String targetBucketName, String targetObjectKey, boolean moved) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/ObjectInfo.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/ObjectInfo.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1037 | 56 | 错误 | `ObjectInfo(Builder builder) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/PresignedUrlResult.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/PresignedUrlResult.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1038 | 40 | 错误 | `PresignedUrlResult(String providerName, String bucketName, String objectKey, String url, Instant expiresAt) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/StorageResponse.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/StorageResponse.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1039 | 35 | 错误 | `StorageResponse(boolean success, String code, String message, T data) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1040 | 49 | 复核 | `success(T data) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建成功响应） |
| PC-1041 | 62 | 复核 | `failure(StorageResultCode code, String message) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建失败响应） |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/UploadPartResult.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/UploadPartResult.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1042 | 49 | 错误 | `UploadPartResult(String providerName, String bucketName, String objectKey, String uploadId, int partNumber, String url, Instant expiresAt) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/UploadResult.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/response/UploadResult.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1043 | 43 | 错误 | `UploadResult(String providerName, String bucketName, String objectKey, long size, String url, String etag) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/service/impl/DefaultMultiZoneStorage.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/service/impl/DefaultMultiZoneStorage.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1044 | 232 | 复核 | `getStorageProperties() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/StorageProviderRegistry.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/StorageProviderRegistry.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1045 | 94 | 复核 | `getByName(String name) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（按名称获取 provider） |
| PC-1046 | 132 | 复核 | `providers() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取全部 provider） |
| PC-1047 | 141 | 复核 | `providersByName() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取全部命名 provider） |
| PC-1048 | 150 | 复核 | `isEmpty() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（判断注册中心是否为空） |
| PC-1049 | 160 | 错误 | `destroy() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/StorageTemplate.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/StorageTemplate.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1050 | 57 | 错误 | `StorageTemplate(StorageProvider primaryProvider, Map<String, StorageProvider> namedProviders) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1051 | 102 | 复核 | `bucketName() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取默认 bucket 名称） |
| PC-1052 | 113 | 复核 | `upload(String objectKey, InputStream inputStream, long contentLength) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 provider 上传对象） |
| PC-1053 | 125 | 复核 | `upload(String objectKey, InputStream inputStream, long contentLength, String contentType) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 provider 上传对象并指定 Content-Type） |
| PC-1054 | 151 | 复核 | `upload(UploadObjectRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 provider 上传对象） |
| PC-1055 | 162 | 复核 | `upload(String providerName, UploadObjectRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用指定 provider 上传对象） |
| PC-1056 | 172 | 复核 | `download(String objectKey) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 provider 下载对象） |
| PC-1057 | 182 | 复核 | `download(DownloadObjectRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 provider 下载对象） |
| PC-1058 | 193 | 复核 | `download(String providerName, DownloadObjectRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用指定 provider 下载对象） |
| PC-1059 | 202 | 复核 | `delete(String objectKey) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 provider 删除对象） |
| PC-1060 | 212 | 复核 | `delete(DeleteObjectRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 provider 删除对象） |
| PC-1061 | 223 | 复核 | `delete(String providerName, DeleteObjectRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用指定 provider 删除对象） |
| PC-1062 | 233 | 复核 | `batchDelete(BatchDeleteObjectsRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 provider 批量删除对象） |
| PC-1063 | 244 | 复核 | `batchDelete(String providerName, BatchDeleteObjectsRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用指定 provider 批量删除对象） |
| PC-1064 | 254 | 复核 | `copy(CopyObjectRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 provider 拷贝对象） |
| PC-1065 | 265 | 复核 | `copy(String providerName, CopyObjectRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用指定 provider 拷贝对象） |
| PC-1066 | 275 | 复核 | `move(MoveObjectRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 provider 移动对象） |
| PC-1067 | 286 | 复核 | `move(String providerName, MoveObjectRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用指定 provider 移动对象） |
| PC-1068 | 296 | 复核 | `exists(String objectKey) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（判断默认 provider 中对象是否存在） |
| PC-1069 | 307 | 复核 | `exists(String providerName, String objectKey) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（判断指定 provider 中对象是否存在） |
| PC-1070 | 317 | 复核 | `stat(DownloadObjectRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 provider 查询对象元信息） |
| PC-1071 | 327 | 复核 | `head(HeadObjectRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 provider 查询对象元信息） |
| PC-1072 | 338 | 复核 | `stat(String providerName, DownloadObjectRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用指定 provider 查询对象元信息） |
| PC-1073 | 349 | 复核 | `head(String providerName, HeadObjectRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用指定 provider 查询对象元信息） |
| PC-1074 | 359 | 复核 | `list(ListObjectsRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 provider 查询对象列表） |
| PC-1075 | 370 | 复核 | `list(String providerName, ListObjectsRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用指定 provider 查询对象列表） |
| PC-1076 | 381 | 复核 | `generatePresignedUrl(String objectKey, long expireSeconds) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 provider 生成预签名 URL） |
| PC-1077 | 391 | 复核 | `generatePresignedUrl(PresignedUrlRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 provider 生成预签名 URL） |
| PC-1078 | 402 | 复核 | `generatePresignedUrl(String providerName, PresignedUrlRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用指定 provider 生成预签名 URL） |
| PC-1079 | 412 | 复核 | `createFrontendUploadToken(FrontendUploadTokenRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 provider 生成前端直传令牌） |
| PC-1080 | 423 | 复核 | `createFrontendUploadToken(String providerName, FrontendUploadTokenRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用指定 provider 生成前端直传令牌） |
| PC-1081 | 433 | 复核 | `initiateMultipartUpload(InitiateMultipartUploadRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 provider 初始化分片上传） |
| PC-1082 | 444 | 复核 | `initiateMultipartUpload(String providerName, InitiateMultipartUploadRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用指定 provider 初始化分片上传） |
| PC-1083 | 454 | 复核 | `prepareUploadPart(UploadPartRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 provider 生成分片上传信息） |
| PC-1084 | 465 | 复核 | `prepareUploadPart(String providerName, UploadPartRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用指定 provider 生成分片上传信息） |
| PC-1085 | 475 | 复核 | `completeMultipartUpload(CompleteMultipartUploadRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 provider 完成分片上传） |
| PC-1086 | 486 | 复核 | `completeMultipartUpload(String providerName, CompleteMultipartUploadRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用指定 provider 完成分片上传） |
| PC-1087 | 497 | 复核 | `abortMultipartUpload(AbortMultipartUploadRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 provider 中止分片上传） |
| PC-1088 | 508 | 复核 | `abortMultipartUpload(String providerName, AbortMultipartUploadRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用指定 provider 中止分片上传） |
| PC-1089 | 518 | 复核 | `extractObjectKey(String url) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（从 URL 中提取对象 key，默认按主 provider bucket 规则处理） |
| PC-1090 | 554 | 错误 | `removeStart(String value, String prefix) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/factory/support/StorageValidationSupport.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/factory/support/StorageValidationSupport.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1091 | 29 | 错误 | `requireObjectStorageConfig(String name, StorageProperties.StorageProvider config, boolean regionRequired) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1092 | 41 | 错误 | `requireSftpConfig(String name, StorageProperties.StorageProvider config) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1093 | 90 | 复核 | `hasText(String value) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（判断某个属性是否有值） |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/provider/BosStorageProvider.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/provider/BosStorageProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1094 | 69 | 错误 | `BosStorageProvider(StorageProperties.StorageProvider config) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1095 | 319 | 错误 | `createClient(StorageProperties.StorageProvider config) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1096 | 327 | 错误 | `buildMetadata(UploadObjectRequest request) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1097 | 342 | 错误 | `buildMetadata(InitiateMultipartUploadRequest request) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1098 | 352 | 错误 | `buildPartETags(List<Part> parts) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/provider/CephStorageProvider.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/provider/CephStorageProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1099 | 77 | 错误 | `CephStorageProvider(StorageProperties.StorageProvider config) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1100 | 360 | 错误 | `buildMetadata(UploadObjectRequest request) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1101 | 375 | 错误 | `buildMetadata(InitiateMultipartUploadRequest request) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1102 | 386 | 错误 | `buildPartETags(List<Part> parts) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/provider/CosStorageProvider.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/provider/CosStorageProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1103 | 68 | 错误 | `CosStorageProvider(StorageProperties.StorageProvider config) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/provider/LocalFileStorageProvider.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/provider/LocalFileStorageProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1104 | 348 | 复核 | `resolve(String requestObjectKey) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（将请求对象 key 解析为本地文件路径） |
| PC-1105 | 543 | 错误 | `findPageStartIndex(List<ObjectInfo> allObjects, String continuationToken) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/provider/MinioStorageProvider.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/provider/MinioStorageProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1106 | 85 | 错误 | `MinioStorageProvider(StorageProperties.StorageProvider config) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1107 | 636 | 复核 | `AdvancedMinioAsyncClient(MinioAsyncClient client) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（通过现有的 MinioAsyncClient 创建高级客户端） |
| PC-1108 | 649 | 复核 | `createMultipartUpload(String bucketName, String region, String objectKey) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建分片上传任务） |
| PC-1109 | 664 | 复核 | `completeMultipartUpload(String bucketName, String region, String objectKey, String uploadId, io.minio.messages.Part[] parts) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（完成分片上传任务） |
| PC-1110 | 678 | 复核 | `abortMultipartUpload(String bucketName, String region, String objectKey, String uploadId) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（中止分片上传任务） |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/provider/ObsStorageProvider.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/provider/ObsStorageProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1113 | 69 | 错误 | `ObsStorageProvider(StorageProperties.StorageProvider config) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1114 | 347 | 复核 | `buildMetadata(InitiateMultipartUploadRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（为分片上传初始化请求构建元数据） |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/provider/OssStorageProvider.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/provider/OssStorageProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1115 | 80 | 错误 | `OssStorageProvider(StorageProperties.StorageProvider config) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1116 | 389 | 复核 | `buildMetadata(InitiateMultipartUploadRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（为分片上传初始化请求构建元数据） |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/provider/S3StorageProvider.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/provider/S3StorageProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1117 | 76 | 错误 | `S3StorageProvider(StorageProperties.StorageProvider config) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1118 | 387 | 复核 | `buildMetadata(InitiateMultipartUploadRequest request) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（为分片上传初始化请求构建元数据） |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/spi/support/StorageProviderSupport.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/spi/support/StorageProviderSupport.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1123 | 73 | 复核 | `toInstant(Date date) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（将 {@link Date} 转换为 {@link Instant}） |
| PC-1124 | 204 | 复核 | `noCommonPrefixes() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（返回空的公共前缀列表） |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/util/StorageLogSanitizer.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/util/StorageLogSanitizer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1126 | 23 | 错误 | `providerSummary(StorageProperties.StorageProvider provider) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1127 | 42 | 错误 | `providerNames(Map<String, ?> providers) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1128 | 49 | 错误 | `providerNames(Iterable<String> providerNames) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1129 | 64 | 错误 | `mapKeys(Map<String, String> map) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/util/StoragePathUtil.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/util/StoragePathUtil.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1131 | 270 | 复核 | `isUnixAbsolutePath(String path) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（判断路径字符串是否为 Linux Unix 绝对路径） |

### [peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/autoconfigure/PeachStorageAutoConfigurationTest.java](peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/autoconfigure/PeachStorageAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1132 | 26 | 错误 | `shouldAutoConfigureStorageBeans() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1133 | 44 | 错误 | `shouldFailFastWhenPrimaryMissing() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1134 | 60 | 错误 | `shouldFailFastWhenLocalProviderMissingRootPath() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/content/FileUploadContentLifecycleTest.java](peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/content/FileUploadContentLifecycleTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1135 | 30 | 错误 | `shouldCloseEveryPathStreamAfterRepeatedRead() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1136 | 46 | 错误 | `shouldCloseEveryFileStreamAfterRepeatedRead() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1137 | 60 | 错误 | `shouldNotLeakStreamsWhenReadRacesWithClose() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/manager/impl/DefaultCloudStorageManagerServiceTest.java](peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/manager/impl/DefaultCloudStorageManagerServiceTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1139 | 36 | 错误 | `shouldNotDeleteObjectsInSiblingDirectories() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1140 | 50 | 错误 | `shouldDeleteOnlyObjectsWithinDirectoryBoundary() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1141 | 67 | 错误 | `shouldDeleteEachCloudPageWithoutAccumulatingAllKeys() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1142 | 88 | 错误 | `shouldRejectTruncatedPageWithoutNextCursor() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1143 | 101 | 错误 | `listOf(String... objectKeys) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1144 | 110 | 错误 | `cloudConfig() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/request/StorageRequestValidationTest.java](peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/request/StorageRequestValidationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1145 | 20 | 错误 | `shouldRejectBlankObjectKey() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1146 | 50 | 错误 | `buildUploadWithNullKey() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1147 | 57 | 错误 | `buildUploadWithoutContent() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1148 | 63 | 错误 | `buildPresignedWithZeroExpire() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/storage/StorageProviderRegistryTest.java](peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/storage/StorageProviderRegistryTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1154 | 36 | 错误 | `createDuplicateProviders() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1155 | 44 | 错误 | `shouldCloseProvidersOnDestroy() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/storage/StorageTemplateTest.java](peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/storage/StorageTemplateTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1156 | 35 | 错误 | `shouldRouteHeadAndListToNamedProvider() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1157 | 53 | 错误 | `shouldRejectUnknownProvider() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/storage/factory/StorageProviderFactoryValidationTest.java](peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/storage/factory/StorageProviderFactoryValidationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1158 | 21 | 错误 | `shouldRequireRegionForS3CompatibleProviders() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1159 | 42 | 错误 | `shouldRequireEndpointForOssFactory() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1160 | 57 | 错误 | `shouldAllowMinioWithoutRegion() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/storage/provider/LocalFileStorageProviderTest.java](peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/storage/provider/LocalFileStorageProviderTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1164 | 51 | 错误 | `shouldUploadDownloadHeadDeleteAndListWithPagination() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1165 | 95 | 错误 | `shouldSupportBatchDeleteCopyAndMove() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1166 | 136 | 错误 | `shouldTreatBucketNameAsAliasForBucketlessProvider() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1167 | 158 | 错误 | `localConfig() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1168 | 170 | 错误 | `readText(InputStream inputStream) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/storage/provider/LocalStorageSafetyTest.java](peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/storage/provider/LocalStorageSafetyTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1169 | 36 | 错误 | `failedUploadMustKeepPreviousObjectAndRemoveStagingFile() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1170 | 70 | 错误 | `shouldRefuseSymbolicLinkWithinObjectPath() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1171 | 93 | 错误 | `config() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/storage/provider/MinioStorageProviderTest.java](peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/storage/provider/MinioStorageProviderTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1172 | 23 | 错误 | `shouldExposeMinioAdvancedCapabilities() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1173 | 33 | 错误 | `minioConfig() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/storage/spi/support/StorageRecursiveFallbackGuardTest.java](peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/storage/spi/support/StorageRecursiveFallbackGuardTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1175 | 29 | 错误 | `mustRejectRecursiveTargetBeforeAnyProviderList() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1176 | 44 | 错误 | `mustRejectTruncatedPageWithStalledCursor() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-storage/peach-store-quickstart/src/main/java/com/peach/storage/quickstart/example/BrowserUploadExample.java](peach-component/peach-storage/peach-store-quickstart/src/main/java/com/peach/storage/quickstart/example/BrowserUploadExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1178 | 104 | 错误 | `requireCapability(String provider, StorageCapability capability) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1179 | 110 | 错误 | `requireKey(String key) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-quickstart/src/main/java/com/peach/storage/quickstart/example/StorageManagementExample.java](peach-component/peach-storage/peach-store-quickstart/src/main/java/com/peach/storage/quickstart/example/StorageManagementExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1181 | 38 | 复核 | `listPage(String provider, String continuationToken) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（单页查询只读演示前缀；调用方使用返回的分页游标继续读取） |

### [peach-component/peach-storage/peach-store-quickstart/src/main/java/com/peach/storage/quickstart/example/StorageWorkflowExample.java](peach-component/peach-storage/peach-store-quickstart/src/main/java/com/peach/storage/quickstart/example/StorageWorkflowExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1183 | 98 | 错误 | `cleanup(String provider, List<String> keys, RuntimeException originalFailure) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-quickstart/src/main/java/com/peach/storage/quickstart/example/UploadDownloadExample.java](peach-component/peach-storage/peach-store-quickstart/src/main/java/com/peach/storage/quickstart/example/UploadDownloadExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1184 | 50 | 错误 | `readText(String objectKey) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-quickstart/src/main/java/com/peach/storage/quickstart/runner/StorageDemoRunner.java](peach-component/peach-storage/peach-store-quickstart/src/main/java/com/peach/storage/quickstart/runner/StorageDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1185 | 47 | 错误 | `StorageDemoRunner(UploadDownloadExample uploadDownloadExample, HeadObjectExample headObjectExample, DeleteObjectExample deleteObjectExample, StorageWorkflowExample workflows, StorageManagementExample management, String scenario, String provider, String objectKey) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1186 | 82 | 错误 | `runPutThenGet() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1187 | 91 | 错误 | `runHead() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1188 | 101 | 错误 | `runDelete() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-storage/peach-store-quickstart/src/test/java/com/peach/quickstart/QuickstartBootstrapTest.java](peach-component/peach-storage/peach-store-quickstart/src/test/java/com/peach/quickstart/QuickstartBootstrapTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1195 | 23 | 错误 | `shouldExposeSingleSpringBootApplicationEntryPoint() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-storage/peach-store-quickstart/src/test/java/com/peach/storage/quickstart/StorageCapabilityTest.java](peach-component/peach-storage/peach-store-quickstart/src/test/java/com/peach/storage/quickstart/StorageCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1196 | 42 | 错误 | `storageProperties(DynamicPropertyRegistry registry) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1197 | 72 | 错误 | `shouldUploadThenDownloadSamePayload() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1198 | 79 | 错误 | `shouldHeadUploadedObject() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1199 | 86 | 错误 | `shouldDeleteAndProveGone() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-storage/peach-store-quickstart/src/test/java/com/peach/storage/quickstart/StorageManagementExampleTest.java](peach-component/peach-storage/peach-store-quickstart/src/test/java/com/peach/storage/quickstart/StorageManagementExampleTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1207 | 37 | 错误 | `shouldRejectUnsupportedBatchDeleteBeforeDeleting() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1208 | 46 | 错误 | `shouldExposePartialBatchDeleteAsFailure() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1209 | 58 | 错误 | `shouldRejectUploadOutsideQuickstartPrefix() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-storage/peach-store-quickstart/src/test/java/com/peach/storage/quickstart/StorageWorkflowExampleTest.java](peach-component/peach-storage/peach-store-quickstart/src/test/java/com/peach/storage/quickstart/StorageWorkflowExampleTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1211 | 28 | 错误 | `shouldAbortMultipartSessionWhenPartPreparationFails() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1212 | 43 | 错误 | `shouldPreserveOriginalFailureWhenAbortingAlsoFails() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/autoconfigure/PeachVirtualThreadAutoConfiguration.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/autoconfigure/PeachVirtualThreadAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1216 | 47 | 复核 | `peachVirtualTaskExceptionHandler() 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（注册默认 execute(Runnable) 未承接异常处理器） |
| PC-1217 | 60 | 复核 | `virtualExecutorRegistry(ObjectProvider<VirtualExecutorService> executorProvider, VirtualThreadProperties properties) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（注册只读执行器注册中心并协调 Spring 容器关闭） |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/autoconfigure/PeachVirtualThreadMetricsAutoConfiguration.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/autoconfigure/PeachVirtualThreadMetricsAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1218 | 37 | 复核 | `virtualThreadMetricsBinder(ObjectProvider<DefaultVirtualExecutorService> executorProvider) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（注册默认 Micrometer 指标绑定器） |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/autoconfigure/VirtualExecutorBeanDefinitionRegistrar.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/autoconfigure/VirtualExecutorBeanDefinitionRegistrar.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1219 | 49 | 错误 | `setEnvironment(Environment environment) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1220 | 59 | 错误 | `setBeanFactory(BeanFactory beanFactory) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1221 | 70 | 错误 | `registerBeanDefinitions(AnnotationMetadata importingClassMetadata, BeanDefinitionRegistry registry) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1222 | 84 | 错误 | `registerGroup(BeanDefinitionRegistry registry, VirtualThreadProperties properties, String groupName, VirtualThreadProperties.Group group) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1223 | 126 | 复核 | `beanName(String groupName) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（计算静态业务组对应的 Spring Bean 名称） |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/concurrency/GroupConcurrencyController.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/concurrency/GroupConcurrencyController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1226 | 142 | 复核 | `maxConcurrency() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取最大执行并发数） |
| PC-1227 | 151 | 复核 | `maxPending() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取最大 Pending 任务数） |
| PC-1228 | 160 | 复核 | `maxInFlight() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取当前业务组可接受的最大活动任务总数） |
| PC-1229 | 169 | 复核 | `availableAdmissionPermits() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取当前剩余准入许可数量，仅用于测试和只读诊断） |
| PC-1230 | 178 | 复核 | `availableExecutionPermits() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取当前剩余执行许可数量，仅用于测试和只读诊断） |
| PC-1231 | 182 | 错误 | `toAcquireTimeoutNanos(Duration acquireTimeout) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/concurrency/PermitLedger.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/concurrency/PermitLedger.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1232 | 37 | 复核 | `PermitLedger(Semaphore admissionSemaphore, Semaphore executionSemaphore) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建任务 Permit 账本） |
| PC-1233 | 47 | 复核 | `markAdmissionAcquired() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（标记已经成功获取 Admission Permit） |
| PC-1234 | 56 | 复核 | `markExecutionAcquired() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（标记已经成功获取 Execution Permit） |
| PC-1235 | 65 | 复核 | `ownsAdmission() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（是否仍持有 Admission Permit） |
| PC-1236 | 74 | 复核 | `ownsExecution() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（是否仍持有 Execution Permit） |
| PC-1237 | 104 | 错误 | `markOwned(int bit, String message) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1238 | 116 | 错误 | `clearOwned(int bit) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/config/VirtualThreadProperties.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/config/VirtualThreadProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1241 | 47 | 复核 | `isEnabled() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-1242 | 56 | 复核 | `setEnabled(boolean enabled) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-1243 | 65 | 复核 | `getThreadNamePrefix() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取虚拟线程名称统一前缀） |
| PC-1244 | 74 | 复核 | `setThreadNamePrefix(String threadNamePrefix) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（设置虚拟线程名称统一前缀） |
| PC-1245 | 83 | 复核 | `getShutdownAwait() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取 Spring 关闭阶段共享的优雅等待时间） |
| PC-1246 | 92 | 复核 | `setShutdownAwait(Duration shutdownAwait) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（设置 Spring 关闭阶段共享的优雅等待时间） |
| PC-1247 | 101 | 复核 | `getGroups() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取静态业务组配置） |
| PC-1248 | 110 | 复核 | `setGroups(Map<String, Group> groups) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（设置静态业务组配置） |
| PC-1249 | 195 | 复核 | `getMaxConcurrency() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取最大执行并发数） |
| PC-1250 | 204 | 复核 | `setMaxConcurrency(int maxConcurrency) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（设置最大执行并发数） |
| PC-1251 | 213 | 复核 | `getMaxPending() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取最大 Pending 任务数） |
| PC-1252 | 222 | 复核 | `setMaxPending(int maxPending) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（设置最大 Pending 任务数） |
| PC-1253 | 231 | 复核 | `getBackpressure() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取容量耗尽后的背压策略） |
| PC-1254 | 240 | 复核 | `setBackpressure(BackpressurePolicy backpressure) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（设置容量耗尽后的背压策略） |
| PC-1255 | 249 | 复核 | `getAcquireTimeout() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取 BLOCK 模式等待 Admission Permit 的最长时间） |
| PC-1256 | 258 | 复核 | `setAcquireTimeout(Duration acquireTimeout) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（设置 BLOCK 模式等待 Admission Permit 的最长时间） |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/exception/DefaultVirtualTaskExceptionHandler.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/exception/DefaultVirtualTaskExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1257 | 26 | 错误 | `handle(VirtualTaskExceptionContext context, Throwable throwable) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/exception/VirtualTaskRejectedException.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/exception/VirtualTaskRejectedException.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1258 | 54 | 复核 | `getGroup() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取发生拒绝的业务组） |
| PC-1259 | 63 | 复核 | `getReason() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取结构化拒绝原因） |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/executor/DefaultVirtualExecutorService.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/executor/DefaultVirtualExecutorService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1260 | 129 | 错误 | `groupName() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1261 | 145 | 错误 | `submit(Callable<T> task) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1262 | 156 | 错误 | `submit(Runnable task) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1263 | 169 | 错误 | `submit(Runnable task, T result) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1264 | 186 | 错误 | `supplyAsync(Supplier<T> supplier) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1265 | 201 | 错误 | `runAsync(Runnable runnable) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1266 | 215 | 错误 | `snapshot() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1267 | 227 | 错误 | `activeTasks() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1268 | 242 | 错误 | `execute(Runnable command) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1269 | 310 | 错误 | `runAccepted(Runnable command, TaskControl control, boolean pendingAtSubmission) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1270 | 405 | 错误 | `handleDirectExecuteFailure(Runnable command, TaskControl control, Throwable throwable) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1271 | 420 | 错误 | `cleanupRejectedReservation(TaskControl control, boolean pendingCounted) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1272 | 431 | 错误 | `cleanupBeforeStart(TaskControl control, boolean pendingCounted, boolean acceptedSubmission) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1273 | 444 | 错误 | `ensureAccepting() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1274 | 450 | 错误 | `rejectShutdown() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1275 | 463 | 错误 | `shutdown() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1276 | 480 | 错误 | `shutdownNow() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1277 | 510 | 错误 | `isShutdown() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1278 | 520 | 错误 | `isTerminated() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1279 | 533 | 错误 | `awaitTermination(long timeout, TimeUnit unit) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1280 | 549 | 错误 | `tryTerminateIfIdle() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1281 | 600 | 错误 | `throwUnchecked(Throwable throwable) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/executor/ManagedCompletableTask.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/executor/ManagedCompletableTask.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1288 | 40 | 复核 | `ManagedCompletableTask(Supplier<T> supplier) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建受管 CompletableFuture 任务） |
| PC-1289 | 65 | 错误 | `run() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1290 | 83 | 复核 | `cancel(boolean mayInterruptIfRunning) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（由执行器生命周期主动取消当前 CompletableFuture） |
| PC-1291 | 92 | 复核 | `future() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取对业务调用方暴露的 CompletableFuture） |
| PC-1292 | 102 | 错误 | `failure() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1293 | 112 | 错误 | `cancelled() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1294 | 131 | 错误 | `cancel(boolean mayInterruptIfRunning) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/executor/ManagedFutureTask.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/executor/ManagedFutureTask.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1296 | 35 | 复核 | `ManagedFutureTask(Callable<V> callable) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建有返回值的受管 FutureTask） |
| PC-1297 | 45 | 复核 | `ManagedFutureTask(Runnable runnable, V result) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建无返回值任务对应的受管 FutureTask） |
| PC-1298 | 72 | 错误 | `cancel(boolean mayInterruptIfRunning) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1299 | 99 | 错误 | `failure() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1300 | 109 | 错误 | `cancelled() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/executor/VirtualThreadMetricsBinder.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/executor/VirtualThreadMetricsBinder.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1301 | 29 | 复核 | `VirtualThreadMetricsBinder(List<DefaultVirtualExecutorService> executors) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建指标绑定器） |
| PC-1302 | 39 | 错误 | `bindTo(MeterRegistry registry) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/registry/VirtualExecutorRegistry.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/registry/VirtualExecutorRegistry.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1303 | 90 | 复核 | `submit(String group, Callable<T> task) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（按业务组提交有返回值任务） |
| PC-1304 | 101 | 复核 | `submit(String group, Runnable task) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（按业务组提交无返回值任务） |
| PC-1305 | 114 | 复核 | `submit(String group, Runnable task, T result) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（按业务组提交无返回值任务，并指定 Future 成功完成时的返回值） |
| PC-1306 | 127 | 复核 | `execute(String group, Runnable task) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（按业务组直接执行无返回值任务） |
| PC-1307 | 136 | 复核 | `groupNames() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取全部业务组名称） |
| PC-1308 | 145 | 复核 | `all() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取全部受管执行器） |
| PC-1309 | 158 | 错误 | `destroy() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1310 | 193 | 错误 | `requireGroupName(String group) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1311 | 200 | 错误 | `toShutdownAwaitNanos(Duration duration) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/task/TaskControl.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/task/TaskControl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1313 | 50 | 复核 | `markPending() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（将任务标记为等待 Execution Permit） |
| PC-1314 | 80 | 复核 | `markCompleted() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（将 RUNNING 任务标记为成功完成） |
| PC-1315 | 186 | 复核 | `taskId() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取组内任务 ID） |
| PC-1316 | 195 | 复核 | `group() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取任务所属业务组） |
| PC-1317 | 204 | 复核 | `permitLedger() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取当前任务的 Permit 所有权账本） |
| PC-1318 | 213 | 复核 | `state() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取当前任务状态） |
| PC-1319 | 222 | 复核 | `runner() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取承载当前任务的虚拟线程） |
| PC-1320 | 231 | 复核 | `submittedNanos() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取任务提交时间） |
| PC-1321 | 240 | 复核 | `startedNanos() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取任务开始执行业务逻辑的时间） |
| PC-1322 | 249 | 复核 | `isTerminal() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（判断任务是否已经进入互斥终态） |
| PC-1323 | 253 | 错误 | `isTerminal(VirtualTaskState value) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/task/TaskRegistry.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/task/TaskRegistry.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1324 | 29 | 复核 | `nextTaskId() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取下一个组内任务 ID） |
| PC-1325 | 50 | 复核 | `remove(TaskControl control) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（移除已完成资源清理的任务） |
| PC-1326 | 73 | 复核 | `size() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取活动任务数量） |
| PC-1327 | 82 | 复核 | `controls() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取当前活动任务控制对象副本，用于 shutdownNow 中断） |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/test/java/com/peach/virtualthread/PeachVirtualThreadAutoConfigurationTest.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/test/java/com/peach/virtualthread/PeachVirtualThreadAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1332 | 22 | 错误 | `createsOneExecutorBeanPerConfiguredGroup() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1333 | 42 | 错误 | `injectsExecutorByVirtualGroupQualifier() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1334 | 54 | 错误 | `canDisableStarterCompletely() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1335 | 67 | 错误 | `failsFastForInvalidBlockTimeout() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1336 | 77 | 错误 | `allowsBusinessToOverrideExceptionHandler() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/test/java/com/peach/virtualthread/VirtualThreadMetricsAutoConfigurationTest.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/test/java/com/peach/virtualthread/VirtualThreadMetricsAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1339 | 25 | 错误 | `registersOnlyLowCardinalityGroupTaggedMeters() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/example/VirtualCancelExample.java](peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/example/VirtualCancelExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1343 | 59 | 错误 | `await(CountDownLatch latch, String step) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/example/VirtualGroupSubmitExample.java](peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/example/VirtualGroupSubmitExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1348 | 68 | 错误 | `SubmitObservation(String payload, String threadName, String groupName) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/example/VirtualRejectExample.java](peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/example/VirtualRejectExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1354 | 64 | 错误 | `expectReject() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1355 | 73 | 错误 | `awaitHeld(Future<String> held) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1356 | 81 | 错误 | `await(CountDownLatch latch, String step) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1357 | 101 | 错误 | `RejectObservation(String group, VirtualTaskRejectReason reason, long rejectedDelta) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/runner/VirtualThreadDemoRunner.java](peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/runner/VirtualThreadDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1360 | 41 | 错误 | `runSubmitDemo() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1361 | 53 | 错误 | `runCancelDemo() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1362 | 63 | 错误 | `runRejectDemo() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/test/java/com/peach/quickstart/QuickstartBootstrapTest.java](peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/test/java/com/peach/quickstart/QuickstartBootstrapTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1365 | 23 | 错误 | `shouldExposeSingleSpringBootApplicationEntryPoint() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/test/java/com/peach/virtualthread/quickstart/VirtualThreadCapabilityTest.java](peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/test/java/com/peach/virtualthread/quickstart/VirtualThreadCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1366 | 42 | 错误 | `shouldSubmitCallableOnDatabaseGroup() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1367 | 50 | 错误 | `shouldCancelManagedSupplyAsync() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1368 | 57 | 错误 | `shouldRejectWhenBurstCapacityFull() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-database/src/main/java/com/peach/database/PeachMigrationStrategy.java](peach-database/src/main/java/com/peach/database/PeachMigrationStrategy.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1370 | 26 | 错误 | `migrate(Flyway flyway) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1371 | 63 | 错误 | `validateExistingSchema(Connection connection, String schema) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-database/src/test/java/com/peach/database/PeachDatabaseMigrationTest.java](peach-database/src/test/java/com/peach/database/PeachDatabaseMigrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1372 | 48 | 错误 | `database() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1373 | 74 | 错误 | `cleanup() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1374 | 88 | 错误 | `source() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1375 | 161 | 错误 | `blocksChecksumAndSqlFailuresWithoutCleaning() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-fileservice/peach-fileservice-common/src/main/java/com/peach/fileservice/common/util/FileDigestUtils.java](peach-fileservice/peach-fileservice-common/src/main/java/com/peach/fileservice/common/util/FileDigestUtils.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1418 | 63 | 错误 | `toHex(byte[] bytes) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/BucketInfo.java](peach-fileservice/peach-fileservice-entity/src/main/java/com/peach/fileservice/BucketInfo.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1421 | 30 | 复核 | `BucketInfo(String bucketName, String prefix) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（构造方法） |
| PC-1422 | 40 | 复核 | `getBucketName() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-1423 | 49 | 复核 | `getPrefix() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取对象键前缀） |

### [peach-fileservice/peach-fileservice-launch/src/main/java/com/peach/fileservice/launch/PeachFileserviceApplication.java](peach-fileservice/peach-fileservice-launch/src/main/java/com/peach/fileservice/launch/PeachFileserviceApplication.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1473 | 53 | 错误 | `sqlSessionFactoryBean(DataSource dataSource) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-fileservice/peach-fileservice-launch/src/main/java/com/peach/fileservice/launch/health/HealthController.java](peach-fileservice/peach-fileservice-launch/src/main/java/com/peach/fileservice/launch/health/HealthController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1475 | 30 | 错误 | `health() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-fileservice/peach-fileservice-rest/src/main/java/com/peach/fileservice/rest/advice/GlobalExceptionHandler.java](peach-fileservice/peach-fileservice-rest/src/main/java/com/peach/fileservice/rest/advice/GlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1480 | 36 | 错误 | `handleBusinessException(BusinessException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1481 | 45 | 错误 | `handleLockException(LockException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1482 | 52 | 错误 | `handleBindException(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1483 | 62 | 错误 | `handleConstraintViolationException(ConstraintViolationException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1484 | 73 | 错误 | `handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1485 | 81 | 错误 | `handleMissingServletRequestParameterException(MissingServletRequestParameterException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1486 | 88 | 错误 | `handleRequestBody(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1487 | 95 | 错误 | `handleIllegalArgumentException(IllegalArgumentException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1488 | 120 | 错误 | `handleException(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1489 | 133 | 错误 | `resolveBindingMessage(BindingResult bindingResult) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1490 | 148 | 错误 | `resolveMessage(String primary, String fallback, String defaultMessage) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1491 | 167 | 错误 | `isDataConflictException(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-fileservice/peach-fileservice-rest/src/main/java/com/peach/fileservice/rest/internal/CloudStorageBrowserController.java](peach-fileservice/peach-fileservice-rest/src/main/java/com/peach/fileservice/rest/internal/CloudStorageBrowserController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1494 | 96 | 错误 | `upload(String instanceId, CloudStorageUploadDTO data, MultipartFile file) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1495 | 109 | 错误 | `createDirectory(String instanceId, CloudStorageCreateDirectoryDTO data) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1496 | 121 | 错误 | `deleteObject(String instanceId, CloudStorageDeleteObjectDTO data) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1497 | 133 | 错误 | `deleteDirectory(String instanceId, CloudStorageDeleteDirectoryDTO data) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-fileservice/peach-fileservice-rest/src/main/java/com/peach/fileservice/rest/internal/CloudStorageInstanceController.java](peach-fileservice/peach-fileservice-rest/src/main/java/com/peach/fileservice/rest/internal/CloudStorageInstanceController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1498 | 69 | 错误 | `delete(String instanceId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1499 | 79 | 错误 | `enable(String instanceId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1500 | 89 | 错误 | `disable(String instanceId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1501 | 117 | 错误 | `list(CloudStorageInstanceQO data) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-fileservice/peach-fileservice-rest/src/main/java/com/peach/fileservice/rest/internal/FileController.java](peach-fileservice/peach-fileservice-rest/src/main/java/com/peach/fileservice/rest/internal/FileController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1503 | 56 | 复核 | `uploadCheck(FileUploadCheckDTO data) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（文件上传预检查） |
| PC-1504 | 71 | 复核 | `upload(FileUploadCheckDTO data, MultipartFile file) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（普通文件上传） |
| PC-1505 | 87 | 复核 | `selectByFileId(String fileId) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（查询文件详情） |
| PC-1506 | 101 | 复核 | `getDownloadUrl(String fileId) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取文件下载地址） |
| PC-1507 | 115 | 复核 | `pageList(FileQueryQO qo) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（分页查询业务文件） |
| PC-1508 | 129 | 复核 | `delete(String fileId) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（逻辑删除文件） |
| PC-1509 | 144 | 复核 | `restore(String fileId) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（恢复逻辑删除文件） |

### [peach-fileservice/peach-fileservice-rest/src/main/java/com/peach/fileservice/rest/internal/FileMultipartController.java](peach-fileservice/peach-fileservice-rest/src/main/java/com/peach/fileservice/rest/internal/FileMultipartController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1511 | 49 | 复核 | `initMultipart(FileMultipartInitDTO data) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（初始化分片上传） |
| PC-1512 | 61 | 复核 | `partUrl(FileMultipartPartUrlDTO data) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取指定分片的预签名上传地址） |
| PC-1513 | 73 | 复核 | `completeMultipart(FileMultipartCompleteDTO data) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（完成分片上传） |
| PC-1514 | 85 | 复核 | `abortMultipart(String sessionId) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（中止分片上传） |

### [peach-fileservice/peach-fileservice-rest/src/main/java/com/peach/fileservice/rest/internal/FileToolController.java](peach-fileservice/peach-fileservice-rest/src/main/java/com/peach/fileservice/rest/internal/FileToolController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1515 | 41 | 复核 | `sha256(MultipartFile file) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（计算 multipart 文件 SHA-256 摘要） |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/config/OpenApiConfig.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/config/OpenApiConfig.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1519 | 53 | 错误 | `completeOpenApi() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/proxy/ClamAVClient.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/proxy/ClamAVClient.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1523 | 126 | 复核 | `scan(byte[] in) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（字节扫描的通信异常与返回约定） |
| PC-1524 | 137 | 复核 | `isCleanReply(byte[] reply) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（扫描响应的判断条件） |
| PC-1525 | 143 | 错误 | `assertSizeLimit(byte[] reply) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1526 | 157 | 错误 | `readAll(InputStream is) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1527 | 169 | 错误 | `getVersion() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1528 | 182 | 错误 | `getStats() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/proxy/ClamAVClientFactory.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/proxy/ClamAVClientFactory.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1533 | 42 | 复核 | `newClient() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建新的 ClamAV 客户端实例） |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/AvatarPreview.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/AvatarPreview.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1538 | 30 | 错误 | `encode(InputStream input) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/CloudStorageBrowserServiceImpl.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/CloudStorageBrowserServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1541 | 146 | 错误 | `requireEnabledInstance(String instanceId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1542 | 157 | 错误 | `toNode(ObjectInfo item, Boolean directory) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1543 | 171 | 错误 | `toDirectoryNode(String commonPrefix) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1544 | 181 | 错误 | `buildTargetObjectKey(String targetPath, String originalFilename) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1545 | 191 | 错误 | `extractName(String path) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/CloudStorageInstanceServiceImpl.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/CloudStorageInstanceServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1546 | 155 | 错误 | `updateStatus(String instanceId, Integer status) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1547 | 168 | 错误 | `buildForSave(CloudStorageInstanceSaveDTO data, CloudStorageInstanceVO stored) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1548 | 196 | 错误 | `requireById(String instanceId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1549 | 209 | 错误 | `sanitize(CloudStorageInstanceVO instance) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1550 | 217 | 错误 | `validateSaveRequest(CloudStorageInstanceSaveDTO data, boolean update) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1551 | 241 | 错误 | `sanitize(List<CloudStorageInstanceVO> records) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/FileDomainServiceImpl.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/FileDomainServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1556 | 502 | 错误 | `createRecordFromExistingObject(FileUploadCheckDTO data, FileObjectVO objectVO) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1557 | 515 | 错误 | `createRecordFromExistingSession(FileUploadSessionVO sessionVO, FileObjectVO objectVO) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1558 | 529 | 错误 | `buildFileObject(FileUploadCheckDTO data, String objectId, UploadResult uploadResult, String originFileName) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1559 | 551 | 错误 | `buildFileRecord(FileUploadCheckDTO data, String objectId, Long fileSize) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1560 | 570 | 错误 | `buildFileRecord(FileUploadSessionVO sessionVO, String objectId, Long fileSize) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1561 | 590 | 错误 | `validateCheckData(FileUploadCheckDTO data) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1562 | 629 | 错误 | `requireRecord(String fileId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1563 | 637 | 错误 | `requireActiveRecord(String fileId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1564 | 646 | 错误 | `requireSession(String sessionId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1565 | 655 | 错误 | `requireActiveSession(String sessionId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1566 | 661 | 错误 | `ensureActiveSession(FileUploadSessionVO sessionVO) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1567 | 674 | 错误 | `uploadObject(String providerName, UploadObjectRequest request) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1568 | 681 | 错误 | `initiateMultipart(String providerName, String objectKey, String contentType) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1569 | 692 | 错误 | `preparePart(FileUploadSessionVO sessionVO, Integer partNumber) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1570 | 706 | 错误 | `completeMultipart(FileUploadSessionVO sessionVO, List<FileMultipartCompletePartDTO> parts) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1571 | 721 | 错误 | `verifyDigest(FileUploadCheckDTO data, byte[] bytes) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1572 | 734 | 错误 | `verifyUploadedObjectDigest(FileUploadSessionVO sessionVO) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1573 | 764 | 错误 | `deletePhysicalObject(String providerName, String bucketName, String objectKey) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1574 | 776 | 错误 | `touchObject(String objectId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1575 | 785 | 错误 | `resolveProvider(String providerName) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1576 | 795 | 错误 | `resolveContentType(String preferred, String fallback) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1577 | 805 | 错误 | `buildObjectKey(String bizType, String fileName) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1578 | 824 | 错误 | `extractExtension(String fileName) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1579 | 831 | 错误 | `readFileBytes(MultipartFile file) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1580 | 839 | 错误 | `digest(String algorithm, byte[] bytes) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1581 | 849 | 错误 | `toHex(byte[] bytes) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1582 | 857 | 错误 | `currentOperator() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1583 | 876 | 错误 | `format(Instant instant) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/UploadPolicy.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/UploadPolicy.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1590 | 19 | 错误 | `check(MultipartFile file) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1591 | 26 | 错误 | `checkName(String name) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/support/StorageInstanceCache.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/support/StorageInstanceCache.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1593 | 38 | 复核 | `read(String orgId, String instanceId, long version, Supplier<CloudStorageInstanceVO> loader) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（按机构与实例标识读取脱敏视图） |
| PC-1594 | 69 | 复核 | `cacheAllowed() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（写事务内直接回源，避免把未提交实例放进共享缓存） |

### [peach-fileservice/peach-fileservice-service/src/test/java/com/peach/fileservice/dao/FileUploadSessionMappingTest.java](peach-fileservice/peach-fileservice-service/src/test/java/com/peach/fileservice/dao/FileUploadSessionMappingTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1664 | 22 | 错误 | `cleanupQueriesAndStateUpdatesMatchDaoContract() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/GatewayRateLimitRedisConfiguration.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/GatewayRateLimitRedisConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1666 | 42 | 复核 | `gatewayRedisOperations(ReactiveStringRedisTemplate template) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（网关过滤器共用非阻塞访问入口，不引入同步 Jedis 客户端） |
| PC-1667 | 49 | 错误 | `gatewayRateLimitReactiveRedisConnectionFactory(GatewayRedisProperties redisProperties) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/GatewaySaTokenAutoConfiguration.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/GatewaySaTokenAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1672 | 50 | 复核 | `saTokenDao(LettuceConnectionFactory connectionFactory) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建网关侧 Sa-Token DAO） |
| PC-1673 | 103 | 复核 | `saTokenDaoBindingPostProcessor() 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（在 Sa-Token DAO 初始化完成后立即绑定到 {@link SaManager}） |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/GatewaySaTokenSessionStrategyConfiguration.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/GatewaySaTokenSessionStrategyConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1674 | 32 | 复核 | `rewriteSaSessionStrategy() 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（覆盖 Sa-Token Session 创建策略） |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/GatewaySaTokenStrategyConfiguration.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/GatewaySaTokenStrategyConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1675 | 38 | 复核 | `GatewaySaTokenStrategyConfiguration(GatewaySaTokenProperties properties) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建网关侧 Sa-Token token 策略配置） |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/config/GatewayCorsConfig.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/config/GatewayCorsConfig.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1676 | 21 | 错误 | `corsFilter() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/config/GatewayRedisProperties.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/config/GatewayRedisProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1681 | 74 | 复核 | `isSslEnabled() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（当前连接是否启用 SSL） |
| PC-1682 | 124 | 错误 | `nodes() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1683 | 147 | 错误 | `applyPassword(RedisConfiguration.WithPassword configuration) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/dao/PeachSaTokenDao.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/dao/PeachSaTokenDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1684 | 86 | 复核 | `PeachSaTokenDao(RedisConnectionFactory connectionFactory) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建 Sa-Token DAO） |
| PC-1685 | 95 | 错误 | `init() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1686 | 149 | 错误 | `get(String key) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1687 | 161 | 错误 | `set(String key, String value, long timeout) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1688 | 179 | 错误 | `update(String key, String value) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1689 | 193 | 错误 | `delete(String key) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1690 | 204 | 错误 | `getTimeout(String key) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1691 | 216 | 错误 | `updateTimeout(String key, long timeout) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1692 | 234 | 错误 | `getObject(String key) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1693 | 247 | 错误 | `getObject(String key, Class<T> classType) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1694 | 266 | 错误 | `setObject(String key, Object object, long timeout) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1695 | 284 | 错误 | `updateObject(String key, Object object) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1696 | 298 | 错误 | `deleteObject(String key) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1697 | 309 | 错误 | `getObjectTimeout(String key) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1698 | 321 | 错误 | `updateObjectTimeout(String key, long timeout) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1699 | 339 | 错误 | `getSession(String sessionId) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1700 | 350 | 错误 | `setSession(SaSession session, long timeout) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1701 | 363 | 错误 | `updateSession(SaSession session) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1702 | 376 | 错误 | `deleteSession(String sessionId) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1703 | 387 | 错误 | `getSessionTimeout(String sessionId) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1704 | 398 | 错误 | `updateSessionTimeout(String sessionId, long timeout) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1705 | 413 | 错误 | `searchData(String prefix, String keyword, int start, int size, boolean sortType) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/exception/GatewayGlobalExceptionHandler.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/exception/GatewayGlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1706 | 75 | 复核 | `GatewayGlobalExceptionHandler(ObjectMapper objectMapper) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（无语言快照时仍可输出原始错误响应） |
| PC-1707 | 86 | 复核 | `GatewayGlobalExceptionHandler(ObjectMapper objectMapper, GatewayTranslations translations) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用网关已有的非阻塞连接读取平台语言包） |
| PC-1708 | 99 | 错误 | `handle(ServerWebExchange exchange, Throwable exception) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-1709 | 317 | 复核 | `resolveMessage(String primary, String defaultMessage) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（校验并提取优先使用的错误 Message 字符串） |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/filter/GatewayAuthorizationGlobalFilter.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/filter/GatewayAuthorizationGlobalFilter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1711 | 326 | 复核 | `isBlank(String value) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/filter/GatewayExceptionGlobalFilter.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/filter/GatewayExceptionGlobalFilter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1712 | 47 | 错误 | `filter(ServerWebExchange exchange, GatewayFilterChain chain) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/filter/GatewayRateLimitGlobalFilter.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/filter/GatewayRateLimitGlobalFilter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1715 | 52 | 错误 | `handleResult(ServerWebExchange exchange, GatewayFilterChain chain, RateLimitCheckResult result) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1716 | 74 | 错误 | `rejectByQuota(ServerWebExchange exchange, RateLimitRule rule, RateLimitDecision decision) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1717 | 87 | 错误 | `handleUnavailable(ServerWebExchange exchange, GatewayFilterChain chain, Throwable error) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1718 | 104 | 错误 | `applyRateLimitHeaders(ServerWebExchange exchange, RateLimitRule rule, RateLimitDecision decision) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1719 | 120 | 错误 | `toSeconds(long millis) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/filter/GatewayRiskControlGlobalFilter.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/filter/GatewayRiskControlGlobalFilter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1722 | 42 | 错误 | `GatewayRiskControlGlobalFilter(GatewaySaTokenProperties saTokenProperties, GatewayRiskControlProperties riskControlProperties, ObjectProvider<GatewayRedisOperations> redisProvider) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1723 | 162 | 复核 | `isBlank(String value) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/filter/GatewaySameTokenGlobalFilter.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/filter/GatewaySameTokenGlobalFilter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1724 | 41 | 复核 | `GatewaySameTokenGlobalFilter(GatewaySaTokenProperties properties) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建网关 Same-Token 传递过滤器） |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/model/RateLimitConfigurationSnapshot.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/model/RateLimitConfigurationSnapshot.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1741 | 42 | 错误 | `empty() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/model/RateLimitScriptConfiguration.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/model/RateLimitScriptConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1746 | 53 | 错误 | `from(GatewayRateLimitProperties.ScriptProperties properties) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1747 | 74 | 错误 | `empty() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitLuaScriptValidator.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitLuaScriptValidator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1752 | 52 | 错误 | `validate(String script) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1753 | 84 | 错误 | `validateRedisAccess(List<Token> tokens, int redisIndex, Set<Integer> allowedKeyReferences) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1754 | 130 | 错误 | `validateKeyReference(List<Token> tokens, int index) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1755 | 138 | 错误 | `isDirectSingleKey(List<Token> expression) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1756 | 154 | 错误 | `parseArguments(List<Token> tokens, int openParenthesis) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1757 | 199 | 错误 | `tokenize(String script) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1758 | 250 | 错误 | `skipComment(String script, int start) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1759 | 259 | 错误 | `skipQuotedString(String script, int start, char quote) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1760 | 275 | 错误 | `skipLongBracket(String script, int start) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1761 | 294 | 错误 | `matches(List<Token> tokens, int index, TokenType type, String text) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitRemoteScriptAddressValidator.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitRemoteScriptAddressValidator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1769 | 35 | 错误 | `validateConfiguration(RateLimitScriptConfiguration config) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1770 | 70 | 错误 | `validateRemoteChecksums(RateLimitScriptConfiguration config) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1771 | 95 | 错误 | `validate(String value, RateLimitScriptConfiguration config) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1772 | 152 | 错误 | `isHostAllowed(String host, List<String> configured) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1773 | 162 | 错误 | `normalizeHost(String value) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1774 | 192 | 错误 | `resolve(String host) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1775 | 205 | 错误 | `isMetadataAddress(InetAddress address) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1776 | 220 | 错误 | `matchesIpv6(byte[] candidate, String literal) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1777 | 228 | 错误 | `normalizeMappedAddress(InetAddress address) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1778 | 240 | 错误 | `isNeverAllowedAddress(InetAddress address) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1779 | 247 | 错误 | `isPrivateAddress(InetAddress address) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1780 | 255 | 错误 | `isReservedAddress(InetAddress address) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1781 | 285 | 错误 | `isIpv4Mapped(byte[] bytes) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1782 | 302 | 错误 | `parseCidr(String value) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1783 | 349 | 错误 | `contains(Cidr cidr, InetAddress candidate) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitScriptRepository.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitScriptRepository.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1791 | 50 | 错误 | `RateLimitScriptRepository(RateLimitRuleRegistry ruleRegistry, ResourceLoader resourceLoader) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1792 | 56 | 错误 | `reload() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1793 | 87 | 复核 | `isReady(RateLimitScriptConfiguration expectedConfiguration) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（判断已发布脚本快照是否与请求捕获的配置版本一致） |
| PC-1794 | 107 | 错误 | `get(RateLimitAlgorithm algorithm) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1795 | 115 | 错误 | `load(RateLimitAlgorithm algorithm, RateLimitScriptConfiguration config) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1796 | 166 | 错误 | `loadLocal(RateLimitAlgorithm algorithm, RateLimitScriptConfiguration config) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1797 | 184 | 错误 | `validate(RateLimitAlgorithm algorithm, String value, String expectedChecksum, RateLimitScriptConfiguration config) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1798 | 215 | 错误 | `resolveRemoteUrl(RateLimitAlgorithm algorithm, RateLimitScriptConfiguration config) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1799 | 228 | 错误 | `validateRemoteUrl(String value, RateLimitAlgorithm algorithm, RateLimitScriptConfiguration config) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitEnforcementService.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitEnforcementService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1802 | 46 | 错误 | `check(ServerWebExchange exchange) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1803 | 80 | 错误 | `evaluate(List<RateLimitRule> candidates, ServerWebExchange exchange, String clientIp, RateLimitConfigurationSnapshot configuration, Map<RateLimitAlgorithm, String> requestScripts) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1804 | 111 | 错误 | `executeRule(MatchedRateLimitRule matched, String clientIp, ServerWebExchange exchange, Map<RateLimitAlgorithm, String> requestScripts) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1805 | 130 | 错误 | `selectResult(List<RateLimitCheckResult> results) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1806 | 140 | 错误 | `remainingRatio(RateLimitCheckResult result) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1807 | 152 | 错误 | `failureMode(ServerWebExchange exchange) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitKeyFactory.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitKeyFactory.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1811 | 22 | 错误 | `create(MatchedRateLimitRule matched, String clientIp, String method, String path) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1812 | 36 | 错误 | `normalizePath(String path) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1813 | 44 | 错误 | `hash(String value) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitMetrics.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitMetrics.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1815 | 37 | 错误 | `updateScriptReady(boolean ready) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1816 | 48 | 错误 | `recordScriptReload(boolean success) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1817 | 60 | 错误 | `record(RateLimitRule rule, String outcome, long durationNanos) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1818 | 83 | 错误 | `recordPolicy(String outcome) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitRuleMatcher.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitRuleMatcher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1823 | 47 | 错误 | `match(RateLimitRule rule, ServerWebExchange exchange, String clientIp) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1824 | 66 | 错误 | `normalizePath(String path) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitRuleRegistry.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitRuleRegistry.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1826 | 70 | 错误 | `onRefreshScopeRefreshed(RefreshScopeRefreshedEvent event) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1827 | 144 | 错误 | `toRule(GatewayRateLimitProperties.RuleProperties source) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1828 | 190 | 错误 | `warnBroadOverlap(List<RateLimitRule> rules) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1829 | 203 | 错误 | `requiresWindow(RateLimitAlgorithm algorithm) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1830 | 209 | 错误 | `resolveWindowMillis(Duration window, String ruleId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1831 | 220 | 错误 | `validateRateAndCapacity(double rate, int capacity, int cost, String ruleId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1832 | 227 | 错误 | `normalizePaths(List<String> configured, String ruleId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1833 | 241 | 错误 | `normalizeMethods(List<String> configured) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1834 | 251 | 错误 | `normalizeIpValues(List<String> configured) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1835 | 267 | 错误 | `normalizeValues(List<String> configured) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitScriptLoader.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitScriptLoader.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1845 | 62 | 错误 | `onEnvironmentChanged(EnvironmentChangeEvent event) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1846 | 73 | 错误 | `onRefreshScopeRefreshed(RefreshScopeRefreshedEvent event) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1847 | 105 | 复核 | `onShutdown() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（在应用关闭时清除脚本就绪状态，避免关闭阶段继续暴露可用指标） |
| PC-1848 | 110 | 错误 | `rootCause(Throwable error) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RedisRateLimitExecutor.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RedisRateLimitExecutor.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1851 | 62 | 错误 | `resolveScript(RateLimitAlgorithm algorithm, String source) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1852 | 72 | 错误 | `arguments(RateLimitRule rule) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1853 | 93 | 错误 | `toDecision(List<?> values) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1854 | 101 | 错误 | `number(Object value) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/TrustedProxyClientIpResolver.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/TrustedProxyClientIpResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1857 | 51 | 复核 | `resolve(ServerWebExchange exchange) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（解析客户端地址） |
| PC-1858 | 116 | 错误 | `networks(RateLimitConfigurationSnapshot configuration) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1859 | 129 | 错误 | `remoteAddress(ServerWebExchange exchange) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1860 | 144 | 错误 | `parseNetworks(List<String> configured) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1861 | 160 | 复核 | `canonicalizeAddress(String value) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（将 IP 字面量规范化为与 InetAddress.getHostAddress 一致的表示） |
| PC-1862 | 165 | 错误 | `parseAddress(String value) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1863 | 182 | 错误 | `parse(String value) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1864 | 206 | 错误 | `toCidr() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-1865 | 214 | 错误 | `contains(InetAddress candidate) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/security/GatewaySecurityEndpointMatcher.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/security/GatewaySecurityEndpointMatcher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1869 | 77 | 复核 | `normalizePath(String path) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（标准化请求路径，确保 Ant 匹配时带有前导斜杠） |
| PC-1870 | 88 | 复核 | `isBlank(String value) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/security/GatewaySecurityEndpointRule.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/security/GatewaySecurityEndpointRule.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1872 | 47 | 复核 | `any(String path) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建匹配任意请求方法的端点规则） |
| PC-1873 | 58 | 复核 | `of(String method, String path) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建匹配指定请求方法和路径的端点规则） |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/security/GatewayTokenContextResolver.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/security/GatewayTokenContextResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1876 | 75 | 错误 | `normalize(String value) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/session/PeachSaSessionForJacksonCustomized.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/session/PeachSaSessionForJacksonCustomized.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1879 | 27 | 复核 | `PeachSaSessionForJacksonCustomized() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（无参构造） |
| PC-1880 | 36 | 复核 | `PeachSaSessionForJacksonCustomized(String id) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（按会话 ID 创建对象） |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/support/GatewayTranslations.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/support/GatewayTranslations.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1882 | 34 | 复核 | `GatewayTranslations(ObjectMapper mapper, ObjectProvider<GatewayRedisOperations> provider) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（复用网关非阻塞连接，未配置时仍可返回原有安全提示） |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/GatewayRateLimitRedisConfigurationTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/GatewayRateLimitRedisConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1885 | 53 | 错误 | `startsWithOneLettuceConnectionForReactiveAndSaToken() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1886 | 81 | 错误 | `readsSentinelClusterAndSslFromSharedSettings() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1887 | 101 | 错误 | `field(Object filter, String name) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/exception/GatewayGlobalExceptionHandlerTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/exception/GatewayGlobalExceptionHandlerTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1888 | 28 | 错误 | `upstreamFailuresShouldUseUnavailableMessageWithExistingResponseContract() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1889 | 42 | 错误 | `unrelatedFailureShouldKeepGenericMessage() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/filter/GatewayRateLimitGlobalFilterTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/filter/GatewayRateLimitGlobalFilterTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1891 | 38 | 错误 | `shouldReturn429WithStandardRateLimitHeaders() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1892 | 65 | 错误 | `shouldFailClosedWith503WhenRedisExecutionFails() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1893 | 86 | 错误 | `shouldFailOpenWhenConfiguredAndRedisExecutionFails() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/RateLimitFoundationTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/RateLimitFoundationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1896 | 34 | 错误 | `shouldLoadEveryLocalLuaScript() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1897 | 51 | 错误 | `shouldAllowDifferentAlgorithmsForDifferentScopes() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1898 | 71 | 错误 | `shouldRejectDuplicateRuleIds() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1899 | 83 | 错误 | `shouldRejectWindowThatTruncatesToZeroMilliseconds() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1900 | 97 | 错误 | `shouldRejectWeightedCostGreaterThanGcraBurst() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1901 | 112 | 错误 | `shouldApplyPathSelectorsToIpScopeWithoutChangingIpBucketIdentity() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1902 | 137 | 错误 | `shouldUseLocaleIndependentAlgorithmConfigKeys() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1903 | 149 | 错误 | `shouldRejectImpossibleTokenBucketCost() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1904 | 163 | 错误 | `rule(String id, RateLimitScope scope, RateLimitAlgorithm algorithm) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1905 | 172 | 错误 | `uriRule(String id, RateLimitAlgorithm algorithm) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/RateLimitRedisIntegrationTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/RateLimitRedisIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1909 | 72 | 错误 | `setUp() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1910 | 87 | 错误 | `tearDown() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1911 | 97 | 错误 | `shouldExecuteEverySupportedAlgorithmAgainstRealRedis() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1912 | 114 | 错误 | `shouldShareExactTokenBucketQuotaAcrossIndependentGatewayClients() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1913 | 131 | 错误 | `shouldShareQuotaAcrossTwoIndependentGatewayEnforcementInstances() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1914 | 150 | 错误 | `shouldKeepQuotaExactUnderTenThousandConcurrentRequestsAcrossTwoClients() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1915 | 191 | 错误 | `shouldSurfaceLuaExecutionErrorsFromRedis() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1916 | 208 | 错误 | `shouldSurfaceRedisConnectionFailure() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1917 | 235 | 错误 | `enabledGlobalTokenBucketProperties() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1918 | 250 | 错误 | `createGatewayService(GatewayRateLimitProperties properties, ReactiveStringRedisTemplate redisTemplate) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1919 | 265 | 错误 | `newExchange() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1920 | 272 | 错误 | `connectionFactory() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1921 | 280 | 错误 | `rule(RateLimitAlgorithm algorithm, int limit, int capacity) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/RedisTopologySmokeTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/RedisTopologySmokeTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1924 | 42 | 错误 | `shouldExecuteAllRateLimitScriptsOnConfiguredRedisTopology() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1925 | 75 | 错误 | `createConnectionFactory(String mode) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1926 | 128 | 错误 | `required(String name) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1927 | 136 | 错误 | `rule(RateLimitAlgorithm algorithm) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/script/RateLimitLuaScriptValidatorTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/script/RateLimitLuaScriptValidatorTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1929 | 31 | 错误 | `shouldAcceptAllBundledRateLimitScripts() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1930 | 41 | 错误 | `shouldAcceptDirectSingleKeyCommandsAndIgnoreCommentsAndStringLiterals() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1931 | 104 | 错误 | `shouldRejectForbiddenLuaRuntimeLibraries() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1932 | 116 | 错误 | `readScript(String name) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/script/RateLimitScriptRepositoryTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/script/RateLimitScriptRepositoryTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1935 | 47 | 错误 | `startServer() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1936 | 120 | 错误 | `stopServer() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1937 | 127 | 错误 | `shouldPreferConfiguredRemoteScriptAndKeepLocalScriptsForUnconfiguredAlgorithms() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1938 | 148 | 错误 | `shouldNotFallbackToLocalWhenConfiguredRemoteUrlFails() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1939 | 163 | 错误 | `shouldRetainPreviousScriptSnapshotWhenRemoteReloadFails() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1940 | 190 | 错误 | `shouldPublishOnlyTheNewestScriptReload() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1941 | 218 | 错误 | `shouldKeepReadinessForAnAlreadyCapturedConfigurationSnapshot() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1942 | 235 | 错误 | `shouldRejectRemoteScriptWhenChecksumDoesNotMatch() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1943 | 248 | 错误 | `shouldRejectRemoteScriptWithInvalidLuaContract() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1944 | 262 | 错误 | `shouldRejectRemoteScriptWhenResponseExceedsConfiguredSizeLimit() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1945 | 277 | 错误 | `shouldFailRemoteScriptLoadWhenReadTimeoutIsExceeded() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1946 | 292 | 错误 | `shouldRejectMetadataAddressEvenWhenHostIsExplicitlyAllowlisted() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1947 | 305 | 错误 | `shouldRejectIpv6CloudMetadataAddressEvenWhenUlaNetworkIsAuthorized() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1948 | 319 | 错误 | `shouldRejectLoopbackEvenWhenHostIsAllowlisted() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1949 | 334 | 错误 | `shouldRejectPrivateAddressWithoutExplicitCidrAuthorization() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1950 | 350 | 错误 | `shouldRejectBroadOrPublicRemoteAuthorizationCidrs() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1951 | 365 | 错误 | `shouldRejectDnsHostResolvingToLoopbackWithoutExplicitCidrAuthorization() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1952 | 380 | 错误 | `shouldRejectBracketedIpv6LoopbackWithoutExplicitCidrAuthorization() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1953 | 393 | 错误 | `shouldRejectHostOutsideExplicitAllowlistBeforeConnecting() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1954 | 406 | 错误 | `shouldRejectHttpWhenHttpsIsRequired() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1955 | 420 | 错误 | `shouldRejectRemoteUrlContainingUserInfo() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1956 | 434 | 错误 | `shouldRejectRemoteUrlUsingNonAllowlistedPort() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1957 | 447 | 错误 | `shouldRejectIpv4MappedIpv6LoopbackAddress() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1958 | 461 | 错误 | `shouldRejectUnspecifiedMulticastAndLinkLocalAddresses() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1959 | 479 | 错误 | `shouldRejectRedirectResponseWithoutFollowingItsLocation() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1960 | 497 | 错误 | `allowLocalTestServer(GatewayRateLimitProperties.ScriptProperties scripts) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/NacosRateLimitRefreshIntegrationTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/NacosRateLimitRefreshIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1963 | 70 | 错误 | `awaitPublishedConfig(ConfigService client, String marker) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1964 | 82 | 错误 | `awaitConfig(BlockingQueue<String> pushedConfigs, String marker) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1965 | 99 | 错误 | `publishWithRetry(ConfigService configService, String content) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1966 | 111 | 错误 | `shouldReceiveNacosConfigAndPublishValidatedRuntimeSnapshotAfterRebinding() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1967 | 53 | 错误 | `NacosContainer() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitEnforcementServiceTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitEnforcementServiceTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1972 | 43 | 错误 | `shouldStopAtFirstRejectedRuleInPriorityOrder() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1973 | 68 | 错误 | `shouldRejectDenylistedClientIpBeforeEvaluatingRules() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1974 | 89 | 错误 | `shouldBypassAllRulesForAllowlistedIp() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1975 | 110 | 错误 | `shouldAllowWhenNoRuleMatches() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1976 | 129 | 错误 | `shouldReturnUnavailableUntilAllScriptsAreReadySoFailureModeCanBeApplied() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1977 | 156 | 错误 | `shouldExecuteWithTheScriptSnapshotCapturedBeforeRuleEvaluation() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1978 | 194 | 错误 | `shouldKeepPreviousMatchedRuleCapWhenInvalidRefreshIsRejected() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1979 | 228 | 错误 | `shouldStopBeforeRedisWhenMatchedRulesExceedRequestCap() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1980 | 251 | 错误 | `scriptSources() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1981 | 261 | 错误 | `service(GatewayRateLimitProperties properties, RedisRateLimitExecutor executor, TrustedProxyClientIpResolver ipResolver, RateLimitMetrics metrics) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1982 | 272 | 错误 | `rule(String id, RateLimitScope scope, RateLimitAlgorithm algorithm, int priority) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1983 | 285 | 错误 | `exchange() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitKeyFactoryTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitKeyFactoryTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1985 | 25 | 错误 | `shouldUseDifferentRedisKeysWhenRuleAlgorithmChanges() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitMetricsTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitMetricsTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1987 | 20 | 错误 | `shouldExposeScriptReadinessAndReloadOutcomesWithLowCardinalityTags() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitRuleRegistryTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitRuleRegistryTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1989 | 32 | 错误 | `shouldPublishRulesAndPolicyListsInOneImmutableSnapshot() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1990 | 48 | 错误 | `shouldRetainPreviousSnapshotWhenNewConfigurationIsInvalid() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1991 | 66 | 错误 | `shouldCanonicalizeIpv6IpPolicies() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1992 | 80 | 错误 | `shouldCaptureAllRequestExecutionSettingsInTheRuntimeSnapshot() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1993 | 96 | 错误 | `shouldCaptureRemoteScriptSecuritySettingsInTheRuntimeSnapshot() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1994 | 111 | 错误 | `shouldRetainPreviousSnapshotWhenRemoteScriptPortConfigurationIsInvalid() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1995 | 125 | 错误 | `shouldRejectBroadRemoteScriptCidrsWithoutReplacingTheRuntimeSnapshot() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1996 | 138 | 错误 | `shouldRequireAnExactHostAllowlistWhenRemoteScriptsAreConfigured() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1997 | 151 | 错误 | `shouldRetainPreviousSnapshotWhenFailureModeIsMissing() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1998 | 164 | 错误 | `shouldRequireSha256ForEachConfiguredRemoteScript() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-1999 | 176 | 错误 | `shouldRejectCidrsThatExtendBeyondRfc1918Blocks() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2000 | 189 | 错误 | `shouldCountOnlyEnabledRulesAgainstMaximum() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2001 | 206 | 错误 | `shouldRefreshAfterRefreshScopeEventAndKeepPreviousSnapshotWhenInvalid() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2002 | 238 | 错误 | `shouldRejectSlidingWindowLogCostAboveSafetyCap() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2003 | 253 | 错误 | `shouldRejectInvalidIpPolicyAddress() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2004 | 262 | 错误 | `rule(String id, RateLimitScope scope) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitRuntimeRefreshIntegrationTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitRuntimeRefreshIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2006 | 24 | 错误 | `shouldPublishTheLatestValuesAfterRapidConsecutiveEnvironmentChanges() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2007 | 55 | 错误 | `shouldApplyRateLimitEnableAndDisableChangesAfterRebinding() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2008 | 77 | 错误 | `shouldPublishNewRuntimeSnapshotOnlyAfterConfigurationRebindingCompletes() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitScriptLoaderTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/RateLimitScriptLoaderTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2010 | 31 | 错误 | `shouldRecordSuccessfulReloadWhenSnapshotIsPublished() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2011 | 57 | 错误 | `shouldNotRecordSupersededReloadAsSuccessful() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2012 | 84 | 错误 | `shouldKeepApplicationStartupWhenInitialScriptLoadFails() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2013 | 102 | 错误 | `shouldRegisterNotReadyGaugeWhenRateLimitingIsDisabledAtStartup() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2014 | 118 | 错误 | `shouldRefreshReadinessOnConfigurationChangesWhileDisabled() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2015 | 142 | 错误 | `shouldRecordFailedReloadAndPreservePreviousReadiness() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2016 | 168 | 错误 | `shouldClearScriptReadinessWhenApplicationShutsDown() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/TrustedProxyClientIpResolverTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/service/TrustedProxyClientIpResolverTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2018 | 24 | 错误 | `shouldIgnoreForwardedHeaderFromUntrustedPeer() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2019 | 39 | 错误 | `shouldResolveFirstUntrustedHopFromRightOfTrustedProxyChain() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2020 | 54 | 错误 | `shouldCombineDuplicateForwardedForHeaderFieldsInWireOrder() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2021 | 70 | 错误 | `shouldFallbackToTcpPeerWhenForwardedChainIsMalformed() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2022 | 85 | 错误 | `shouldKeepPreviousTrustedProxyNetworksWhenInvalidRefreshIsRejected() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/security/GatewayTokenContextResolverTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/security/GatewayTokenContextResolverTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2024 | 34 | 错误 | `shouldResolveOrganizationFromTokenSession() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2025 | 43 | 错误 | `shouldResolveOrganizationFromIndependentDeviceTokensAndReflectSwitches() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2026 | 66 | 错误 | `shouldNotResolveContextWhenCurrentTokenSessionContextIsCleared() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2027 | 82 | 错误 | `shouldKeepOrganizationContextIsolatedBetweenTokenSessions() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2028 | 92 | 错误 | `loginWithOrgContext(String loginId, String device, String orgId) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2029 | 109 | 错误 | `updateCurrentTokenContext(String token, String orgId) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2030 | 122 | 错误 | `logoutLoginId(String loginId) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2031 | 137 | 错误 | `resolveCurrentToken(String token) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-gateway/peach-gateway-launch/src/main/java/com/peach/gateway/launch/PeachGatewayApplication.java](peach-gateway/peach-gateway-launch/src/main/java/com/peach/gateway/launch/PeachGatewayApplication.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2032 | 20 | 错误 | `main(String[] args) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-generator/peach-generator-launch/src/main/java/com/peach/generator/launch/PeachGeneratorApplication.java](peach-generator/peach-generator-launch/src/main/java/com/peach/generator/launch/PeachGeneratorApplication.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2034 | 60 | 错误 | `sqlSessionFactoryBean(DataSource dataSource) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-generator/peach-generator-launch/src/main/java/com/peach/generator/launch/health/HealthController.java](peach-generator/peach-generator-launch/src/main/java/com/peach/generator/launch/health/HealthController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2036 | 30 | 错误 | `health() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-generator/peach-generator-rest/src/main/java/com/peach/generator/rest/advice/GlobalExceptionHandler.java](peach-generator/peach-generator-rest/src/main/java/com/peach/generator/rest/advice/GlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2040 | 36 | 错误 | `handleBusinessException(BusinessException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2041 | 45 | 错误 | `handleLockException(LockException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2042 | 52 | 错误 | `handleBindException(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2043 | 62 | 错误 | `handleConstraintViolationException(ConstraintViolationException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2044 | 73 | 错误 | `handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2045 | 81 | 错误 | `handleMissingServletRequestParameterException(MissingServletRequestParameterException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2046 | 88 | 错误 | `handleRequestBody(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2047 | 95 | 错误 | `handleIllegalArgumentException(IllegalArgumentException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2048 | 120 | 错误 | `handleException(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2049 | 133 | 错误 | `resolveBindingMessage(BindingResult bindingResult) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2050 | 148 | 错误 | `resolveMessage(String primary, String fallback, String defaultMessage) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2051 | 167 | 错误 | `isDataConflictException(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-message/peach-message-common/src/main/java/com/peach/message/common/MessageCategoryConfig.java](peach-message/peach-message-common/src/main/java/com/peach/message/common/MessageCategoryConfig.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2054 | 37 | 错误 | `getTypes(MessageEnum.MessageCategory category) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-message/peach-message-launch/src/main/java/com/peach/message/launch/PeachMessageApplication.java](peach-message/peach-message-launch/src/main/java/com/peach/message/launch/PeachMessageApplication.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2069 | 57 | 错误 | `sqlSessionFactoryBean(DataSource dataSource) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-message/peach-message-launch/src/main/java/com/peach/message/launch/health/HealthController.java](peach-message/peach-message-launch/src/main/java/com/peach/message/launch/health/HealthController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2071 | 29 | 错误 | `health() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-message/peach-message-rest/src/main/java/com/peach/message/rest/advice/GlobalExceptionHandler.java](peach-message/peach-message-rest/src/main/java/com/peach/message/rest/advice/GlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2083 | 36 | 错误 | `handleBusinessException(BusinessException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2084 | 45 | 错误 | `handleLockException(LockException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2085 | 52 | 错误 | `handleBindException(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2086 | 62 | 错误 | `handleConstraintViolationException(ConstraintViolationException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2087 | 73 | 错误 | `handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2088 | 81 | 错误 | `handleMissingServletRequestParameterException(MissingServletRequestParameterException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2089 | 88 | 错误 | `handleRequestBody(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2090 | 95 | 错误 | `handleIllegalArgumentException(IllegalArgumentException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2091 | 120 | 错误 | `handleException(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2092 | 133 | 错误 | `resolveBindingMessage(BindingResult bindingResult) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2093 | 148 | 错误 | `resolveMessage(String primary, String fallback, String defaultMessage) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2094 | 167 | 错误 | `isDataConflictException(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-message/peach-message-rest/src/main/java/com/peach/message/rest/internal/MessageController.java](peach-message/peach-message-rest/src/main/java/com/peach/message/rest/internal/MessageController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2097 | 48 | 错误 | `query(Integer pageNum, Integer pageSize, Integer readFlag) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2098 | 102 | 错误 | `queryUnreadCount() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2099 | 130 | 错误 | `read(String messageId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2100 | 143 | 错误 | `readAll() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2101 | 169 | 错误 | `queryByCategory(String messageCategory, String messageType, Integer pageNum, Integer pageSize, Integer readFlag) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2102 | 184 | 错误 | `queryUnreadCountByCategory(String messageCategory, String messageType) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2103 | 192 | 错误 | `readAllByCategory(String messageCategory, String messageType) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-message/peach-message-service/src/main/java/com/peach/message/config/MessageSameTokenWebFilter.java](peach-message/peach-message-service/src/main/java/com/peach/message/config/MessageSameTokenWebFilter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2105 | 49 | 错误 | `isWhiteList(String path) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-message/peach-message-service/src/main/java/com/peach/message/config/MessageUserContextWebFilter.java](peach-message/peach-message-service/src/main/java/com/peach/message/config/MessageUserContextWebFilter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2106 | 36 | 复核 | `MessageUserContextWebFilter(UserContextSupport contextSupport, MessageUserContextAccessor accessor) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（注入用户缓存读取入口，并保证线程上下文访问器先于请求注册） |

### [peach-message/peach-message-service/src/main/java/com/peach/message/config/OpenApiConfig.java](peach-message/peach-message-service/src/main/java/com/peach/message/config/OpenApiConfig.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2109 | 52 | 错误 | `completeOpenApi() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-message/peach-message-service/src/main/java/com/peach/message/config/RedisWebSocketConfiguration.java](peach-message/peach-message-service/src/main/java/com/peach/message/config/RedisWebSocketConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2110 | 23 | 错误 | `webSocketRedisMessageListenerContainer(RedisConnectionFactory connectionFactory, RedisWebSocketSubscriber subscriber) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-message/peach-message-service/src/main/java/com/peach/message/config/WebSocketConfiguration.java](peach-message/peach-message-service/src/main/java/com/peach/message/config/WebSocketConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2111 | 29 | 错误 | `webSocketHandlerMapping() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/main/java/com/peach/mongo/MongoAutoConfigure.java](peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/main/java/com/peach/mongo/MongoAutoConfigure.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2116 | 42 | 错误 | `mongoDatabaseFactory(MongoClient mongoClient, PeachMongoProperties properties) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2117 | 59 | 错误 | `mongoClient(PeachMongoProperties properties, ObjectProvider<MongoCommandMetrics> metrics) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2118 | 88 | 错误 | `mongoTemplate(MongoDatabaseFactory mongoDatabaseFactory, PeachMongoProperties peachMongoProperties) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/main/java/com/peach/mongo/MongoMetricsAutoConfiguration.java](peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/main/java/com/peach/mongo/MongoMetricsAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2119 | 29 | 错误 | `mongoCommandMetrics(MeterRegistry meterRegistry) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/main/java/com/peach/mongo/MongoService.java](peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/main/java/com/peach/mongo/MongoService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2120 | 39 | 复核 | `MongoService(MongoTemplate mongoTemplate, PeachMongoProperties properties) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（Spring 配置的查询物化上限，拒绝危险的大列表而不静默截断） |
| PC-2121 | 43 | 错误 | `MongoService(MongoTemplate mongoTemplate, int maxListSize, int maxPageSize) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/main/java/com/peach/mongo/log/MongoCommandText.java](peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/main/java/com/peach/mongo/log/MongoCommandText.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2127 | 63 | 复核 | `of(BsonDocument command) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（同时生成两种文本，供测试对照） |
| PC-2128 | 77 | 错误 | `renderDocument(BsonDocument document, Scope scope, List<String> values) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2129 | 95 | 错误 | `renderValue(String key, BsonValue value, Scope scope, List<String> values, StringBuilder rendered) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2130 | 112 | 错误 | `renderArray(String key, BsonArray array, Scope scope, List<String> values, StringBuilder rendered) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2131 | 147 | 错误 | `childScope(String key, BsonValue value, Scope scope) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2132 | 157 | 错误 | `literal(BsonValue value) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/main/java/com/peach/mongo/log/MongoCommands.java](peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/main/java/com/peach/mongo/log/MongoCommands.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2135 | 118 | 错误 | `arrayHasEmptyQuery(BsonDocument command, String field) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/main/java/com/peach/mongo/log/PeachMongoCommandListener.java](peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/main/java/com/peach/mongo/log/PeachMongoCommandListener.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2136 | 53 | 错误 | `PeachMongoCommandListener(PeachMongoProperties.Log properties, MongoCommandMetrics metrics) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2137 | 104 | 错误 | `write(String database, String commandName, BsonDocument command, BsonDocument response, long elapsed, Throwable failure) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2138 | 149 | 错误 | `writeStatement(boolean warn, String statementId, String statement, String parameters, String elapsedText) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2139 | 177 | 错误 | `elapsedText(String statementId, long elapsed) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2140 | 185 | 错误 | `forget(long operationId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2141 | 195 | 错误 | `safeLog(Runnable action) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/test/java/com/peach/mongo/MongoMaterializationLimitTest.java](peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/test/java/com/peach/mongo/MongoMaterializationLimitTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2142 | 29 | 错误 | `unboundedListShouldFailWhenMoreDocumentsExistThanAllowed() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2143 | 53 | 错误 | `explicitOversizedLimitOrPageMustFailWithoutRunningMongoQuery() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/test/java/com/peach/mongo/MongoServicePaginationTest.java](peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/test/java/com/peach/mongo/MongoServicePaginationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2144 | 31 | 错误 | `shouldPreserveLongDocumentTotal() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2145 | 51 | 错误 | `shouldRejectInvalidPagingBeforeDatabaseAccess() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2146 | 62 | 错误 | `shouldPropagateMongoReadFailure() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/test/java/com/peach/mongo/log/MongoCommandsTest.java](peach-middleware/peach-mongo/peach-mongo-autoconfigure/src/test/java/com/peach/mongo/log/MongoCommandsTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2147 | 18 | 错误 | `shouldBuildExecutableStatementId() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2148 | 35 | 错误 | `shouldKeepDriverFieldsLiteralAndMaskWriteValues() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2149 | 47 | 错误 | `shouldDetectEmptyWriteFilterAndResultSize() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2150 | 58 | 错误 | `shouldMaskFindAndModifyUpdateWithoutMaskingCollectionName() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-mongo/peach-mongo-quickstart/src/main/java/com/peach/mongo/quickstart/example/AuditLogPageDeleteExample.java](peach-middleware/peach-mongo/peach-mongo-quickstart/src/main/java/com/peach/mongo/quickstart/example/AuditLogPageDeleteExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2151 | 113 | 复核 | `findById(String id) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（按文档 id 查询，用于核对删除结果） |
| PC-2152 | 121 | 复核 | `clear() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（清空演示集合，避免样例数据互相干扰） |

### [peach-middleware/peach-mongo/peach-mongo-quickstart/src/main/java/com/peach/mongo/quickstart/example/AuditLogUpdateExample.java](peach-middleware/peach-mongo/peach-mongo-quickstart/src/main/java/com/peach/mongo/quickstart/example/AuditLogUpdateExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2154 | 72 | 复核 | `findById(String id) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（按文档 id 查询，用于核对更新结果） |
| PC-2155 | 80 | 复核 | `clear() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（清空演示集合，避免样例数据互相干扰） |

### [peach-middleware/peach-mongo/peach-mongo-quickstart/src/main/java/com/peach/mongo/quickstart/example/AuditLogWriteQueryExample.java](peach-middleware/peach-mongo/peach-mongo-quickstart/src/main/java/com/peach/mongo/quickstart/example/AuditLogWriteQueryExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2157 | 81 | 复核 | `clear() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（清空演示集合，避免样例数据互相干扰） |

### [peach-middleware/peach-mongo/peach-mongo-quickstart/src/main/java/com/peach/mongo/quickstart/runner/MongoDemoRunner.java](peach-middleware/peach-mongo/peach-mongo-quickstart/src/main/java/com/peach/mongo/quickstart/runner/MongoDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2159 | 46 | 错误 | `runWriteQueryDemo() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2160 | 60 | 错误 | `runUpdateDemo() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2161 | 74 | 错误 | `runPageDeleteDemo() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-mongo/peach-mongo-quickstart/src/test/java/com/peach/mongo/quickstart/MongoCapabilityTest.java](peach-middleware/peach-mongo/peach-mongo-quickstart/src/test/java/com/peach/mongo/quickstart/MongoCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2165 | 61 | 错误 | `clean() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2166 | 68 | 错误 | `shouldInsertAndQueryAuditLog() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2167 | 83 | 错误 | `shouldUpdateAuditLogAction() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2168 | 94 | 错误 | `shouldPageAndDeleteAuditLogs() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-mongo/peach-mongo-quickstart/src/test/java/com/peach/quickstart/QuickstartBootstrapTest.java](peach-middleware/peach-mongo/peach-mongo-quickstart/src/test/java/com/peach/quickstart/QuickstartBootstrapTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2170 | 23 | 错误 | `shouldExposeSingleSpringBootApplicationEntryPoint() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/autoconfigure/PeachOpenfeignAutoConfiguration.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/autoconfigure/PeachOpenfeignAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2171 | 67 | 错误 | `isPresent(String className) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/autoconfigure/PeachOpenfeignClientAutoConfiguration.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/autoconfigure/PeachOpenfeignClientAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2172 | 82 | 复核 | `peachFeignErrorDecoder(PeachOpenfeignProperties properties) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建统一错误解码器，用于标准化下游异常语义） |
| PC-2173 | 127 | 复核 | `peachFeignFallbackSupport() 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建业务 fallbackFactory 可复用的辅助支持对象） |
| PC-2174 | 142 | 复核 | `peachFeignFallbackValidator(PeachOpenfeignProperties properties, Environment environment, Map<String, FeignClientFactoryBean> feignClients) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建 fallback 启动校验器，检测是否缺少 fallback fallbackFactor） |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/autoconfigure/PeachOpenfeignSentinelAutoConfiguration.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/autoconfigure/PeachOpenfeignSentinelAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2175 | 42 | 错误 | `logSentinelConfig() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/autoconfigure/PeachOpenfeignWebAutoConfiguration.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/autoconfigure/PeachOpenfeignWebAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2176 | 50 | 复核 | `peachOpenfeignNamedClientMerger(PeachOpenfeignProperties properties, FeignClientProperties feignClientProperties) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建命名客户端配置合并器） |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/config/PeachOpenfeignProperties.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/config/PeachOpenfeignProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2182 | 97 | 错误 | `buildDefaultNamedClients() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/exception/FeignUploadSizeLimitException.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/exception/FeignUploadSizeLimitException.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2196 | 18 | 错误 | `FeignUploadSizeLimitException(String requestUrl, long contentLength, long maxBytes) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/exception/PeachFeignException.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/exception/PeachFeignException.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2198 | 16 | 错误 | `PeachFeignException(String clientName, String methodKey, String message) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2199 | 22 | 错误 | `PeachFeignException(String clientName, String methodKey, String message, Throwable cause) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/exception/PeachFeignRemoteException.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/exception/PeachFeignRemoteException.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2202 | 16 | 错误 | `PeachFeignRemoteException(String clientName, String methodKey, int status, String reason, String message, Throwable cause) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachFeignFallbackSupport.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachFeignFallbackSupport.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2204 | 49 | 复核 | `isRateLimited(Throwable cause) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（判断降级原因是否为 Sentinel 限流） |
| PC-2205 | 73 | 错误 | `hasCauseType(Throwable cause, String simpleName) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachFeignFallbackValidator.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachFeignFallbackValidator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2208 | 129 | 复核 | `hasFallback(FeignClientFactoryBean factoryBean) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（检查 Feign 客户端工厂是否配置了 fallback 或 fallbackFactory） |
| PC-2209 | 158 | 复核 | `isConfigured(Class<?> clazz) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（判断给定类型是否为有效配置（非 Void 类型）） |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachOpenFeignErrorDecoder.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachOpenFeignErrorDecoder.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2211 | 44 | 错误 | `classify(String methodKey, Response response, int status) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2212 | 62 | 错误 | `resolveClientName(String methodKey) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachOpenfeignNamedClientMerger.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachOpenfeignNamedClientMerger.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2213 | 47 | 错误 | `mergeNamedClient(Map<String, FeignClientProperties.FeignClientConfiguration> config, String clientName, PeachOpenfeignProperties.NamedClientOptions options) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2214 | 66 | 错误 | `normalizeTimeout(Integer timeoutMillis) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachOpenfeignRequestInterceptor.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachOpenfeignRequestInterceptor.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2217 | 49 | 错误 | `apply(RequestTemplate template) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-2218 | 123 | 错误 | `sanitizeAuthorization(RequestTemplate template) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2219 | 139 | 错误 | `relayAuthorization(RequestTemplate template) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2220 | 237 | 错误 | `sanitizeHeaderValue(String headerName, String value, int maxLength, RequestTemplate template) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2221 | 253 | 错误 | `containsControlCharacter(String value) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2222 | 281 | 错误 | `hasTruthyHeader(RequestTemplate template, String headerName) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2223 | 298 | 错误 | `safePath(RequestTemplate template) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachOpenfeignRetryPolicy.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachOpenfeignRetryPolicy.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2224 | 29 | 错误 | `PeachOpenfeignRetryPolicy(PeachOpenfeignProperties properties) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2225 | 79 | 错误 | `canRetryStatus(String method, int status) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2226 | 85 | 错误 | `canRetryException(Throwable throwable) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachOpenfeignRetryer.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachOpenfeignRetryer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2228 | 54 | 错误 | `clone() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/web/PeachOpenfeignExceptionHandler.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/web/PeachOpenfeignExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2229 | 53 | 复核 | `handlePeachFeignRemoteException(PeachFeignRemoteException exception) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（处理远端 HTTP 错误异常） |
| PC-2230 | 96 | 复核 | `handleFeignSameTokenException(FeignSameTokenException exception) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（处理 Same-Token 缺失异常） |
| PC-2231 | 116 | 错误 | `logRemoteException(PeachFeignRemoteException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2232 | 131 | 错误 | `responseByStatus(int status, String remoteMessage) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/test/java/com/peach/openfeign/autoconfigure/FeignBeanConditionStartupTest.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/test/java/com/peach/openfeign/autoconfigure/FeignBeanConditionStartupTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2234 | 25 | 错误 | `shouldSkipNamedClientMergerWithoutFeignPropertiesBean() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2235 | 33 | 错误 | `shouldCreateMergerWhenFeignPropertiesBeanExists() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/test/java/com/peach/openfeign/support/OpenFeignRetryPolicyTest.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/test/java/com/peach/openfeign/support/OpenFeignRetryPolicyTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2237 | 37 | 错误 | `shouldRespectDisabledRetryOption() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2238 | 44 | 错误 | `failure(Request.HttpMethod method) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-openfeign/peach-openfeign-starter/src/test/java/com/peach/openfeign/quickstart/OpenFeignCapabilityTest.java](peach-middleware/peach-openfeign/peach-openfeign-starter/src/test/java/com/peach/openfeign/quickstart/OpenFeignCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2239 | 46 | 错误 | `availablePort() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2240 | 64 | 错误 | `shouldEchoViaLocalStubFeignClient() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2241 | 73 | 错误 | `shouldClassifyHttp500AsRemoteException() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2242 | 80 | 错误 | `shouldClassifyHttp408AsTimeoutException() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-openfeign/peach-openfeign-starter/src/test/java/com/peach/openfeign/quickstart/runner/OpenFeignDemoRunner.java](peach-middleware/peach-openfeign/peach-openfeign-starter/src/test/java/com/peach/openfeign/quickstart/runner/OpenFeignDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2245 | 38 | 错误 | `runSuccessDemo() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2246 | 46 | 错误 | `runErrorDemo() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2247 | 54 | 错误 | `runTimeoutDemo() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-openfeign/peach-openfeign-starter/src/test/java/com/peach/openfeign/quickstart/web/DownstreamStubController.java](peach-middleware/peach-openfeign/peach-openfeign-starter/src/test/java/com/peach/openfeign/quickstart/web/DownstreamStubController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2248 | 45 | 复核 | `fail() 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（返回 500，触发 ErrorDecoder 的远端失败分类） |
| PC-2249 | 54 | 复核 | `timeout() 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（返回 408，触发 ErrorDecoder 的超时分类） |

### [peach-middleware/peach-redis/peach-redis-autoconfigure/src/main/java/com/peach/redis/autoconfigure/PeachRedisAutoConfiguration.java](peach-middleware/peach-redis/peach-redis-autoconfigure/src/main/java/com/peach/redis/autoconfigure/PeachRedisAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2251 | 55 | 错误 | `redisPoolConfigs(PeachRedisProperties props) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2252 | 70 | 错误 | `jedisConnectionFactory(JedisPoolConfig jedisPoolConfigs, PeachRedisProperties props) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2253 | 95 | 错误 | `redisTemplate(RedisConnectionFactory factory) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2254 | 115 | 错误 | `stringRedisTemplate(RedisConnectionFactory factory) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redis/peach-redis-autoconfigure/src/test/java/com/peach/redis/autoconfigure/PeachRedisAutoConfigurationTest.java](peach-middleware/peach-redis/peach-redis-autoconfigure/src/test/java/com/peach/redis/autoconfigure/PeachRedisAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2258 | 30 | 错误 | `respectsExistingRedisConnectionFactory() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2259 | 42 | 错误 | `disabledRedisDoesNotCreateFactory() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2260 | 51 | 错误 | `mapsDataAndSentinelCredentialsToDistinctJedisFields() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2261 | 67 | 错误 | `mapsClusterAclUsernameAndRejectsNonzeroDatabase() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/autoconfigure/MultiCacheAutoConfiguration.java](peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/autoconfigure/MultiCacheAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2262 | 53 | 错误 | `cacheListenerContainer(MultiCacheConfig cacheConfig, RedisTemplate<K, V> redisTemplate, MultiCacheManager cacheManager) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/listener/CacheMessageCodec.java](peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/listener/CacheMessageCodec.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2270 | 24 | 错误 | `serialize(CacheMessage message) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2271 | 34 | 错误 | `deserialize(byte[] body) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/listener/CacheMessageListener.java](peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/listener/CacheMessageListener.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2273 | 37 | 错误 | `onChannelSubscribed(byte[] channel, long count) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/manager/MultiCache.java](peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/manager/MultiCache.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2274 | 87 | 错误 | `MultiCache(String cacheName, RedisTemplate redisTemplate, Cache<Object, Object> caffeineCache, MultiCacheConfig config, RedisDao redisDao) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2275 | 180 | 错误 | `putIfAbsent(Object key, Object value) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/manager/MultiCacheManager.java](peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/manager/MultiCacheManager.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2277 | 49 | 错误 | `MultiCacheManager(RedisTemplate redisTemplate, MultiCacheConfig cacheConfig, RedisDao redisDao) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2278 | 176 | 错误 | `clearLocal(String cacheName, Object key, Integer sender) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/manager/MultiCacheManagerService.java](peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/manager/MultiCacheManagerService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2279 | 40 | 复核 | `MultiCacheManagerService(MultiCacheManager cacheManager) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（保留原有构造入口，不为无受管执行器的实例隐式创建线程） |
| PC-2280 | 50 | 复核 | `MultiCacheManagerService(MultiCacheManager cacheManager, VirtualExecutorRegistry virtualExecutorRegistry) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（注册可选的虚拟线程受管组，异步清理只通过此组提交） |
| PC-2281 | 59 | 复核 | `getCacheManager() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-2282 | 69 | 复核 | `getCache(String cacheName) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取缓存对象） |
| PC-2283 | 78 | 复核 | `getCacheNames() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取所有缓存名称） |
| PC-2284 | 206 | 复核 | `clearAll() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（清空所有缓存） |
| PC-2285 | 229 | 复核 | `getOrDefault(String cacheName, Object key, T defaultValue) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取缓存值，带默认值） |
| PC-2286 | 237 | 复核 | `contains(String cacheName, Object key) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（检查缓存是否存在） |
| PC-2287 | 247 | 复核 | `put(Object key, Object value) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认缓存名） |
| PC-2288 | 255 | 复核 | `get(Object key) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认缓存名） |
| PC-2289 | 263 | 复核 | `getOrDefault(Object key, T defaultValue) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认缓存名） |
| PC-2290 | 271 | 复核 | `getOrElse(Object key, Supplier<T> supplier) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认缓存名） |
| PC-2291 | 278 | 复核 | `evict(Object key) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认缓存名） |

### [peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/test/java/com/peach/redis/listener/CacheMessageSerializationTest.java](peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/test/java/com/peach/redis/listener/CacheMessageSerializationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2294 | 24 | 错误 | `shouldOmitKeyAfterJavaSerializationRoundTrip() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2295 | 46 | 错误 | `jsonPubSubMustNotExposeBusinessKeyAndInvalidatesEntireCache() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/test/java/com/peach/redis/listener/CacheResubscriptionTest.java](peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/test/java/com/peach/redis/listener/CacheResubscriptionTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2297 | 23 | 错误 | `eachSubscriptionConfirmationInvalidatesLocalCachesWithoutRedisWrites() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/test/java/com/peach/redis/manager/MultiCacheInstanceLimitTest.java](peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/test/java/com/peach/redis/manager/MultiCacheInstanceLimitTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2298 | 27 | 错误 | `shouldBoundConcurrentDynamicCacheCreation() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2299 | 60 | 错误 | `shouldPreserveConfiguredNamesBeforeLazyInstantiation() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/test/java/com/peach/redis/manager/MultiCacheInvalidationRaceTest.java](peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/test/java/com/peach/redis/manager/MultiCacheInvalidationRaceTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2300 | 30 | 错误 | `shouldNotRepopulateL1AfterConcurrentInvalidation() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/test/java/com/peach/redis/manager/MultiCacheManagedClearTest.java](peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/test/java/com/peach/redis/manager/MultiCacheManagedClearTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2301 | 27 | 错误 | `shouldRejectUnconfiguredManagedGroup() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2302 | 36 | 错误 | `shouldSubmitToManagedGroupAndPropagateRejection() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/multicache/quickstart/domain/Product.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/multicache/quickstart/domain/Product.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2303 | 27 | 错误 | `Product(String id, String name, BigDecimal price) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/multicache/quickstart/example/ProductAnnotationCacheExample.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/multicache/quickstart/example/ProductAnnotationCacheExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2304 | 31 | 复核 | `getById(String productId) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（首次调用回源并缓存；同 key 再次调用应命中多级缓存） |
| PC-2305 | 40 | 复核 | `evict(String productId) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（主动失效缓存，使下一次 {@link #getById(String)} 重新回源） |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/multicache/quickstart/example/ProductManagerCacheExample.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/multicache/quickstart/example/ProductManagerCacheExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2307 | 86 | 复核 | `evict(String productId) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（按 key 失效，后续 getOrLoad 会再次回源） |
| PC-2308 | 91 | 错误 | `requiredCache() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2309 | 99 | 错误 | `asMultiCache(Cache cache) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2310 | 106 | 错误 | `getProduct(Cache cache, String productId) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/multicache/quickstart/example/ScopedCacheExample.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/multicache/quickstart/example/ScopedCacheExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2313 | 33 | 复核 | `find(String scope, String productId) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（通过 Spring 代理调用；生产实现应在此查询权威数据源） |
| PC-2314 | 44 | 复核 | `evict(String scope, String productId) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（注解失效同样必须经 Spring 代理调用） |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/multicache/quickstart/runner/MulticacheDemoRunner.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/multicache/quickstart/runner/MulticacheDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2317 | 38 | 错误 | `runManagerDemo() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2318 | 59 | 错误 | `runAnnotationDemo() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/stream/quickstart/consumer/OrderStatusMessageConsumer.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/stream/quickstart/consumer/OrderStatusMessageConsumer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2321 | 101 | 复核 | `replay(ObjectRecord<String, String> message) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（模拟重复投递：对同一 RecordId 再次调用 accept） |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/stream/quickstart/example/OrderStreamExample.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/stream/quickstart/example/OrderStreamExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2322 | 29 | 错误 | `OrderStreamExample(RedisStreamPushHandler redisStreamPushHandler, OrderStatusMessageConsumer messageConsumer, String streamName) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/tool/quickstart/config/RedisToolDemoContext.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/tool/quickstart/config/RedisToolDemoContext.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2323 | 25 | 错误 | `RedisToolDemoContext(RedisToolDemoProperties properties, RedisDao redisDao) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/tool/quickstart/enums/RedisToolKey.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/tool/quickstart/enums/RedisToolKey.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2324 | 36 | 错误 | `RedisToolKey(String pattern, String keyIntroduce, String valueIntroduce) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/tool/quickstart/example/RedisToolOperationsExample.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/tool/quickstart/example/RedisToolOperationsExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2325 | 46 | 错误 | `run() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2326 | 60 | 错误 | `stringAndTtl() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2327 | 87 | 错误 | `hash() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2328 | 103 | 错误 | `list() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2329 | 129 | 错误 | `set() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2330 | 147 | 错误 | `sortedSet() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2331 | 168 | 错误 | `keyAndScan() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2332 | 184 | 错误 | `publishAndSubscribe() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2333 | 200 | 错误 | `check(boolean result, String operation) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/tool/quickstart/example/SessionStringExample.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/tool/quickstart/example/SessionStringExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2335 | 33 | 错误 | `get(String sessionId) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/tool/quickstart/example/UserProfileHashExample.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/tool/quickstart/example/UserProfileHashExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2336 | 29 | 错误 | `saveProfile(String userId, String nickname, String city) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2337 | 38 | 错误 | `getNickname(String userId) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/tool/quickstart/example/UserTagSetExample.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/tool/quickstart/example/UserTagSetExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2338 | 28 | 错误 | `addTags(String userId, String... tags) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2339 | 36 | 错误 | `listTags(String userId) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/tool/quickstart/runner/RedisToolDemoRunner.java](peach-middleware/peach-redis/peach-redis-quickstart/src/main/java/com/peach/redis/tool/quickstart/runner/RedisToolDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2340 | 74 | 错误 | `runSessionDemo() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2341 | 82 | 错误 | `runProfileDemo() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2342 | 91 | 错误 | `runTagDemo() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/multicache/quickstart/MultiCacheTwoClientServerIntegrationTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/multicache/quickstart/MultiCacheTwoClientServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2344 | 36 | 错误 | `peerUpdateInvalidatesLocalL1AndNextReadFindsNewValue() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2345 | 109 | 错误 | `resubscriptionClearsL1ValuesThatMissedPubSubMessages() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2346 | 189 | 错误 | `localWriteCannotOutliveShortRedisTtl() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2347 | 216 | 错误 | `lateRedisRefillUsesActualRemainingTtlRatherThanBaseTtl() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2348 | 247 | 错误 | `factory() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/multicache/quickstart/MulticacheCapabilityTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/multicache/quickstart/MulticacheCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2349 | 53 | 错误 | `redisProperties(DynamicPropertyRegistry registry) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2350 | 92 | 错误 | `setUp() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2351 | 100 | 错误 | `strongReferenceConfigurationShouldCreateCacheWithoutException() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2352 | 109 | 错误 | `loaderExceptionShouldPreserveOriginalCause() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2353 | 121 | 错误 | `cacheManagerShouldPutGetAndReloadAfterEvict() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2354 | 141 | 错误 | `shouldHitRedisAndRefillLocalAfterClearLocal() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2355 | 149 | 错误 | `annotationShouldCacheAndReloadAfterEvict() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2356 | 163 | 错误 | `shouldShareAnnotationAndManualEvictionKeysWithinScope() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/LegacyCodecCompatibilityServerIntegrationTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/LegacyCodecCompatibilityServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2359 | 46 | 错误 | `connect() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2360 | 76 | 错误 | `cleanUp() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2361 | 89 | 错误 | `valueBytesMatchAndCurrentReaderCanReadLegacyData() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2362 | 104 | 错误 | `newHashValueIsReadableByLegacyTemplateAndPreservesTtl() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2363 | 118 | 错误 | `uniqueKey(String suffix) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2364 | 124 | 错误 | `sessionLikePayload() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/RedisAclAuthenticationServerIntegrationTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/RedisAclAuthenticationServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2366 | 26 | 错误 | `wrongAclPasswordIsRejected() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2367 | 39 | 错误 | `assertAuthenticationRejected(RedisStandaloneConfiguration configuration) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/RedisOnlyCapabilityTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/RedisOnlyCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2369 | 39 | 错误 | `configure(DynamicPropertyRegistry properties) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2370 | 58 | 错误 | `redisOnlyStarterShouldUseJedisAndNotCreateRedisson() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/RedisOnlyServerIntegrationTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/RedisOnlyServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2373 | 44 | 错误 | `redisOnlyStarterShouldPersistWithoutCreatingRedisson() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/RedisTopologyServerIntegrationTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/RedisTopologyServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2375 | 49 | 错误 | `redisOnlyStarterPersistsOnConfiguredTopology() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/SentinelLiveClientFailoverServerIntegrationTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/quickstart/SentinelLiveClientFailoverServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2377 | 36 | 错误 | `existingClientInstancesReconnectToPromotedMasterAfterActualContainerOutage() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/stream/quickstart/RedisStreamCapabilityTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/stream/quickstart/RedisStreamCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2378 | 41 | 错误 | `redisProperties(DynamicPropertyRegistry registry) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2379 | 70 | 错误 | `groupBindingMustBeIdempotentOnExistingStream() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/stream/quickstart/RedisStreamRecoveryServerIntegrationTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/stream/quickstart/RedisStreamRecoveryServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2382 | 47 | 错误 | `connect() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2383 | 57 | 错误 | `disconnect() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2384 | 64 | 错误 | `abandonedPendingRecordIsClaimedAndAckedOnlyAfterSuccessfulCallback() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2385 | 88 | 错误 | `callbackFailureRetainsPendingWithoutFalseAcknowledgment() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2386 | 129 | 错误 | `exhaustedDeliveryIsStoredInDlqBeforeSourceAck() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2387 | 156 | 错误 | `operatorCanInspectAndReplayDeadLetterWithoutLosingOriginalFields() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2388 | 211 | 错误 | `preparePending(String stream, String group) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2389 | 226 | 错误 | `recovery(String stream, String group, int maxAttempts, MessageConsumer consumer) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/tool/quickstart/RedisToolCapabilityTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/tool/quickstart/RedisToolCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2390 | 98 | 错误 | `redisProperties(DynamicPropertyRegistry registry) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2391 | 106 | 错误 | `clean() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2392 | 113 | 错误 | `sessionStringShouldSaveGetAndDelete() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2393 | 124 | 错误 | `ttlWriteShouldBeAtomicAndExpire() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2394 | 135 | 错误 | `collectionScansShouldUseActualKeysAndEnforceLimits() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2395 | 175 | 错误 | `missingKeyShouldNotReportSuccessfulTtlUpdate() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2396 | 184 | 错误 | `scanShouldFindKeysAndDeletePatternWithoutTouchingOtherKeys() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2397 | 207 | 错误 | `profileHashShouldWriteReadAndFieldDelete() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2398 | 219 | 错误 | `tagSetShouldAddListAndRemove() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/tool/quickstart/RedisToolDemoLifecycleTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/tool/quickstart/RedisToolDemoLifecycleTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2401 | 31 | 错误 | `preCleanupFailureMustStopBusiness() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2402 | 46 | 错误 | `cleanupMustNotMaskBusinessFailure() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2403 | 64 | 错误 | `contextMustUseDefinitionsAndRejectPatternsAsDataKeys() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2404 | 81 | 错误 | `runner(RedisToolDemoContext context, RedisToolDemoProperties properties, RedisToolOperationsExample operations, SessionStringExample sessions) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/tool/quickstart/RedisToolScenarioAssertions.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/tool/quickstart/RedisToolScenarioAssertions.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2405 | 34 | 错误 | `verify(RedisDao delegate, RedisConnectionFactory factory) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/tool/quickstart/RedisToolServerIntegrationTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/tool/quickstart/RedisToolServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2407 | 64 | 错误 | `toolStarterShouldWorkWithoutLegacyClientBeans() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/tool/quickstart/RedisToolTopologyServerIntegrationTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/tool/quickstart/RedisToolTopologyServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2409 | 62 | 错误 | `scansAndDeletesAcrossHashSlotsWithoutAffectingUnrelatedKeys() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/main/java/com/peach/redis/stream/RedisStreamHandler.java](peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/main/java/com/peach/redis/stream/RedisStreamHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2411 | 33 | 错误 | `hasKey(String key) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2412 | 70 | 错误 | `isGroupAlreadyExists(Throwable failure) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/main/java/com/peach/redis/stream/RedisStreamLinstener.java](peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/main/java/com/peach/redis/stream/RedisStreamLinstener.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2414 | 25 | 复核 | `RedisStreamLinstener(MessageConsumer messageConsumer) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（保留广播模式和历史调用方使用的构造入口） |

### [peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/main/java/com/peach/redis/stream/RedisStreamPendingRecovery.java](peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/main/java/com/peach/redis/stream/RedisStreamPendingRecovery.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2418 | 57 | 错误 | `RedisStreamPendingRecovery(StringRedisTemplate redis, RedisStreamProperties streamProperties, RedisStreamRecoveryProperties recoveryProperties, MessageConsumer messageConsumer) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2419 | 106 | 错误 | `recoverSafely() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2420 | 172 | 错误 | `minIdleForAttempt(long deliveries) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2421 | 354 | 错误 | `deadLetterStream() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2422 | 366 | 错误 | `sendDeadLetter(StreamOperations<String, Object, Object> ops, MapRecord<String, Object, Object> record, PendingMessage pending) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2423 | 397 | 错误 | `acknowledge(StreamOperations<String, Object, Object> ops, String stream, String group, RecordId id) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/test/java/com/peach/redis/stream/RedisStreamLinstenerTest.java](peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/test/java/com/peach/redis/stream/RedisStreamLinstenerTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2432 | 23 | 错误 | `successfulConsumerShouldAcknowledgeRecord() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2433 | 40 | 错误 | `failedConsumerMustNotAcknowledgeRecord() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/test/java/com/peach/redis/stream/RedisStreamPendingRecoveryTest.java](peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/test/java/com/peach/redis/stream/RedisStreamPendingRecoveryTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2435 | 38 | 错误 | `recoveryProperties() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2436 | 48 | 错误 | `successfulReclaimShouldProcessThenAcknowledge() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2437 | 76 | 错误 | `failedReclaimShouldLeaveMessagePending() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2438 | 102 | 错误 | `exhaustedAttemptsShouldPersistToDlqBeforeAcknowledge() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2439 | 130 | 错误 | `failedDlqWriteMustNotAcknowledgeSource() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2440 | 154 | 错误 | `invalidRecoveryConfigurationShouldFailFast() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2441 | 163 | 错误 | `streamProperties() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/main/java/com/peach/redis/tool/RedisDaoImpl.java](peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/main/java/com/peach/redis/tool/RedisDaoImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2446 | 64 | 复核 | `RedisDaoImpl(RedisTemplate<?, ?> redisTemplate) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认扫描预算和 standalone 模式创建 DAO，不接管模板生命周期） |
| PC-2447 | 68 | 错误 | `RedisDaoImpl(RedisTemplate<?, ?> redisTemplate, RedisToolProperties properties, String mode) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2448 | 87 | 复核 | `toObjectTemplate(RedisTemplate<?, ?> redisTemplate) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（将统一 RedisTemplate 适配到历史 RedisDao 的 Object key va） |

### [peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/main/java/com/peach/redis/tool/RedisTextDao.java](peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/main/java/com/peach/redis/tool/RedisTextDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2455 | 42 | 复核 | `delete(String key) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（删除单个精确键） |
| PC-2456 | 47 | 复核 | `putHashField(String key, String field, String value) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（仅更新指定字段，保留其他字段及原有过期时间） |
| PC-2457 | 52 | 复核 | `putHashFieldIfPresent(String key, String field, String value) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（原子检查哈希是否存在并更新字段，不重建已失效的缓存） |
| PC-2458 | 58 | 复核 | `hashField(String key, String field) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（读取单个文本字段，不存在时返回 null） |
| PC-2459 | 63 | 复核 | `replaceSet(String key, Set<String> members) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（单键原子替换有限规模的集合，空集合删除键，非空集合不继承旧过期时间） |
| PC-2460 | 78 | 错误 | `replace(RedisScript<Long> script, String key, String[] arguments) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2461 | 89 | 复核 | `get(String key) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（精确读取文本，键不存在时返回 null，不能将连接异常当成未命中） |
| PC-2462 | 94 | 复核 | `publish(String channel, String message) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（发布原始文本，订阅者数量不代表业务处理完成） |
| PC-2463 | 99 | 复核 | `execute(RedisScript<T> script, List<String> keys, String... arguments) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用统一的字符串序列化器执行应用定义的脚本，多键操作须满足集群同槽要求） |

### [peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/test/java/com/peach/redis/common/tool/RedisDaoFailureSemanticsTest.java](peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/test/java/com/peach/redis/common/tool/RedisDaoFailureSemanticsTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2468 | 31 | 错误 | `shouldRejectMissingReadAndWriteConfirmation() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2469 | 48 | 错误 | `shouldPropagateConnectionFailureFromWritesAndPubSub() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2470 | 65 | 错误 | `shouldRejectUnconfirmedListRemovalAndCounterUpdates() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2471 | 87 | 错误 | `shouldRejectUnconfirmedPublishButAllowZeroSubscribers() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/test/java/com/peach/redis/tool/RedisToolAutoConfigurationTest.java](peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/test/java/com/peach/redis/tool/RedisToolAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2472 | 29 | 错误 | `shouldBindExistingScanPropertiesAndBackOff() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2473 | 50 | 错误 | `conditionalWritesMustRejectInvalidTtlAndUnknownResult() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/autoconfigure/BloomFilterAutoConfiguration.java](peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/autoconfigure/BloomFilterAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2474 | 45 | 错误 | `bloomFilterService(RedissonClient redissonClient, BloomFilterProperties properties) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/autoconfigure/BloomFilterProperties.java](peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/autoconfigure/BloomFilterProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2475 | 131 | 错误 | `setLocalCacheMaximumSize(int localCacheMaximumSize) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/core/BloomStatus.java](peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/core/BloomStatus.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2503 | 82 | 错误 | `toSimpleString() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2504 | 92 | 错误 | `toDetailedString() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/core/SegmentedBloomFilterService.java](peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/core/SegmentedBloomFilterService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2505 | 46 | 错误 | `SegmentedBloomFilterService(RedissonClient redisson, BloomFilterProperties props, CodecProvider codecProvider, KeyNamingStrategy keyNaming, BloomScalePolicy scalePolicy) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2506 | 212 | 错误 | `incrementCount(String ns, String segmentName, long delta) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-bloomfilter-starter/src/test/java/com/peach/bootregression/BloomFilterStarterTest.java](peach-middleware/peach-redission/peach-redission-bloomfilter-starter/src/test/java/com/peach/bootregression/BloomFilterStarterTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2543 | 29 | 错误 | `clientCanHaveApplicationDefinedName() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2544 | 40 | 错误 | `userBloomServiceTakesPrecedence() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2545 | 51 | 错误 | `disabledBloomAndClientCreateNoRuntime() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redission-common/src/main/java/com/peach/redission/common/AbstractLockInfoHandle.java](peach-middleware/peach-redission/peach-redission-common/src/main/java/com/peach/redission/common/AbstractLockInfoHandle.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2546 | 33 | 错误 | `getRealKey(JoinPoint joinPoint,String[] keys) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2547 | 44 | 错误 | `getContent(Object[] objects,String content) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-common/src/main/java/com/peach/redission/common/LocalCacheLock.java](peach-middleware/peach-redission/peach-redission-common/src/main/java/com/peach/redission/common/LocalCacheLock.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2551 | 27 | 复核 | `localLockCacheInit() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（保留旧初始化入口；条带在实例创建时初始化） |
| PC-2552 | 38 | 复核 | `getLock(String lockKey, boolean fair) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取具有稳定身份的本地互斥锁） |

### [peach-middleware/peach-redission/peach-redission-common/src/main/java/com/peach/redission/common/LockInfoHandleFactory.java](peach-middleware/peach-redission/peach-redission-common/src/main/java/com/peach/redission/common/LockInfoHandleFactory.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2554 | 22 | 复核 | `getLockHandle(String lockInfoType) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取锁信息处理类） |

### [peach-middleware/peach-redission/peach-redission-common/src/main/java/com/peach/redission/common/RedissionDataHandle.java](peach-middleware/peach-redission/peach-redission-common/src/main/java/com/peach/redission/common/RedissionDataHandle.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2555 | 40 | 复核 | `RedissionDataHandle(RedissonClient redissonClient) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（构造 RedissionDataHandle） |
| PC-2556 | 50 | 复核 | `set(String key, Object value) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（设置 key 对应的值，不设置过期时间（永久有效，除非被显式删除）） |
| PC-2557 | 65 | 复核 | `get(String key) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取 key 对应的值，并统一转换为 String 返回） |
| PC-2558 | 76 | 复核 | `delete(String key) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（删除指定 key） |
| PC-2559 | 86 | 复核 | `exists(String key) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（判断指定 key 是否存在） |
| PC-2560 | 99 | 复核 | `expire(String key, long time) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（为已存在的 key 设置过期时间，单位固定为秒） |
| PC-2561 | 114 | 复核 | `set(String key, Object value, long time, TimeUnit timeUnit) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（设置 key 对应的值，并同时指定过期时间） |
| PC-2562 | 134 | 复核 | `getDuration(long timeToLive, TimeUnit timeUnit) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（将「时间数值 + 时间单位」转换为 {@link Duration}） |

### [peach-middleware/peach-redission/peach-redission-common/src/main/java/com/peach/redission/common/SpelParse.java](peach-middleware/peach-redission/peach-redission-common/src/main/java/com/peach/redission/common/SpelParse.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2563 | 25 | 错误 | `create() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-common/src/test/java/com/peach/redission/common/RedissionDataHandleTest.java](peach-middleware/peach-redission/peach-redission-common/src/test/java/com/peach/redission/common/RedissionDataHandleTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2566 | 18 | 错误 | `conversionPreservesSubsecondPrecision() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redission-delayqueue-autoconfigure/src/main/java/com/peach/redission/delayqueue/autoconfigure/DelayQueueAutoConfiguration.java](peach-middleware/peach-redission/peach-redission-delayqueue-autoconfigure/src/main/java/com/peach/redission/delayqueue/autoconfigure/DelayQueueAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2568 | 34 | 错误 | `redisDelayQueue(RedissonClient redissonClient, DelayQueueProperties properties, VirtualExecutorRegistry workerRegistry) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-delayqueue-autoconfigure/src/main/java/com/peach/redission/delayqueue/core/RedisDelayQueue.java](peach-middleware/peach-redission/peach-redission-delayqueue-autoconfigure/src/main/java/com/peach/redission/delayqueue/core/RedisDelayQueue.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2584 | 109 | 复核 | `RedisDelayQueue(RedissonClient redisson, DelayQueueProperties properties) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（保留同步管理 API 的现有构造器；自动消费必须注入受管虚拟线程组） |
| PC-2585 | 175 | 复核 | `claim(String topic) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（原子认领：Redis 时间判定到期，移动 scheduled -&gt; processing，） |
| PC-2586 | 243 | 错误 | `renewLease(String topic, String id, long fencingToken) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2587 | 269 | 错误 | `deadLetterPayload(String topic, String id) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2588 | 277 | 错误 | `status(String topic) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2589 | 319 | 错误 | `inspectLegacyOnce(String topic) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2590 | 376 | 错误 | `stop(String topic) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2591 | 482 | 错误 | `validateTask(String topic, ConsumerTask task) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2592 | 493 | 错误 | `pollSafely(String topic, ConsumerTask task) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2593 | 503 | 错误 | `renewSafely() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2594 | 518 | 错误 | `backoffMillis(long attempt) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2595 | 526 | 错误 | `keys(String topic, String... suffixes) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2596 | 538 | 错误 | `validateTopic(String topic) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2597 | 544 | 错误 | `validateId(String id) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2598 | 550 | 错误 | `positiveOrZero(Duration duration, String name) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2599 | 557 | 错误 | `ensureOpen() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2600 | 563 | 错误 | `evaluateLong(String name, List<Object> keys, Object... args) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2601 | 572 | 错误 | `evaluateList(String name, List<Object> keys, Object... args) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2602 | 578 | 错误 | `stringifyArgs(Object[] args) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2603 | 590 | 错误 | `script(String resource) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-distributedlock-autoconfigure/src/main/java/com/peach/redission/distrbutedlock/aspect/DistrbutedLockAspect.java](peach-middleware/peach-redission/peach-redission-distributedlock-autoconfigure/src/main/java/com/peach/redission/distrbutedlock/aspect/DistrbutedLockAspect.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2610 | 236 | 错误 | `findCompatibleMethod(Class<?> clazz, String methodName, Class<?>[] parameterTypes) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2611 | 253 | 错误 | `isParameterCompatible(Class<?>[] methodParameterTypes, Class<?>[] parameterTypes) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-distributedlock-autoconfigure/src/main/java/com/peach/redission/distrbutedlock/manage/DistrbutedLockerFactory.java](peach-middleware/peach-redission/peach-redission-distributedlock-autoconfigure/src/main/java/com/peach/redission/distrbutedlock/manage/DistrbutedLockerFactory.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2614 | 24 | 错误 | `getDistrbutedLocker(LockType lockType) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-distributedlock-autoconfigure/src/main/java/com/peach/redission/distrbutedlock/manage/DistrbutedLockerManager.java](peach-middleware/peach-redission/peach-redission-distributedlock-autoconfigure/src/main/java/com/peach/redission/distrbutedlock/manage/DistrbutedLockerManager.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2615 | 29 | 错误 | `DistrbutedLockerManager(RedissonClient redissonClient) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-distributedlock-autoconfigure/src/main/java/com/peach/redission/distrbutedlock/support/DistributedLockTemplate.java](peach-middleware/peach-redission/peach-redission-distributedlock-autoconfigure/src/main/java/com/peach/redission/distrbutedlock/support/DistributedLockTemplate.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2617 | 35 | 复核 | `run(String businessName, String resourceKey, Runnable action) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（在默认可重入锁保护下执行无返回值任务） |
| PC-2618 | 47 | 复核 | `run(String businessName, String resourceKey, LockType lockType, Runnable action) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（在指定锁类型保护下执行无返回值任务） |
| PC-2619 | 60 | 复核 | `call(String businessName, String resourceKey, Supplier<T> supplier) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（在默认可重入锁保护下执行有返回值任务） |
| PC-2620 | 74 | 复核 | `call(String businessName, String resourceKey, LockType lockType, Supplier<T> supplier) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（在指定锁类型保护下执行有返回值任务） |

### [peach-middleware/peach-redission/peach-redission-distributedlock-starter/src/test/java/com/peach/bootregression/DistributedLockStarterTest.java](peach-middleware/peach-redission/peach-redission-distributedlock-starter/src/test/java/com/peach/bootregression/DistributedLockStarterTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2622 | 37 | 错误 | `lockStarterDoesNotRequireJedisOrSpringDataRedis() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2623 | 44 | 错误 | `explicitComponentScanReproducesMissingTemplateDespiteClientBeingPresent() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2624 | 56 | 错误 | `bootScanCreatesCompleteLockChainAndClosesItsClient() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2625 | 74 | 错误 | `userClientAndTemplateTakePrecedence() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2626 | 89 | 错误 | `disablingDefaultClientStillAllowsUserClient() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2627 | 97 | 错误 | `disablingClientWithoutReplacementFailsInsteadOfSilentlyRemovingLockProtection() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/bloomfilter/quickstart/example/SkuBatchExample.java](peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/bloomfilter/quickstart/example/SkuBatchExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2629 | 38 | 复核 | `addAll(Collection<String> skus) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（批量写入 SKU） |
| PC-2630 | 55 | 复核 | `clear() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（清理本样例命名空间，供测试隔离） |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/bloomfilter/quickstart/example/SkuMembershipExample.java](peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/bloomfilter/quickstart/example/SkuMembershipExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2632 | 56 | 复核 | `clear() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（清理本样例命名空间，供测试隔离） |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/bloomfilter/quickstart/example/SkuStatusClearExample.java](peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/bloomfilter/quickstart/example/SkuStatusClearExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2634 | 56 | 复核 | `mightContain(String sku) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（判断 SKU 是否可能仍存在（用于验证 clear 之后）） |
| PC-2635 | 63 | 复核 | `clear() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（清理命名空间下的所有段与计数） |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/bloomfilter/quickstart/runner/BloomFilterDemoRunner.java](peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/bloomfilter/quickstart/runner/BloomFilterDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2638 | 41 | 错误 | `runMembershipDemo() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2639 | 51 | 错误 | `runBatchDemo() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2640 | 62 | 错误 | `runStatusClearDemo() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/delayqueue/quickstart/consumer/OrderTimeoutConsumerTask.java](peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/delayqueue/quickstart/consumer/OrderTimeoutConsumerTask.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2641 | 59 | 错误 | `resetForExpect(int expected, String contentContains) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/distributedlock/quickstart/example/InventoryAnnotationLockExample.java](peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/distributedlock/quickstart/example/InventoryAnnotationLockExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2643 | 25 | 错误 | `deduct(String sku, int amount) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/distributedlock/quickstart/example/InventoryTemplateLockExample.java](peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/distributedlock/quickstart/example/InventoryTemplateLockExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2644 | 111 | 错误 | `isLockAcquisitionFailure(Throwable ex) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/distributedlock/quickstart/store/InventoryStockStore.java](peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/distributedlock/quickstart/store/InventoryStockStore.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2646 | 29 | 错误 | `deduct(String sku, int amount) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/repeat/quickstart/example/OrderSubmitRepeatExample.java](peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/repeat/quickstart/example/OrderSubmitRepeatExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2647 | 26 | 复核 | `submitOrder(String requestId) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（提交订单；相同 requestId 在窗口期内仅允许成功一次） |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/repeat/quickstart/runner/RepeatDemoRunner.java](peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/repeat/quickstart/runner/RepeatDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2648 | 33 | 错误 | `runSameKeyRejected() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2649 | 52 | 错误 | `runDifferentKeysIndependent() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/bloomfilter/quickstart/BloomFilterCapabilityTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/bloomfilter/quickstart/BloomFilterCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2652 | 46 | 错误 | `redisProperties(DynamicPropertyRegistry registry) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2653 | 75 | 错误 | `clean() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2654 | 82 | 错误 | `membershipShouldDetectPresentAndAbsentSku() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2655 | 91 | 错误 | `batchShouldRequireEveryValueToBePresent() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2656 | 101 | 错误 | `statusShouldReportSegmentsAndClearShouldRemoveValues() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2657 | 115 | 错误 | `anotherServiceShouldSeeNewSegmentsAndIndependentCounters() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2658 | 151 | 错误 | `legacySharedCountMustNotBeReusedForNewSegments() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/bloomfilter/quickstart/BloomLocalHandleCacheTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/bloomfilter/quickstart/BloomLocalHandleCacheTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2660 | 37 | 错误 | `shouldEvictOldHandlesWhenLocalCacheIsFull() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2661 | 60 | 错误 | `shouldRejectNonPositiveCapacity() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/bloomfilter/quickstart/BloomSpiCapabilityTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/bloomfilter/quickstart/BloomSpiCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2663 | 26 | 错误 | `shouldDiscoverAllCustomProviders() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2664 | 36 | 错误 | `shouldKeepBusinessNamespacesDistinct() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/bloomfilter/quickstart/BloomTwoClientServerIntegrationTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/bloomfilter/quickstart/BloomTwoClientServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2666 | 31 | 错误 | `secondClientSeesNewSegmentsAndIndependentCounters() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2667 | 74 | 错误 | `client() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueCapabilityTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2668 | 36 | 错误 | `redisProperties(DynamicPropertyRegistry registry) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2669 | 59 | 错误 | `shouldSendAndConsumeMultipleMessages() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueCrashWorker.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueCrashWorker.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2672 | 29 | 错误 | `main(String[] args) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueLifecycleLockTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueLifecycleLockTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2674 | 32 | 错误 | `closeMustNotWaitForRedisPreflightMonitor() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueReliabilityTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueReliabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2676 | 43 | 错误 | `setUp() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2677 | 58 | 错误 | `tearDown() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2678 | 68 | 错误 | `shouldEnqueueOnceAndRejectStaleAcknowledgment() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2679 | 85 | 错误 | `shouldMoveToDlqAndReplayStableId() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2680 | 107 | 错误 | `reclaimShouldInvalidatePreviousFencingToken() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueServerIntegrationTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/delayqueue/quickstart/DelayQueueServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2683 | 56 | 错误 | `setUp() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2684 | 72 | 错误 | `tearDown() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2685 | 82 | 错误 | `atomicallyEnqueuesOnceAndOnlyCurrentOwnerCanAcknowledge() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2686 | 97 | 错误 | `retriesThenDeadLettersAndReplaysUsingStableId() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2687 | 116 | 错误 | `reclaimRejectsTheStaleWorkerFencingToken() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2688 | 132 | 错误 | `pollingExecutesBusinessCallbackThenAcknowledges() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2689 | 156 | 错误 | `independentWorkerCanReclaimAfterOwnerStopsWithoutAcknowledging() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2690 | 189 | 错误 | `twoIndependentWorkersProcessBoundedBatchWithoutLostOrDuplicateCompletions() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2691 | 242 | 错误 | `forciblyKilledIndependentJvmLeavesMessageReclaimableByAnotherWorker() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2692 | 324 | 错误 | `scheduledDispatcherRunsCallbacksConcurrentlyWithoutOverclaiming() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2693 | 422 | 错误 | `integrationProperties() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/distributedlock/quickstart/DistributedLockCapabilityTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/distributedlock/quickstart/DistributedLockCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2694 | 38 | 错误 | `redisProperties(DynamicPropertyRegistry registry) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2695 | 66 | 错误 | `independentStarterShouldNotRequireJedisOrRedisTemplate() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2696 | 73 | 错误 | `annotationShouldProtectDeduct() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2697 | 80 | 错误 | `templateShouldProtectDeduct() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2698 | 87 | 错误 | `templateShouldSerializeConcurrentCompete() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/distributedlock/quickstart/DistributedLockContractTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/distributedlock/quickstart/DistributedLockContractTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2702 | 49 | 错误 | `classAnnotationAppliesAndMethodAnnotationOverrides() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2703 | 70 | 错误 | `writeGetLockDoesNotAcquireAndInterruptedTryLockPreservesFlag() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2704 | 84 | 错误 | `pointcut(Method method) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/distributedlock/quickstart/DistributedLockerIsolationTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/distributedlock/quickstart/DistributedLockerIsolationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2706 | 22 | 错误 | `shouldKeepEachManagerBoundToItsOwnClient() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/repeat/quickstart/RepeatCapabilityTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redission/repeat/quickstart/RepeatCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2707 | 35 | 错误 | `redisProperties(DynamicPropertyRegistry registry) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2708 | 50 | 错误 | `sameKeyShouldRejectSecondSubmit() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2709 | 59 | 错误 | `differentKeysShouldNotInterfere() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redisson/quickstart/RedissonOnlyCapabilityTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redisson/quickstart/RedissonOnlyCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2712 | 33 | 错误 | `redisConfig(DynamicPropertyRegistry registry) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2713 | 52 | 错误 | `redissonOnlyStarterShouldNotCreateSpringDataRedisOrJedisBeans() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redisson/quickstart/RedissonOnlyServerIntegrationTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redisson/quickstart/RedissonOnlyServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2716 | 42 | 错误 | `redissonOnlyStarterShouldPersistWithoutCreatingRedisTemplate() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redisson/quickstart/RedissonTopologyServerIntegrationTest.java](peach-middleware/peach-redission/peach-redission-quickstart/src/test/java/com/peach/redisson/quickstart/RedissonTopologyServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2718 | 47 | 错误 | `redissonOnlyStarterPersistsOnConfiguredTopology() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redission-repeat-autoconfigure/src/main/java/com/peach/redission/repeat/aspect/RepeatExecuteLimitAspect.java](peach-middleware/peach-redission/peach-redission-repeat-autoconfigure/src/main/java/com/peach/redission/repeat/aspect/RepeatExecuteLimitAspect.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2720 | 44 | 错误 | `RepeatExecuteLimitAspect(LockInfoHandleFactory lockInfoHandleFactory, RedissionDataHandle redissionDataHandle, LocalCacheLock localCacheLock, DistrbutedLockerFactory distrbutedLockerFactory) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redission-repeat-autoconfigure/src/test/java/com/peach/redission/repeat/aspect/RepeatExecuteLimitAspectTest.java](peach-middleware/peach-redission/peach-redission-repeat-autoconfigure/src/test/java/com/peach/redission/repeat/aspect/RepeatExecuteLimitAspectTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2726 | 36 | 错误 | `markerPersistenceFailureAfterBusinessSuccessMustBeVisible() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2727 | 77 | 错误 | `resolvesClassLevelAndPrefersMethodLevelWithoutDoubleExecution() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2728 | 103 | 错误 | `pointcut(Method method) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-redission/peach-redisson-autoconfigure/src/main/java/com/peach/redisson/autoconfigure/PeachRedissonAutoConfiguration.java](peach-middleware/peach-redission/peach-redisson-autoconfigure/src/main/java/com/peach/redisson/autoconfigure/PeachRedissonAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2730 | 37 | 错误 | `redissonClient(PeachRedissonProperties props) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2731 | 77 | 错误 | `normalizedAddress(String scheme, String hostPort) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2732 | 94 | 错误 | `configureStandalone(Config config, PeachRedissonProperties props, PeachRedissonProperties.RedissonOptions p, String[] addresses) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2733 | 120 | 错误 | `configureSentinel(Config config, PeachRedissonProperties props, PeachRedissonProperties.RedissonOptions p, String[] addresses) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2734 | 151 | 错误 | `configureCluster(Config config, PeachRedissonProperties props, PeachRedissonProperties.RedissonOptions p, String[] addresses) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-redission/peach-redisson-autoconfigure/src/test/java/com/peach/redisson/autoconfigure/PeachRedissonAutoConfigurationTest.java](peach-middleware/peach-redission/peach-redisson-autoconfigure/src/test/java/com/peach/redisson/autoconfigure/PeachRedissonAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2741 | 26 | 错误 | `userSuppliedRedissonClientTakesPrecedence() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2742 | 38 | 错误 | `disablingRedissonMustNotCreateClient() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2743 | 47 | 错误 | `sentinelAuthIsSeparateFromDataNodeAuth() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2744 | 65 | 错误 | `redissonClusterRejectsNonzeroDatabaseBeforeClientConnect() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/autoconfigure/PeachRocketAutoConfigure.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/autoconfigure/PeachRocketAutoConfigure.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2762 | 138 | 错误 | `mqMessageCodec(ObjectMapper objectMapper, ObjectProvider<MqPayloadEncryptor> encryptorProvider, ObjectProvider<MqEncryptionPolicy> encryptionPolicyProvider, PeachRocketProperties properties) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2763 | 207 | 错误 | `mqConsumerInvoker(MqMessageCodec codec, MqIdempotentStore idempotentStore, MqIdempotentKeyResolver idempotentKeyResolver, MqErrorHandler errorHandler, MqExceptionClassifier exceptionClassifier, PeachRocketProperties properties, ObjectProvider<MqTraceContextPropagator> traceContextPropagatorProvider, ObjectProvider<MqFailureRecorder> failureRecorderProvider, ObjectProvider<MqMetrics> metricsProvider, MqLeaseRenewer leaseRenewer) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2764 | 260 | 错误 | `mqPublisher(RocketMQTemplate rocketMQTemplate, MqMessageCodec codec, MqRouteResolver routeResolver, DefaultMqHeaderResolver headerResolver, PeachRocketProperties properties, ObjectProvider<RocketMqTransactionMessageProducer> transactionProducerProvider, ObjectProvider<MqMetrics> metricsProvider) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/autoconfigure/PeachRocketOutboxAutoConfigure.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/autoconfigure/PeachRocketOutboxAutoConfigure.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2766 | 48 | 错误 | `mqOutboxStore(PeachRocketProperties properties) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2767 | 81 | 错误 | `mqOutboxDispatcher(MqOutboxStore outboxStore, RocketMQTemplate rocketMQTemplate, PeachRocketProperties properties, ApplicationContext applicationContext, ObjectProvider<MqMetrics> metricsProvider) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/autoconfigure/PeachRocketProperties.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/autoconfigure/PeachRocketProperties.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2770 | 156 | 错误 | `requireText(String value, String propertyName) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/codec/JacksonMqMessageCodec.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/codec/JacksonMqMessageCodec.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2772 | 29 | 复核 | `JacksonMqMessageCodec(ObjectMapper objectMapper) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用默认 RocketMQ 配置构造编解码器） |
| PC-2773 | 39 | 复核 | `JacksonMqMessageCodec(ObjectMapper objectMapper, PeachRocketProperties properties) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（使用业务限制配置构造编解码器） |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/codec/MqCodecSupport.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/codec/MqCodecSupport.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2774 | 19 | 错误 | `mapper(ObjectMapper source, PeachRocketProperties properties) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2775 | 28 | 错误 | `body(byte[] body, PeachRocketProperties properties) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2776 | 34 | 错误 | `envelope(MqMessageEnvelope<?> envelope, byte[] body, PeachRocketProperties properties) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2777 | 47 | 错误 | `text(String value, int length, boolean required) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/codec/SecureJacksonMqMessageCodec.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/codec/SecureJacksonMqMessageCodec.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2780 | 32 | 错误 | `SecureJacksonMqMessageCodec(ObjectMapper objectMapper, MqPayloadEncryptor encryptor, MqEncryptionPolicy encryptionPolicy, PeachRocketProperties properties) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/consumer/DynamicRocketMqConsumerRegistrar.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/consumer/DynamicRocketMqConsumerRegistrar.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2782 | 264 | 错误 | `createConsumer(String beanName, MqConsumer annotation, String topic, String consumerGroup, String tagExpression) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2783 | 285 | 错误 | `registerMessageListener(DefaultMQPushConsumer consumer, String beanName, String consumerGroup, MqMessageHandler handler, MqConsumer annotation) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2784 | 297 | 错误 | `consumeOrderly(String beanName, String consumerGroup, MqMessageHandler handler, MqConsumer annotation, List<MessageExt> messages) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2785 | 310 | 错误 | `consumeConcurrently(String beanName, String consumerGroup, MqMessageHandler handler, MqConsumer annotation, List<MessageExt> messages) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2786 | 323 | 错误 | `dispatchMessages(String beanName, String consumerGroup, MqMessageHandler handler, MqConsumer annotation, List<MessageExt> messages) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/consumer/MqConsumerAdmission.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/consumer/MqConsumerAdmission.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2788 | 28 | 错误 | `MqConsumerAdmission(int maxInflight, Duration acquireTimeout) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2789 | 135 | 错误 | `active() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/consumer/MqConsumerInvoker.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/consumer/MqConsumerInvoker.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2791 | 69 | 复核 | `MqConsumerInvoker(MqMessageCodec codec, MqIdempotentStore idempotentStore, MqIdempotentKeyResolver idempotentKeyResolver, MqErrorHandler errorHandler, MqExceptionClassifier exceptionClassifier, PeachRocketProperties properties, MqTraceContextPropagator traceContextPropagator) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建使用空链路传播器的 MQ 消费调用器） |
| PC-2792 | 89 | 复核 | `MqConsumerInvoker(MqMessageCodec codec, MqIdempotentStore idempotentStore, MqIdempotentKeyResolver idempotentKeyResolver, MqErrorHandler errorHandler, MqExceptionClassifier exceptionClassifier, PeachRocketProperties properties, MqTraceContextPropagator traceContextPropagator, MqFailureRecorder failureRecorder) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建支持持久化失败回执的消费调用器） |
| PC-2793 | 102 | 复核 | `MqConsumerInvoker(MqMessageCodec codec, MqIdempotentStore idempotentStore, MqIdempotentKeyResolver idempotentKeyResolver, MqErrorHandler errorHandler, MqExceptionClassifier exceptionClassifier, PeachRocketProperties properties, MqTraceContextPropagator traceContextPropagator, MqFailureRecorder failureRecorder, MqMetrics metrics) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建带可选指标采集的消费调用器） |
| PC-2794 | 111 | 错误 | `MqConsumerInvoker(MqMessageCodec codec, MqIdempotentStore idempotentStore, MqIdempotentKeyResolver idempotentKeyResolver, MqErrorHandler errorHandler, MqExceptionClassifier exceptionClassifier, PeachRocketProperties properties, MqTraceContextPropagator traceContextPropagator, MqFailureRecorder failureRecorder, MqMetrics metrics, MqLeaseRenewer leaseRenewer) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2795 | 146 | 错误 | `invokeInternal(MqMessageHandler handler, String handlerName, byte[] body, MqConsumer consumer, String messageId, int reconsumeTimes, String brokerTopic, String brokerTag, String brokerKey) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2796 | 298 | 错误 | `matchesTag(String expression, String tag) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/consumer/MqLeaseRenewer.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/consumer/MqLeaseRenewer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2797 | 33 | 错误 | `MqLeaseRenewer(MqIdempotentStore store, PeachRocketProperties properties) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2798 | 110 | 错误 | `close() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/context/DefaultMqHeaderResolver.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/context/DefaultMqHeaderResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2802 | 26 | 复核 | `DefaultMqHeaderResolver() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建不启用链路传播的消息头解析器） |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqDelay.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqDelay.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2808 | 22 | 复核 | `level(int rocketMqDelayLevel) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（按 RocketMQ delay level 创建延迟参数） |
| PC-2809 | 32 | 复核 | `duration(Duration duration) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（按延迟时长创建延迟参数） |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqMessageEnvelope.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqMessageEnvelope.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2815 | 48 | 错误 | `create(String messageId, String topic, String tag, String key, String producerApp, String payloadType, int version, Map<String, String> headers, T payload, LocalDateTime createdAt) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2816 | 65 | 错误 | `withEncryptedPayload(Object cipherPayload, String algorithm, String keyId) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2817 | 72 | 错误 | `withPayload(U newPayload) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqSendOptions.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqSendOptions.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2825 | 91 | 复核 | `setHeaders(Map<String, String> headers) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（替换消息头时执行防御性拷贝，禁止调用方随后修改本次发送快照） |
| PC-2826 | 138 | 错误 | `headers(Map<String, String> headers) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqSendResult.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/core/MqSendResult.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2831 | 31 | 复核 | `builder() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |
| PC-2832 | 40 | 复核 | `isSuccess() 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/exception/MqException.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/exception/MqException.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2846 | 19 | 复核 | `MqException(String message) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建 MQ 异常） |
| PC-2847 | 29 | 复核 | `MqException(String message, Throwable cause) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建 MQ 异常） |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/idempotent/DefaultMqIdempotentKeyResolver.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/idempotent/DefaultMqIdempotentKeyResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2849 | 28 | 错误 | `resolve(MqMessageEnvelope<?> envelope, MqConsumeContext context) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/idempotent/InMemoryMqIdempotentStore.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/idempotent/InMemoryMqIdempotentStore.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2853 | 109 | 错误 | `requireOwner(MqIdempotentContext context, MqIdempotentClaim claim) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2854 | 141 | 错误 | `cleanupExpired(Instant now) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/metrics/MqMetricsGuard.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/metrics/MqMetricsGuard.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2865 | 76 | 错误 | `warnOnce(RuntimeException ex) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/DefaultMqOutboxPublisher.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/DefaultMqOutboxPublisher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2867 | 63 | 错误 | `publishEvent(T payload, MqSendOptions options, boolean standalone) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/InMemoryMqOutboxStore.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/InMemoryMqOutboxStore.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2871 | 74 | 错误 | `saveStandalone(MqOutboxEvent event) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-2872 | 106 | 错误 | `claimPending(int batchSize) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-2873 | 150 | 错误 | `updateClaim(MqOutboxClaim claim, boolean sent) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2874 | 239 | 错误 | `ready(Entry entry, Instant now) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2875 | 250 | 错误 | `evictExpiredTerminal(Instant now) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/MqOutboxDispatcher.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/MqOutboxDispatcher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2884 | 55 | 复核 | `MqOutboxDispatcher(MqOutboxStore outboxStore, RocketMQTemplate rocketMQTemplate, PeachRocketProperties properties, ExecutorService parallelExecutor) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（可选复用已经由 peach-virtual-thread 管理的有界业务组执行器） |
| PC-2885 | 116 | 错误 | `requiresSerialDelivery(List<MqOutboxClaim> claims) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/producer/MqProducerAdmission.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/producer/MqProducerAdmission.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2898 | 78 | 复核 | `open() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（生命周期重启时重新开放，不创建新的 SDK 资源） |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/producer/MqProducerMessageGuard.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/producer/MqProducerMessageGuard.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2900 | 37 | 复核 | `validate(byte[] body, Map<String, String> headers, String businessKey, PeachRocketProperties.Producer limits) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（验证普通消息的序列化字节、Header 项数及 UTF-8 字节预算） |
| PC-2901 | 59 | 错误 | `validateInternal(byte[] body, Map<String, String> headers, String businessKey, String transactionKey, PeachRocketProperties.Producer limits) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/producer/RocketMqPublisher.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/producer/RocketMqPublisher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2904 | 107 | 错误 | `publishSync(T payload, MqSendOptions options) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2905 | 182 | 错误 | `sendOneWay(T payload, MqSendOptions options) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2906 | 232 | 错误 | `prepareOptions(MqSendOptions options) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2907 | 292 | 错误 | `toMqSendResult(SendResult result, MqRoute route) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2908 | 325 | 错误 | `AsyncSendCallback(RocketMqPublisher publisher, PeachRocketProperties properties, Object payload, MqRoute route, long start, long metricStarted, CompletableFuture<MqSendResult> future, MqProducerAdmission.Permit permit) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/route/AnnotationMqRouteResolver.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/route/AnnotationMqRouteResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2911 | 42 | 错误 | `resolve(Object payload, MqSendOptions options) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-2912 | 59 | 错误 | `resolveTopic(MqSendOptions options, MqEvent event) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2913 | 66 | 错误 | `resolveTag(MqSendOptions options, MqEvent event) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2914 | 73 | 错误 | `resolveKeyExpression(MqSendOptions options, MqEvent event) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2915 | 80 | 错误 | `resolveKey(Object payload, String keyExpression) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/AesGcmMqPayloadEncryptor.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/AesGcmMqPayloadEncryptor.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2919 | 66 | 错误 | `authenticate(Cipher cipher, MqEncryptionContext context) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/MqEnvelopeAuthentication.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/security/MqEnvelopeAuthentication.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2927 | 48 | 错误 | `field(DataOutputStream output, String value) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/topic/RocketMqTopicAdmin.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/topic/RocketMqTopicAdmin.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2932 | 61 | 错误 | `RocketMqTopicAdmin(RocketMQProperties rocketMQProperties, PeachRocketProperties properties, ApplicationContext applicationContext) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2933 | 81 | 错误 | `afterSingletonsInstantiated() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/transaction/RocketMqTransactionMessageProducer.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/transaction/RocketMqTransactionMessageProducer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2935 | 118 | 错误 | `RocketMqTransactionMessageProducer(RocketMQProperties rocketMQProperties, PeachRocketProperties properties, MqMessageCodec codec, MqRouteResolver routeResolver, DefaultMqHeaderResolver headerResolver, ObjectProvider<MqTransactionHandler<?>> transactionHandlers) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2936 | 241 | 错误 | `start() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-2937 | 288 | 复核 | `createProducer(String group) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建 SDK Producer；允许在无 Broker 测试中使用模拟实现验证启动故障恢复） |
| PC-2938 | 297 | 错误 | `stop() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-2939 | 334 | 错误 | `getPhase() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-2940 | 403 | 复核 | `resolveVersion(Object payload) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（解析消息版本号） |
| PC-2941 | 491 | 复核 | `handlerKey(String topic, String tag) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（构建处理器 Key） |
| PC-2942 | 495 | 错误 | `resolvePayloadType(MqTransactionHandler<?> handler) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2943 | 423 | 错误 | `toRocketState(MqLocalTransactionState state) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-2944 | 442 | 错误 | `executeLocalTransaction(Message message, Object arg) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-2945 | 468 | 错误 | `checkLocalTransaction(MessageExt message) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-2946 | 546 | 复核 | `execute(Object payload, String transactionKey) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（执行当前半消息关联的本地事务） |
| PC-2947 | 557 | 复核 | `check(Object payload, String transactionKey) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（Broker 回查期间查询业务事务的最终结果） |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/codec/JacksonMqMessageEnvelopeRecordTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/codec/JacksonMqMessageEnvelopeRecordTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2951 | 27 | 错误 | `setUp() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2952 | 34 | 错误 | `shouldRoundTripEnvelopeWithRecordPayload() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/codec/JacksonMqParameterizedPayloadTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/codec/JacksonMqParameterizedPayloadTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2955 | 24 | 错误 | `shouldPreserveNestedGenericPayloadTypes() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/codec/SecureJacksonMqGenericPayloadTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/codec/SecureJacksonMqGenericPayloadTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2958 | 26 | 错误 | `shouldDecryptHistoricalKeyIntoGenericPayloadAfterRotation() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/consumer/DynamicRocketMqConsumerRegistrarLifecycleTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/consumer/DynamicRocketMqConsumerRegistrarLifecycleTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2963 | 35 | 错误 | `shouldRollbackAlreadyStartedConsumersWhenLaterConsumerFails() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2964 | 50 | 错误 | `shouldCloseRemainingConsumersEvenWhenOneShutdownFails() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2965 | 67 | 错误 | `handlers() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2966 | 75 | 错误 | `shouldRejectInvalidThreadRangeBeforeCreatingConsumers() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2967 | 89 | 错误 | `context(Map<String, MqMessageHandler> handlers) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/consumer/MqConsumerAdmissionTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/consumer/MqConsumerAdmissionTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2969 | 21 | 错误 | `shouldLimitInflightAndReleaseAfterHandlerCompletion() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2970 | 36 | 错误 | `shouldRejectNewMessagesAfterStopWithoutDroppingActiveWork() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2971 | 53 | 错误 | `shouldNotAcceptInvalidCapacityOrNegativeWait() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/consumer/MqConsumerInvokerGenericPayloadTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/consumer/MqConsumerInvokerGenericPayloadTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2976 | 35 | 错误 | `shouldDecodeListPayloadFromInheritedHandler() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2977 | 58 | 错误 | `shouldRejectMissingTrustedBrokerRouteInProduction() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/consumer/MqLeaseRenewerTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/consumer/MqLeaseRenewerTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2978 | 28 | 错误 | `failedRenewalPreventsSuccessfulConfirmation() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/context/DefaultMqHeaderResolverTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/context/DefaultMqHeaderResolverTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2979 | 22 | 错误 | `shouldCopyBusinessHeadersAndInjectTraceContext() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/idempotent/InMemoryMqIdempotentFenceTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/idempotent/InMemoryMqIdempotentFenceTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2981 | 19 | 错误 | `shouldRejectStaleOwnerAfterExpiredClaimIsReplaced() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2982 | 39 | 错误 | `shouldRejectCapacityOverflowInsteadOfEvictingProcessingRecord() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/idempotent/InMemoryMqIdempotentStoreTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/idempotent/InMemoryMqIdempotentStoreTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2984 | 25 | 错误 | `shouldAllowOnlyOneConcurrentClaimOfSameKey() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/metrics/MqMetricsGuardTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/metrics/MqMetricsGuardTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2987 | 23 | 错误 | `shouldSuppressMetricsFailureWithoutChangingDeliveryOutcome() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2988 | 37 | 错误 | `shouldReuseNoopAndExistingGuard() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/outbox/InMemoryMqOutboxHardeningTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/outbox/InMemoryMqOutboxHardeningTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2990 | 32 | 错误 | `completedIdempotentRecordRejectsStaleOwner() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2991 | 45 | 错误 | `compositeIdempotentKeysCannotCollideOnDelimiter() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2992 | 56 | 错误 | `staleRenewalPreventsBrokerSend() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2993 | 74 | 错误 | `invalidOutboxOwnerCannotReplaceCurrentClaim() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/outbox/InMemoryMqOutboxLifecycleTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/outbox/InMemoryMqOutboxLifecycleTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2996 | 27 | 错误 | `shouldOnlyAllowOneConcurrentClaimAndFenceExpiredOwner() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2997 | 61 | 错误 | `shouldNeverEvictPendingAndMustBoundPayloads() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-2998 | 79 | 错误 | `event(String id) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/outbox/InMemoryMqOutboxStoreStateTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/outbox/InMemoryMqOutboxStoreStateTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3001 | 25 | 错误 | `completedEventCannotBeReopenedByItsOldClaim() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3002 | 37 | 错误 | `shouldStopAfterTwentyAttemptsAndAllowExplicitReplay() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3003 | 53 | 错误 | `event(String id) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/outbox/MqOutboxDispatcherTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/outbox/MqOutboxDispatcherTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3005 | 39 | 错误 | `shouldRetryNonOkResultWithoutMarkingSentAndContinue() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3006 | 61 | 错误 | `shouldPreserveConfirmedSendWhenStoreAckFails() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3007 | 86 | 错误 | `shouldSubmitNormalOutboxClaimsToManagedExecutor() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3008 | 109 | 错误 | `shouldReturnRejectedOutboxClaimForRetryWithoutSending() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3009 | 127 | 错误 | `shouldKeepShardingKeyMessagesOnSerialPath() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3010 | 154 | 错误 | `shouldSendOrderlyOutboxUsingShardingKeyAndKeepBusinessHeaders() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3011 | 178 | 错误 | `shouldSendDelayedOutboxUsingRocketMqDelayLevel() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3012 | 195 | 错误 | `withOptions(String id, MqSendOptions options) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3013 | 203 | 错误 | `claim(String id) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/producer/MqProducerAdmissionTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/producer/MqProducerAdmissionTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3015 | 20 | 错误 | `shouldNotOverReleaseWhenPermitClosedTwice() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3016 | 36 | 错误 | `shouldRejectInvalidCapacity() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/producer/MqProducerMessageGuardTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/producer/MqProducerMessageGuardTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3018 | 21 | 错误 | `rejectReservedOrSensitiveBusinessHeaders() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3019 | 37 | 错误 | `shouldCountBusinessKeyWhenNoHeadersWereSupplied() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3020 | 46 | 错误 | `transactionalSystemPropertyCountsTowardHeaderBudget() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3021 | 64 | 错误 | `shouldRejectOversizedEncodedPayload() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3022 | 75 | 错误 | `shouldCountBusinessKeyAndMultibyteHeaderValues() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3023 | 90 | 错误 | `shouldRejectBlankHeaderNamesAndNullValues() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/producer/RocketConfigurationRegressionTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/producer/RocketConfigurationRegressionTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3024 | 19 | 错误 | `runtimeKeyMustBeLiteral() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3025 | 31 | 错误 | `rejectSubMillisecondTimeoutAndUnboundedWait() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3026 | 43 | 错误 | `rejectLegacyUnauthenticatedEncryptionAlgorithm() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3027 | 50 | 错误 | `rejectUnsupportedEncryptionAlgorithm() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/producer/RocketMqPublisherAdmissionTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/producer/RocketMqPublisherAdmissionTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3029 | 41 | 错误 | `shouldHoldInflightUntilCallbackThenAllowNextSubmission() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3030 | 64 | 错误 | `shouldReleaseInflightOnFailureCallback() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3031 | 82 | 错误 | `shouldRejectLargeEnvelopeBeforeBrokerInteraction() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3032 | 93 | 错误 | `publisher(RocketMQTemplate template, PeachRocketProperties config, byte[] bytes) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/producer/RocketMqPublisherBoundaryTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/producer/RocketMqPublisherBoundaryTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3034 | 40 | 错误 | `shouldRejectOutOfRangeDelayBeforeSendingToBroker() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3035 | 58 | 错误 | `shouldUseOrderlySendWhenShardingKeySpecifiedInPublishOptions() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3036 | 79 | 错误 | `shouldRejectUnsupportedSendModesWithoutSending() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3037 | 100 | 错误 | `shouldNotMutateSourceOptionsOrHeaderMap() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/security/ConfigMqKeyProviderRotationTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/security/ConfigMqKeyProviderRotationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3039 | 22 | 错误 | `shouldResolveEachKeyByIdAndRejectUnknownIds() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3040 | 38 | 错误 | `shouldRejectCurrentIdWhenKeyIsNotDefined() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/security/MqAuthenticatedEnvelopeTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/security/MqAuthenticatedEnvelopeTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3041 | 23 | 错误 | `codec() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3042 | 43 | 错误 | `rejectAlteredRoutingAndIdentity() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3043 | 55 | 错误 | `rejectAlteredHeaderAndAlgorithm() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/support/RocketMqNamingConsumerGroupTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/support/RocketMqNamingConsumerGroupTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3045 | 20 | 错误 | `shouldPrefixConsumerGroupsByDefaultWithoutDoublePrefixing() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3046 | 31 | 错误 | `shouldAllowExplicitlyDisablingPrefixOutsideProduction() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3047 | 41 | 错误 | `shouldRejectEmbeddedNamespaceInProduction() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/transaction/MqTransactionSendRegressionTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/transaction/MqTransactionSendRegressionTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3049 | 40 | 错误 | `sendBusinessKeyUsingSystemPropertyAndReportRollback() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/transaction/RocketMqTransactionLifecycleTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/transaction/RocketMqTransactionLifecycleTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3053 | 35 | 错误 | `shouldShutdownSdkWhenStartFails() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3054 | 49 | 错误 | `shouldResetStateBeforeRepeatedShutdown() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3055 | 62 | 错误 | `newProducer(TransactionMQProducer sdk) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-jdbc/src/main/java/com/peach/rocket/jdbc/JdbcLocalTransactionVerifier.java](peach-middleware/peach-rocket/peach-rocket-jdbc/src/main/java/com/peach/rocket/jdbc/JdbcLocalTransactionVerifier.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3057 | 51 | 错误 | `transactionActiveAccessor() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-jdbc/src/main/java/com/peach/rocket/jdbc/JdbcMqIdempotentStore.java](peach-middleware/peach-rocket/peach-rocket-jdbc/src/main/java/com/peach/rocket/jdbc/JdbcMqIdempotentStore.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3059 | 35 | 复核 | `JdbcMqIdempotentStore(JdbcTemplate jdbcTemplate, PeachRocketProperties properties) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建采用统一租约配置的 JDBC 幂等存储） |
| PC-3060 | 47 | 错误 | `claim(MqIdempotentContext context) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3061 | 138 | 错误 | `ttlMicros(MqIdempotentContext context) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3062 | 146 | 错误 | `requireOwnerToken(MqIdempotentClaim claim) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-jdbc/src/main/java/com/peach/rocket/jdbc/JdbcMqOutboxStore.java](peach-middleware/peach-rocket/peach-rocket-jdbc/src/main/java/com/peach/rocket/jdbc/JdbcMqOutboxStore.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3063 | 63 | 复核 | `JdbcMqOutboxStore(JdbcTemplate jdbcTemplate, PeachRocketProperties properties) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建启用认领令牌、租约和事务约束的 JDBC Outbox 存储） |
| PC-3064 | 72 | 错误 | `save(MqOutboxEvent event) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3065 | 77 | 错误 | `saveEvent(MqOutboxEvent event) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3066 | 135 | 错误 | `claimPending(int batchSize) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3067 | 181 | 错误 | `markSent(MqOutboxClaim claim) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3068 | 198 | 错误 | `markFailed(MqOutboxClaim claim) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3069 | 246 | 错误 | `assertTransaction(boolean standalone) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3070 | 267 | 错误 | `requireClaimToken(MqOutboxClaim claim) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3071 | 282 | 错误 | `replay(String messageId) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3072 | 324 | 错误 | `mapRow(ResultSet resultSet, int rowNum) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-middleware/peach-rocket/peach-rocket-jdbc/src/main/java/com/peach/rocket/jdbc/PeachRocketJdbcAutoConfiguration.java](peach-middleware/peach-rocket/peach-rocket-jdbc/src/main/java/com/peach/rocket/jdbc/PeachRocketJdbcAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3079 | 42 | 复核 | `jdbcMqOutboxStore(JdbcTemplate jdbcTemplate, PeachRocketProperties properties) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（数据库操作模板） |
| PC-3080 | 52 | 复核 | `jdbcMqIdempotentStore(JdbcTemplate jdbcTemplate, PeachRocketProperties properties) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（数据库操作模板） |

### [peach-middleware/peach-rocket/peach-rocket-jdbc/src/test/java/com/peach/rocket/jdbc/JdbcMqOutboxSendOptionsTest.java](peach-middleware/peach-rocket/peach-rocket-jdbc/src/test/java/com/peach/rocket/jdbc/JdbcMqOutboxSendOptionsTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3082 | 32 | 错误 | `shouldPersistOrderlyShardKeyTimeoutAndHeaders() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3083 | 47 | 错误 | `shouldPersistDelayLevelWithoutShardKey() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3084 | 59 | 错误 | `event(String id, MqSendOptions options) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-jdbc/src/test/java/com/peach/rocket/jdbc/JdbcMySqlIntegrationTest.java](peach-middleware/peach-rocket/peach-rocket-jdbc/src/test/java/com/peach/rocket/jdbc/JdbcMySqlIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3086 | 35 | 错误 | `mysqlLeaseFencingExpiryAndCorruptionIsolation() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-jdbc/src/test/java/com/peach/rocket/jdbc/JdbcStoreHardeningTest.java](peach-middleware/peach-rocket/peach-rocket-jdbc/src/test/java/com/peach/rocket/jdbc/JdbcStoreHardeningTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3088 | 43 | 错误 | `synchronizationOnlyConnectionWithAutoCommitDisabledDoesNotOwnBusinessTransaction() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3089 | 82 | 错误 | `corruptRowDoesNotDiscardValidClaims() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3090 | 121 | 错误 | `sameDatasourceTransactionRollsBackOutboxAndStandaloneRejectsWrongDatasource() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-jdbc/src/test/java/com/peach/rocket/jdbc/PeachRocketJdbcAutoConfigurationTest.java](peach-middleware/peach-rocket/peach-rocket-jdbc/src/test/java/com/peach/rocket/jdbc/PeachRocketJdbcAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3092 | 27 | 错误 | `shouldStayDisabledWithoutExplicitOptIn() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3093 | 35 | 错误 | `shouldCreateDurableStoresWhenEnabled() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/consumer/OrderCreatedConsumer.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/consumer/OrderCreatedConsumer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3094 | 36 | 复核 | `handled() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（已消费事件快照） |
| PC-3095 | 43 | 复核 | `reset() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（清空消费记录，便于演示与测试隔离） |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/consumer/OrderPaidConsumer.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/consumer/OrderPaidConsumer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3096 | 38 | 复核 | `handled() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（已消费事件快照） |
| PC-3097 | 45 | 复核 | `reset() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（清空消费记录，便于演示与测试隔离） |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/example/AdvancedPublishExample.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/example/AdvancedPublishExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3100 | 63 | 复核 | `publishWithoutReceipt(OrderCreatedEvent event) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（无回执发送只用于允许无确认的场景，方法返回不表示 Broker 已持久化） |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/example/OrderOrderlyPublishExample.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/example/OrderOrderlyPublishExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3102 | 51 | 复核 | `consumedPaid() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（本次发布后已消费的支付事件） |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/example/OrderPublishConsumeExample.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/example/OrderPublishConsumeExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3104 | 50 | 复核 | `consumedCreated() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（本次发布后已消费的创建事件） |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/runner/RocketDemoRunner.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/main/java/com/peach/rocket/quickstart/runner/RocketDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3106 | 50 | 错误 | `RocketDemoRunner(OrderPublishConsumeExample publishConsumeExample, OrderOrderlyPublishExample orderlyExample, AdvancedPublishExample advanced, ObjectProvider<OrderOutboxExample> outbox, ObjectProvider<OrderTransactionHandler> transactions, String scenario, long orderId, int awaitSeconds, int delaySeconds) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3107 | 114 | 错误 | `awaitReceipt(CompletableFuture<MqSendResult> future) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3108 | 129 | 错误 | `awaitConsumption(BooleanSupplier consumed) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3109 | 144 | 错误 | `requireSuccess(MqSendResult result) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/quickstart/QuickstartBootstrapTest.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/quickstart/QuickstartBootstrapTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3110 | 23 | 错误 | `shouldExposeSingleSpringBootApplicationEntryPoint() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/AdvancedPublishExampleTest.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/AdvancedPublishExampleTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3112 | 41 | 错误 | `shouldPropagateFailedAsyncReceipt() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3113 | 57 | 错误 | `shouldUseSynchronousDelayEntryPoint() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/OrderOutboxTransactionTest.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/OrderOutboxTransactionTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3116 | 39 | 错误 | `shouldRollBackOrderWhenOutboxWriteFails() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/RocketBrokerEndToEndTest.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/RocketBrokerEndToEndTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3118 | 48 | 错误 | `shouldPublishAndConsumeOrdersViaRealBroker() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3119 | 59 | 错误 | `await(BooleanSupplier condition) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/RocketBrokerWiringTest.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/RocketBrokerWiringTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3121 | 42 | 错误 | `shouldUseBrokerPublisherWithoutInProcessBeans() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/RocketCapabilityTest.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/RocketCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3122 | 56 | 错误 | `shouldDeclareEventAndConsumerRoutes() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3123 | 77 | 错误 | `shouldPublishCreatedAndConsumeOnce() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3124 | 88 | 错误 | `shouldPublishPaidOrderlyWithStableShardingKey() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/config/InProcessMqPublisher.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/config/InProcessMqPublisher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3125 | 78 | 错误 | `publishOrderly(T payload, String shardingKey) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3126 | 107 | 复核 | `orderlyShardingKeys() 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（已记录的顺序分片键，按发送顺序） |
| PC-3127 | 114 | 复核 | `published() 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（已发布的业务消息快照） |
| PC-3128 | 121 | 复核 | `reset() 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（清空发送记录，便于测试隔离） |
| PC-3129 | 126 | 错误 | `publishAndDeliver(T payload, boolean deliver) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3130 | 150 | 错误 | `deliver(Object payload, MqEvent event, String messageId) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3131 | 167 | 错误 | `businessKey(Object payload) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/config/InProcessRocketConfiguration.java](peach-middleware/peach-rocket/peach-rocket-quickstart/src/test/java/com/peach/rocket/quickstart/config/InProcessRocketConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3133 | 29 | 复核 | `mqPublisher(ApplicationContext applicationContext) 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（进程内发布器，按 {@code @MqEvent} {@code @MqConsumer} 的 ） |
| PC-3134 | 37 | 复核 | `mqIdempotentStore() 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（与 starter 默认实现相同的内存幂等存储，仅用于单进程演示） |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/autoconfigure/PeachSaTokenDaoAutoConfiguration.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/autoconfigure/PeachSaTokenDaoAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3136 | 46 | 复核 | `saTokenDao(RedisConnectionFactory redisConnectionFactory, int maxMatches) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建 Sa-Token DAO） |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/autoconfigure/PeachSaTokenSessionStrategyAutoConfiguration.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/autoconfigure/PeachSaTokenSessionStrategyAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3137 | 28 | 复核 | `rewriteSaSessionStrategy() 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（覆盖 Sa-Token 的会话创建策略） |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/autoconfigure/PeachSaTokenWebAutoConfiguration.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/autoconfigure/PeachSaTokenWebAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3138 | 48 | 复核 | `platformResponseLocalizer(StringRedisTemplate redis, ObjectMapper objectMapper) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（注册当前发布版本的业务响应语言适配） |
| PC-3139 | 66 | 复核 | `peachSaTokenWebMvcConfigurer(PeachSaTokenProperties properties, UserContextProperties userContextProperties) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（注册业务服务侧 Same-Token 拦截器） |
| PC-3140 | 82 | 复核 | `userContextSupport(StringRedisTemplate stringRedisTemplate) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建 Redis 用户上下文读取组件） |
| PC-3141 | 98 | 复核 | `userContextFilter(UserContextProperties properties, UserContextSupport userContextSupport) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建当前用户上下文恢复过滤器） |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/context/SecurityContextHolder.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/context/SecurityContextHolder.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3146 | 30 | 复核 | `SecurityContextHolder() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（私有构造方法，防止外部实例化该类） |
| PC-3147 | 38 | 复核 | `set(UserContext context) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（设置当前线程的用户上下文） |
| PC-3148 | 47 | 复核 | `get() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（获取当前线程的用户上下文） |
| PC-3149 | 66 | 复核 | `clear() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（清除当前线程的用户上下文） |
| PC-3150 | 70 | 错误 | `trimToNull(String value) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/dao/PeachSaTokenDao.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/dao/PeachSaTokenDao.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3151 | 98 | 复核 | `PeachSaTokenDao(RedisConnectionFactory redisConnectionFactory) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建 Sa-Token DAO） |
| PC-3152 | 121 | 复核 | `PeachSaTokenDao(JedisConnectionFactory jedisConnectionFactory) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（保留直接以 JedisConnectionFactory 构造的历史调用方式） |
| PC-3153 | 130 | 错误 | `init() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3154 | 184 | 错误 | `get(String key) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3155 | 196 | 错误 | `set(String key, String value, long timeout) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3156 | 214 | 错误 | `update(String key, String value) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3157 | 228 | 错误 | `delete(String key) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3158 | 239 | 错误 | `getTimeout(String key) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3159 | 251 | 错误 | `updateTimeout(String key, long timeout) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3160 | 269 | 错误 | `getObject(String key) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3161 | 282 | 错误 | `getObject(String key, Class<T> classType) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3162 | 301 | 错误 | `setObject(String key, Object object, long timeout) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3163 | 319 | 错误 | `updateObject(String key, Object object) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3164 | 333 | 错误 | `deleteObject(String key) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3165 | 344 | 错误 | `getObjectTimeout(String key) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3166 | 356 | 错误 | `updateObjectTimeout(String key, long timeout) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3167 | 374 | 错误 | `getSession(String sessionId) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3168 | 385 | 错误 | `setSession(SaSession session, long timeout) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3169 | 398 | 错误 | `updateSession(SaSession session) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3170 | 411 | 错误 | `deleteSession(String sessionId) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3171 | 422 | 错误 | `getSessionTimeout(String sessionId) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3172 | 433 | 错误 | `updateSessionTimeout(String sessionId, long timeout) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3173 | 448 | 错误 | `searchData(String prefix, String keyword, int start, int size, boolean sortType) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3174 | 532 | 错误 | `addSearchResult(Set<String> keys, String key) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/filter/RequestIdFilter.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/filter/RequestIdFilter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3175 | 43 | 复核 | `RequestIdFilter(RequestIdProperties properties) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（构造器，注入请求ID配置） |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/filter/UserContextFilter.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/filter/UserContextFilter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3177 | 45 | 复核 | `UserContextFilter(UserContextProperties properties, UserContextSupport userContextSupport) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建当前用户上下文恢复过滤器） |
| PC-3178 | 103 | 复核 | `isPublic(String method, String path) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（判断当前请求是否命中公开端点白名单） |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/security/SatokenEndpointMatcher.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/security/SatokenEndpointMatcher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3180 | 79 | 复核 | `normalizePath(String path) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（标准化请求路径） |
| PC-3181 | 90 | 复核 | `isBlank(String value) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/security/SatokenEndpointRule.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/security/SatokenEndpointRule.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3183 | 49 | 复核 | `any(String path) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建匹配任意 HTTP 方法的公开端点规则） |
| PC-3184 | 60 | 复核 | `of(String method, String path) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建匹配指定 HTTP 方法和路径的公开端点规则） |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/session/PeachSaSessionForJacksonCustomized.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/session/PeachSaSessionForJacksonCustomized.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3185 | 27 | 复核 | `PeachSaSessionForJacksonCustomized() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（无参构造） |
| PC-3186 | 36 | 复核 | `PeachSaSessionForJacksonCustomized(String id) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（按会话 ID 创建对象） |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/support/UserContextSupport.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/support/UserContextSupport.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3187 | 83 | 复核 | `value(Map<Object, Object> values, String field) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（从 Hash 中安全获取字符串值） |
| PC-3188 | 115 | 复核 | `isBlank(String value) 短方法已有注释，复核契约价值` | 已改，移除仅复述访问器、构造器或判空动作的注释 |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/test/java/com/peach/satoken/autoconfigure/PeachAuditAutoConfigurationTest.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/test/java/com/peach/satoken/autoconfigure/PeachAuditAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3191 | 25 | 错误 | `registersDefaultAuditContextProvider() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3192 | 38 | 错误 | `registersCustomAuditContextProvider() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/test/java/com/peach/satoken/autoconfigure/PeachSaTokenRedisFactoryCompatibilityTest.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/test/java/com/peach/satoken/autoconfigure/PeachSaTokenRedisFactoryCompatibilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3194 | 26 | 错误 | `acceptsAnyRedisConnectionFactoryWithoutLegacyJedisBean() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3195 | 38 | 错误 | `disabledDaoDoesNotRegisterPersistenceImplementation() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/test/java/com/peach/satoken/autoconfigure/PeachSaTokenWebAutoConfigurationTest.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/test/java/com/peach/satoken/autoconfigure/PeachSaTokenWebAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3196 | 26 | 复核 | `shouldNotRegisterLegacyRequestIdComponents() 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（验证 Sa-Token 不再创建历史请求 ID 过滤器及其配置 Bean） |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/test/java/com/peach/satoken/dao/PeachSaTokenScanTest.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/test/java/com/peach/satoken/dao/PeachSaTokenScanTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3198 | 31 | 错误 | `scanSortsPagesAndClosesCursorWithoutKeysCommand() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3199 | 48 | 错误 | `exceedingMatchingKeyBudgetFailsClosedAndClosesCursor() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3200 | 64 | 错误 | `rejectsInvalidBudgetAndPaginationSize() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-satoken/peach-satoken-starter/src/test/java/com/peach/satoken/starter/SaTokenSearchServerIntegrationTest.java](peach-middleware/peach-satoken/peach-satoken-starter/src/test/java/com/peach/satoken/starter/SaTokenSearchServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3202 | 27 | 错误 | `searchPersistedKeysWithoutKeysCommandAndEnforceBudget() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-satoken/peach-satoken-starter/src/test/java/com/peach/satoken/starter/SaTokenSearchTopologyServerIntegrationTest.java](peach-middleware/peach-satoken/peach-satoken-starter/src/test/java/com/peach/satoken/starter/SaTokenSearchTopologyServerIntegrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3204 | 28 | 错误 | `independentFactoryFindsSessionKeysAcrossTopology() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-middleware/peach-satoken/peach-satoken-starter/src/test/java/com/peach/satoken/starter/fixture/example/LoginExample.java](peach-middleware/peach-satoken/peach-satoken-starter/src/test/java/com/peach/satoken/starter/fixture/example/LoginExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3206 | 58 | 复核 | `logout() 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（登出当前会话） |

### [peach-middleware/peach-satoken/peach-satoken-starter/src/test/java/com/peach/satoken/starter/fixture/web/AuthDemoController.java](peach-middleware/peach-satoken/peach-satoken-starter/src/test/java/com/peach/satoken/starter/fixture/web/AuthDemoController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3207 | 51 | 复核 | `logout() 短方法已有注释，复核契约价值` | 保留提示，保留测试场景说明（登出当前会话） |

### [peach-monitor/peach-monitor-launch/src/main/java/com/peach/monitor/launch/health/HealthController.java](peach-monitor/peach-monitor-launch/src/main/java/com/peach/monitor/launch/health/HealthController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3212 | 34 | 错误 | `health() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-monitor/peach-monitor-rest/src/main/java/com/peach/monitor/rest/advice/GlobalExceptionHandler.java](peach-monitor/peach-monitor-rest/src/main/java/com/peach/monitor/rest/advice/GlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3217 | 36 | 错误 | `handleBusinessException(BusinessException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3218 | 45 | 错误 | `handleLockException(LockException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3219 | 52 | 错误 | `handleBindException(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3220 | 62 | 错误 | `handleConstraintViolationException(ConstraintViolationException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3221 | 73 | 错误 | `handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3222 | 81 | 错误 | `handleMissingServletRequestParameterException(MissingServletRequestParameterException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3223 | 88 | 错误 | `handleRequestBody(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3224 | 95 | 错误 | `handleIllegalArgumentException(IllegalArgumentException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3225 | 120 | 错误 | `handleException(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3226 | 133 | 错误 | `resolveBindingMessage(BindingResult bindingResult) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3227 | 148 | 错误 | `resolveMessage(String primary, String fallback, String defaultMessage) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3228 | 167 | 错误 | `isDataConflictException(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-monitor/peach-monitor-rest/src/main/java/com/peach/monitor/rest/internal/MonitorController.java](peach-monitor/peach-monitor-rest/src/main/java/com/peach/monitor/rest/internal/MonitorController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3231 | 39 | 错误 | `index(String id) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/config/OpenApiConfig.java](peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/config/OpenApiConfig.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3237 | 52 | 错误 | `completeOpenApi() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3238 | 82 | 错误 | `createApiInfo() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/impl/HostMetrics.java](peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/impl/HostMetrics.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3243 | 26 | 错误 | `collect(Map<String, Object> info) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/impl/MonitorRuntimeServiceImpl.java](peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/impl/MonitorRuntimeServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3245 | 82 | 错误 | `hostDetails() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3246 | 93 | 错误 | `buildHostInfo() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3247 | 114 | 错误 | `buildJvmInfo() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3248 | 143 | 错误 | `database(boolean details) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3249 | 171 | 错误 | `redis(boolean details) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3250 | 209 | 错误 | `keyspace(String name, String value) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3251 | 221 | 错误 | `nacos(boolean details) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/impl/MysqlMetrics.java](peach-monitor/peach-monitor-service/src/main/java/com/peach/monitor/service/impl/MysqlMetrics.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3255 | 32 | 错误 | `collect(Connection connection, Map<String, Object> info) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-scheduled/peach-scheduled-common/src/main/java/com/peach/scheduled/common/SchedulerConstants.java](peach-scheduled/peach-scheduled-common/src/main/java/com/peach/scheduled/common/SchedulerConstants.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3258 | 29 | 复核 | `executionTopic(String applicationName) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（构建相关数据） |

### [peach-scheduled/peach-scheduled-common/src/main/java/com/peach/scheduled/common/SchedulerPermissions.java](peach-scheduled/peach-scheduled-common/src/main/java/com/peach/scheduled/common/SchedulerPermissions.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3259 | 92 | 复核 | `SchedulerPermissions() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（工具类不允许实例化） |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/qo/SchedulerExecutionQO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/qo/SchedulerExecutionQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3276 | 40 | 复核 | `getScheduledFromValue() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（解析计划时间下界） |
| PC-3277 | 45 | 复核 | `getScheduledToValue() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（解析计划时间上界） |
| PC-3278 | 83 | 复核 | `getOffset() 短方法已有注释，复核契约价值` | 已改，复用分页访问器后保留零基偏移量说明 |

### [peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/qo/SchedulerJobQO.java](peach-scheduled/peach-scheduled-entity/src/main/java/com/peach/scheduled/qo/SchedulerJobQO.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3285 | 49 | 复核 | `getOffset() 短方法已有注释，复核契约价值` | 已改，复用分页访问器后保留零基偏移量说明 |

### [peach-scheduled/peach-scheduled-openfeign-external/src/main/java/com/peach/scheduled/external/FeignExecutionLeaseClient.java](peach-scheduled/peach-scheduled-openfeign-external/src/main/java/com/peach/scheduled/external/FeignExecutionLeaseClient.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3298 | 22 | 复核 | `FeignExecutionLeaseClient(SchedulerExecutionExternalClient client) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建实例） |
| PC-3299 | 30 | 错误 | `claim(String executionId, String executorInstance) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-scheduled/peach-scheduled-openfeign-external/src/main/java/com/peach/scheduled/external/SchedulerExecutionExternalClientFallbackFactory.java](peach-scheduled/peach-scheduled-openfeign-external/src/main/java/com/peach/scheduled/external/SchedulerExecutionExternalClientFallbackFactory.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3300 | 26 | 错误 | `create(Throwable cause) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-scheduled/peach-scheduled-openfeign-external/src/main/java/com/peach/scheduled/external/SchedulerExternalAutoConfiguration.java](peach-scheduled/peach-scheduled-openfeign-external/src/main/java/com/peach/scheduled/external/SchedulerExternalAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3301 | 33 | 复核 | `schedulerExecutionExternalClientFallbackFactory() 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建实例） |
| PC-3302 | 44 | 复核 | `schedulerHandlerExternalClientFallbackFactory() 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建实例） |
| PC-3303 | 56 | 复核 | `executionLeaseClient(SchedulerExecutionExternalClient client) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建实例） |
| PC-3304 | 70 | 复核 | `schedulerHandlerRegistrationInitializer(JobRegistry registry, SchedulerHandlerExternalClient client, PeachSchedulerProperties properties) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建实例） |

### [peach-scheduled/peach-scheduled-openfeign-external/src/main/java/com/peach/scheduled/external/SchedulerHandlerExternalClientFallbackFactory.java](peach-scheduled/peach-scheduled-openfeign-external/src/main/java/com/peach/scheduled/external/SchedulerHandlerExternalClientFallbackFactory.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3305 | 26 | 错误 | `create(Throwable cause) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-scheduled/peach-scheduled-openfeign-external/src/main/java/com/peach/scheduled/external/SchedulerHandlerRegistrationInitializer.java](peach-scheduled/peach-scheduled-openfeign-external/src/main/java/com/peach/scheduled/external/SchedulerHandlerRegistrationInitializer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3306 | 48 | 错误 | `afterSingletonsInstantiated() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3307 | 56 | 复核 | `heartbeat() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（调度模块说明） |
| PC-3308 | 60 | 错误 | `register() 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3309 | 108 | 错误 | `resolveInstanceId() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-scheduled/peach-scheduled-openfeign-external/src/test/java/com/peach/scheduled/external/SchedulerExternalAutoConfigurationTest.java](peach-scheduled/peach-scheduled-openfeign-external/src/test/java/com/peach/scheduled/external/SchedulerExternalAutoConfigurationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3310 | 23 | 错误 | `shouldRegisterHeartbeatWithFeignGeneratedClient() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-scheduled/peach-scheduled-openfeign-external/src/test/java/com/peach/scheduled/external/SchedulerRegistrationPayloadTest.java](peach-scheduled/peach-scheduled-openfeign-external/src/test/java/com/peach/scheduled/external/SchedulerRegistrationPayloadTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3311 | 25 | 错误 | `declaredTaskWithoutNacosDefinitionMustFailClearly() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3312 | 38 | 错误 | `shouldReportCompleteDefinitionInsteadOfPlaceholder() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-scheduled/peach-scheduled-rest/src/main/java/com/peach/scheduled/rest/advice/GlobalExceptionHandler.java](peach-scheduled/peach-scheduled-rest/src/main/java/com/peach/scheduled/rest/advice/GlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3316 | 36 | 错误 | `handleBusinessException(BusinessException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3317 | 45 | 错误 | `handleLockException(LockException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3318 | 52 | 错误 | `handleBindException(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3319 | 62 | 错误 | `handleConstraintViolationException(ConstraintViolationException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3320 | 73 | 错误 | `handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3321 | 81 | 错误 | `handleMissingServletRequestParameterException(MissingServletRequestParameterException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3322 | 88 | 错误 | `handleRequestBody(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3323 | 95 | 错误 | `handleIllegalArgumentException(IllegalArgumentException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3324 | 120 | 错误 | `handleException(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3325 | 133 | 错误 | `resolveBindingMessage(BindingResult bindingResult) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3326 | 148 | 错误 | `resolveMessage(String primary, String fallback, String defaultMessage) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3327 | 167 | 错误 | `isDataConflictException(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-scheduled/peach-scheduled-rest/src/main/java/com/peach/scheduled/rest/internal/SchedulerExecutionController.java](peach-scheduled/peach-scheduled-rest/src/main/java/com/peach/scheduled/rest/internal/SchedulerExecutionController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3330 | 46 | 复核 | `list(SchedulerExecutionQO query) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（查询调度执行实例列表） |
| PC-3331 | 58 | 复核 | `get(String id) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（查询指定执行实例详情） |
| PC-3332 | 71 | 复核 | `retry(String id, String reason) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（人工重新投递等待重试的执行实例） |
| PC-3333 | 84 | 复核 | `cancel(String id, String reason) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（人工取消尚未开始业务执行的执行实例） |
| PC-3334 | 88 | 错误 | `currentUserId() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-scheduled/peach-scheduled-rest/src/main/java/com/peach/scheduled/rest/internal/SchedulerInternalController.java](peach-scheduled/peach-scheduled-rest/src/main/java/com/peach/scheduled/rest/internal/SchedulerInternalController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3335 | 46 | 复核 | `claim(String id, ExecutionClaimDTO data) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（原子抢占指定执行实例的执行租约） |
| PC-3336 | 67 | 复核 | `requireServiceIdentity() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（校验当前内部请求的服务间 Same-Token） |

### [peach-scheduled/peach-scheduled-rest/src/main/java/com/peach/scheduled/rest/internal/SchedulerInternalSecurityConfiguration.java](peach-scheduled/peach-scheduled-rest/src/main/java/com/peach/scheduled/rest/internal/SchedulerInternalSecurityConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3337 | 29 | 复核 | `SchedulerInternalSecurityConfiguration() 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建 Scheduler 内部接口安全配置） |
| PC-3338 | 54 | 错误 | `addRuleIfMissing(List<SatokenEndpointRule> rules, String method, String path) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-scheduled/peach-scheduled-rest/src/main/java/com/peach/scheduled/rest/internal/SchedulerJobController.java](peach-scheduled/peach-scheduled-rest/src/main/java/com/peach/scheduled/rest/internal/SchedulerJobController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3339 | 60 | 复核 | `list(SchedulerJobQO query) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（查询符合条件的调度任务列表） |
| PC-3340 | 72 | 复核 | `get(String id) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（查询指定调度任务详情） |
| PC-3341 | 84 | 复核 | `create(SchedulerJobSaveDTO data) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建草稿状态的调度任务） |
| PC-3342 | 97 | 复核 | `update(String id, SchedulerJobSaveDTO data) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（修改调度任务定义） |
| PC-3343 | 109 | 复核 | `enable(String id) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（启用草稿或已停用的调度任务） |
| PC-3344 | 121 | 复核 | `pause(String id) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（暂停已启用的调度任务） |
| PC-3345 | 133 | 复核 | `resume(String id) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（恢复已暂停的调度任务） |
| PC-3346 | 145 | 复核 | `disable(String id) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（停用已启用或已暂停的调度任务） |
| PC-3347 | 157 | 复核 | `delete(String id) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（通过任务状态机逻辑删除调度任务） |
| PC-3348 | 169 | 复核 | `runNow(String id) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（立即创建一次人工触发执行实例，不修改原有调度计划） |
| PC-3349 | 183 | 复核 | `previewCron(String expression, String timeZone, int count) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（预览 Quartz Cron 表达式未来触发时间） |
| PC-3350 | 193 | 错误 | `currentUserId() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/config/SchedulerServiceConfiguration.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/config/SchedulerServiceConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3351 | 59 | 复核 | `jobStateMachineFactory() 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建实例） |
| PC-3352 | 69 | 复核 | `executionStateMachineFactory() 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建实例） |
| PC-3353 | 83 | 复核 | `schedulerJobLifecycleService(SchedulerJobDao jobDao, SchedulerJobVersionDao jobVersionDao, SchedulerStateLogDao stateLogDao, JobStateMachineFactory stateMachineFactory) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建实例） |
| PC-3354 | 101 | 复核 | `schedulerExecutionLifecycleService(SchedulerExecutionDao executionDao, SchedulerExecutionAttemptDao executionAttemptDao, SchedulerStateLogDao stateLogDao, ExecutionStateMachineFactory stateMachineFactory, ObjectProvider<SchedulerExecutionLifecycleService> lifecycleServiceProvider) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建实例） |
| PC-3355 | 118 | 复核 | `schedulerJobDispatcher(MqOutboxPublisher outboxPublisher) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建实例） |
| PC-3356 | 134 | 复核 | `schedulerTriggerService(SchedulerJobDao jobDao, SchedulerExecutionDao executionDao, SchedulerExecutionLifecycleService lifecycleService, JobDispatcher dispatcher, SchedulerOperationLogDao operationLogDao, DistributedLockTemplate distributedLockTemplate) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建实例） |
| PC-3357 | 157 | 复核 | `schedulerJobService(SchedulerJobDao jobDao, SchedulerHandlerDao handlerDao, SchedulerJobVersionDao jobVersionDao, SchedulerJobLifecycleService lifecycleService, ObjectMapper objectMapper, SchedulerOperationLogDao operationLogDao) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建实例） |
| PC-3358 | 179 | 复核 | `schedulerExecutionService(SchedulerExecutionDao executionDao, SchedulerJobDao jobDao, SchedulerExecutionLifecycleService lifecycleService, SchedulerTriggerService triggerService, SchedulerOperationLogDao operationLogDao) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建实例） |
| PC-3359 | 199 | 复核 | `schedulerRetryRecoveryService(SchedulerExecutionDao executionDao, SchedulerJobDao jobDao, SchedulerExecutionLifecycleService lifecycleService, SchedulerTriggerService triggerService) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建实例） |
| PC-3360 | 213 | 复核 | `schedulerCronService() 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建实例） |
| PC-3361 | 224 | 复核 | `schedulerHandlerService(SchedulerHandlerDao handlerDao, SchedulerJobDao jobDao, SchedulerJobVersionDao jobVersionDao, ObjectMapper objectMapper) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建实例） |
| PC-3362 | 238 | 复核 | `schedulerReconciler(SchedulerJobDao jobDao, List<SchedulingProvider> providers, String providerId) 短方法已有注释，复核契约价值` | 保留提示，保留装配条件或组件用途（创建实例） |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/mq/SchedulerExecutionResultConsumer.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/mq/SchedulerExecutionResultConsumer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3364 | 37 | 错误 | `handle(JobExecutionResultEvent message, MqConsumeContext context) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/RocketJobDispatcher.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/RocketJobDispatcher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3365 | 24 | 复核 | `RocketJobDispatcher(MqOutboxPublisher outboxPublisher) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建实例） |
| PC-3366 | 32 | 错误 | `dispatch(JobExecutionCommand command) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/SchedulerCronService.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/SchedulerCronService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3367 | 22 | 错误 | `preview(String expression, String timeZone, int count) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/SchedulerExecutionLifecycleService.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/SchedulerExecutionLifecycleService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3368 | 64 | 复核 | `queue(String executionId) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（执行相关状态迁移） |
| PC-3369 | 204 | 错误 | `required(String executionId) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/SchedulerJobLifecycleService.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/SchedulerJobLifecycleService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3371 | 80 | 错误 | `required(String jobId) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/SchedulerReconciler.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/SchedulerReconciler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3372 | 35 | 复核 | `SchedulerReconciler(SchedulerJobDao jobDao, SchedulingProvider provider) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建实例） |
| PC-3373 | 59 | 错误 | `apply(SchedulerJobDO job) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3374 | 82 | 错误 | `toDefinition(SchedulerJobDO job) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/SchedulerRetryRecoveryService.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/SchedulerRetryRecoveryService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3375 | 66 | 错误 | `dispatchDeferred(int limit) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3376 | 78 | 错误 | `recoverExpired(int limit) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3377 | 104 | 错误 | `dispatchDueRetries(int limit) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/SchedulerTriggerService.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/SchedulerTriggerService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3380 | 79 | 错误 | `onTrigger(ScheduleTriggerContext context) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3381 | 168 | 错误 | `createOccurrence(SchedulerJobDO sourceJob, TriggerType triggerType, Instant scheduledTime, String occurrenceKey) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3382 | 215 | 错误 | `concurrencyPolicy(SchedulerJobDO job) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3383 | 223 | 错误 | `command(SchedulerJobDO job, SchedulerExecutionDO execution) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/impl/SchedulerExecutionServiceImpl.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/impl/SchedulerExecutionServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3386 | 73 | 错误 | `claim(String executionId, String executorInstance) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3387 | 87 | 错误 | `processResult(JobExecutionResultEvent event) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3388 | 135 | 错误 | `retry(String executionId, String operatorId, String reason) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3389 | 164 | 错误 | `cancel(String executionId, String operatorId, String reason) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3390 | 185 | 错误 | `list(SchedulerExecutionQO query) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3391 | 200 | 错误 | `get(String executionId) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3392 | 204 | 错误 | `toVO(SchedulerExecutionDO execution) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3393 | 210 | 错误 | `toVOList(List<SchedulerExecutionDO> executions) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3394 | 218 | 错误 | `isTerminal(ExecutionState state) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3395 | 224 | 错误 | `requireReason(String reason) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3396 | 235 | 错误 | `required(String executionId) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/impl/SchedulerHandlerServiceImpl.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/impl/SchedulerHandlerServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3399 | 63 | 错误 | `register(HandlerRegistrationDTO request) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3400 | 77 | 错误 | `registerDefaultJob(String applicationName, HandlerRegistrationDTO.Item item) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3401 | 124 | 错误 | `markStaleHandlersOffline() copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/impl/SchedulerJobServiceImpl.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/impl/SchedulerJobServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3402 | 89 | 错误 | `create(SchedulerJobSaveDTO data, String operatorId) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3403 | 118 | 错误 | `update(String jobId, SchedulerJobSaveDTO data, String operatorId) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3404 | 142 | 错误 | `list(SchedulerJobQO query) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3405 | 153 | 错误 | `get(String jobId) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3406 | 167 | 错误 | `transition(String jobId, JobEvent event, String operatorId) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |
| PC-3407 | 173 | 错误 | `toVO(SchedulerJobDO job) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3408 | 179 | 错误 | `toVOList(List<SchedulerJobDO> jobs) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3409 | 187 | 错误 | `validateScheduleType(SchedulerJobSaveDTO data, ScheduleType type) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3410 | 199 | 错误 | `validateExecutionPolicy(SchedulerJobSaveDTO data) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3411 | 213 | 错误 | `validate(SchedulerJobSaveDTO data) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3412 | 244 | 错误 | `validateParameters(String parametersJson, ObjectMapper objectMapper) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3413 | 261 | 错误 | `rejectSensitiveKeys(JsonNode node) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3414 | 281 | 错误 | `map(SchedulerJobSaveDTO data, SchedulerJobDO job) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3415 | 302 | 错误 | `required(String jobId) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/internal/QuartzCronPreviewBridge.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/internal/QuartzCronPreviewBridge.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3418 | 26 | 错误 | `preview(String expression, String timeZone, int limit) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/statemachine/StateMachineTransitionResolver.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/statemachine/StateMachineTransitionResolver.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3420 | 20 | 复核 | `StateMachineTransitionResolver() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（工具类说明） |

### [peach-scheduled/peach-scheduled-service/src/test/java/com/peach/scheduler/service/impl/SchedulerGovernanceMapperTest.java](peach-scheduled/peach-scheduled-service/src/test/java/com/peach/scheduler/service/impl/SchedulerGovernanceMapperTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3458 | 20 | 错误 | `handlerFiltersShouldBeOptionalAndBound() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3459 | 34 | 错误 | `load(String name) 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3460 | 44 | 错误 | `executionFiltersShouldBindValuesIncludingParsedDates() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-scheduled/peach-scheduled-service/src/test/java/com/peach/scheduler/service/impl/SchedulerHandlerIdTest.java](peach-scheduled/peach-scheduled-service/src/test/java/com/peach/scheduler/service/impl/SchedulerHandlerIdTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3461 | 25 | 错误 | `shouldGeneratePositiveSignedLongId() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-scheduled/peach-scheduled-service/src/test/java/com/peach/scheduler/service/impl/SchedulerTaskRegistrationTest.java](peach-scheduled/peach-scheduled-service/src/test/java/com/peach/scheduler/service/impl/SchedulerTaskRegistrationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3462 | 38 | 错误 | `missingDefinitionShouldOnlyRefreshHeartbeat() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3463 | 50 | 错误 | `unconfiguredDraftMustNotBeEnabledOrScheduled() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3464 | 70 | 错误 | `heartbeatShouldCreateDraftOnceAndPreserveAdministrativeChanges() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3465 | 106 | 错误 | `request(String application) 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-setting/peach-setting-launch/src/main/java/com/peach/setting/launch/PeachSettingApplication.java](peach-setting/peach-setting-launch/src/main/java/com/peach/setting/launch/PeachSettingApplication.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3522 | 57 | 复核 | `dataSource(DataSourceProperties properties) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（按数据源配置创建连接池，业务事务由 Spring 管理，独立 JDBC 写入保留默认提交语义） |

### [peach-setting/peach-setting-launch/src/main/java/com/peach/setting/launch/health/HealthController.java](peach-setting/peach-setting-launch/src/main/java/com/peach/setting/launch/health/HealthController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3523 | 28 | 错误 | `health() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-setting/peach-setting-launch/src/main/java/com/peach/setting/launch/scheduler/SettingSchedulerDemoConsumer.java](peach-setting/peach-setting-launch/src/main/java/com/peach/setting/launch/scheduler/SettingSchedulerDemoConsumer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3524 | 30 | 复核 | `SettingSchedulerDemoConsumer(PeachJobExecutor executor) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（创建命令消费者） |

### [peach-setting/peach-setting-launch/src/main/java/com/peach/setting/launch/scheduler/SettingSchedulerDemoJob.java](peach-setting/peach-setting-launch/src/main/java/com/peach/setting/launch/scheduler/SettingSchedulerDemoJob.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3525 | 30 | 错误 | `execute(JobContext context) copies javadoc onto an override` | 已改，移除覆盖声明的重复契约，必要实现说明使用行注释 |

### [peach-setting/peach-setting-launch/src/test/java/com/peach/setting/launch/scheduler/SettingSchedulerApplicationConfigTest.java](peach-setting/peach-setting-launch/src/test/java/com/peach/setting/launch/scheduler/SettingSchedulerApplicationConfigTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3526 | 34 | 错误 | `applicationYamlShouldRegisterHandlerAndConsumer() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-setting/peach-setting-launch/src/test/java/com/peach/setting/launch/scheduler/SettingSchedulerDemoJobTest.java](peach-setting/peach-setting-launch/src/test/java/com/peach/setting/launch/scheduler/SettingSchedulerDemoJobTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3527 | 22 | 错误 | `shouldRegisterAndExecuteDemo() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3528 | 30 | 错误 | `shouldDelegateCommandsToManagedExecutor() 缺少方法契约` | 已改，说明用例预期或夹具作用 |
| PC-3529 | 39 | 错误 | `shouldOnlyExposeHandlerWhenDemoIsEnabled() 缺少方法契约` | 已改，说明用例预期或夹具作用 |

### [peach-setting/peach-setting-rest/src/main/java/com/peach/setting/rest/advice/GlobalExceptionHandler.java](peach-setting/peach-setting-rest/src/main/java/com/peach/setting/rest/advice/GlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3535 | 36 | 错误 | `handleBusinessException(BusinessException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3536 | 45 | 错误 | `handleLockException(LockException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3537 | 52 | 错误 | `handleBindException(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3538 | 62 | 错误 | `handleConstraintViolationException(ConstraintViolationException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3539 | 73 | 错误 | `handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3540 | 81 | 错误 | `handleMissingServletRequestParameterException(MissingServletRequestParameterException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3541 | 88 | 错误 | `handleRequestBody(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3542 | 95 | 错误 | `handleIllegalArgumentException(IllegalArgumentException exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3543 | 120 | 错误 | `handleException(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3544 | 133 | 错误 | `resolveBindingMessage(BindingResult bindingResult) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3545 | 148 | 错误 | `resolveMessage(String primary, String fallback, String defaultMessage) 缺少方法契约` | 已改，补充方法用途与调用契约 |
| PC-3546 | 167 | 错误 | `isDataConflictException(Exception exception) 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-setting/peach-setting-rest/src/main/java/com/peach/setting/rest/external/SettingRuntimeExternalController.java](peach-setting/peach-setting-rest/src/main/java/com/peach/setting/rest/external/SettingRuntimeExternalController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3549 | 36 | 复核 | `version() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（返回当前已提交的平台配置版本） |

### [peach-setting/peach-setting-rest/src/main/java/com/peach/setting/rest/internal/NoticePublicationController.java](peach-setting/peach-setting-rest/src/main/java/com/peach/setting/rest/internal/NoticePublicationController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3550 | 80 | 复核 | `optionPage(SettingOptionQO query) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（分页查询已授权机构内的分发候选，不接受客户端自定授权范围） |

### [peach-setting/peach-setting-rest/src/main/java/com/peach/setting/rest/internal/ValueSetController.java](peach-setting/peach-setting-rest/src/main/java/com/peach/setting/rest/internal/ValueSetController.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3551 | 52 | 复核 | `resolve(ValueSetResolveQO query) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（按值集定义解析分页候选） |

### [peach-setting/peach-setting-service/src/main/java/com/peach/setting/config/OpenApiConfig.java](peach-setting/peach-setting-service/src/main/java/com/peach/setting/config/OpenApiConfig.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3554 | 55 | 错误 | `completeOpenApi() 缺少方法契约` | 已改，补充方法用途与调用契约 |

### [peach-setting/peach-setting-service/src/main/java/com/peach/setting/service/impl/NoticeContentService.java](peach-setting/peach-setting-service/src/main/java/com/peach/setting/service/impl/NoticeContentService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3559 | 36 | 复核 | `populate(NoticeVO value) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（为管理端编辑补齐草稿翻译，发布快照不经过此入口） |

### [peach-setting/peach-setting-service/src/main/java/com/peach/setting/service/impl/NoticePublicationService.java](peach-setting/peach-setting-service/src/main/java/com/peach/setting/service/impl/NoticePublicationService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3560 | 69 | 复核 | `historyEmpty(String id) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（历史发布版本不能随草稿删除） |
| PC-3561 | 74 | 复核 | `fillStatistics(NoticeVO notice) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（给管理卡片补齐最新版本的阅读进度） |
| PC-3562 | 104 | 复核 | `organizations() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（返回当前发布者有实际公告发布权限的机构） |
| PC-3563 | 267 | 复核 | `unreadCount() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（按当前凭证用户和机构统计仍有效的未读公告） |
| PC-3564 | 366 | 复核 | `actor() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（读取可信操作者，缺少身份时拒绝业务调用） |

### [peach-setting/peach-setting-service/src/main/java/com/peach/setting/service/support/SettingRevisionPublisher.java](peach-setting/peach-setting-service/src/main/java/com/peach/setting/service/support/SettingRevisionPublisher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3566 | 54 | 复核 | `publish() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（独立事务避免提交回调的数据库写入悬挂在已提交事务上） |
| PC-3567 | 60 | 复核 | `forcePublish() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（启动或人工预热时重建快照，修复缺失或损坏的同版本缓存） |

### [peach-setting/peach-setting-service/src/main/java/com/peach/setting/service/support/SettingVersionCache.java](peach-setting/peach-setting-service/src/main/java/com/peach/setting/service/support/SettingVersionCache.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3568 | 76 | 复核 | `read(String namespace, String identity, Class<T> type, Supplier<T> loader) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（缓存单条公共配置） |
| PC-3569 | 83 | 复核 | `readList(String namespace, String identity, Class<T> type, Supplier<List<T>> loader) 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（保持跨节点反序列化的集合类型稳定，不缓存缺失或空列表） |
| PC-3570 | 89 | 复核 | `cacheAllowed() 短方法已有注释，复核契约价值` | 保留提示，保留调用约定（写事务直接查询数据库，防止未提交的数据被共享） |

### [peach-setting/peach-setting-service/src/main/java/com/peach/setting/service/support/TransactionUtils.java](peach-setting/peach-setting-service/src/main/java/com/peach/setting/service/support/TransactionUtils.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3574 | 11 | 错误 | `runAfterCommit(Runnable action) 缺少方法契约` | 已改，补充方法用途与调用契约 |
<a id="batch-13"></a>
## 13 检查短方法职责、引用和生命周期

规则 `quality.method-extraction`


### [peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/util/SpelParse.java](peach-auth/peach-auth-external/peach-auth-log-external/src/main/java/com/peach/log/util/SpelParse.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0060 | 97 | 复核 | `Private method denyBeanAccess has 1 direct uses and at most three code lines` | 保留提示，拒绝日志表达式访问 Bean |

### [peach-auth/peach-auth-rest/src/main/java/com/peach/auth/rest/advice/GlobalExceptionHandler.java](peach-auth/peach-auth-rest/src/main/java/com/peach/auth/rest/advice/GlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0129 | 253 | 复核 | `Private method isHandlerMethodValidationException has 1 direct uses and at most three code lines` | 保留提示，区分框架方法校验异常 |
| PC-0130 | 264 | 复核 | `Private method isDataConflictException has 1 direct uses and at most three code lines` | 保留提示，识别数据冲突 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/UserProfileServiceImpl.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/UserProfileServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0239 | 249 | 复核 | `Private method putProfileCacheField has 1 direct uses and at most three code lines` | 保留提示，跳过空值，避免将缺失资料写入哈希 |

### [peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/UserServiceImpl.java](peach-auth/peach-auth-service/src/main/java/com/peach/auth/service/impl/UserServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0241 | 268 | 复核 | `Private method refreshTokenSessionContext has 1 direct uses and at most three code lines` | 保留提示，更新令牌关联的会话属性 |

### [peach-common/src/main/java/com/peach/common/util/encrypt/AbstractCbcEncrypt.java](peach-common/src/main/java/com/peach/common/util/encrypt/AbstractCbcEncrypt.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0343 | 118 | 复核 | `Private method isVersionedPayload has 1 direct uses and at most three code lines` | 保留提示，隔离历史密文读取路径 |
| PC-0344 | 149 | 复核 | `Private method decryptLegacyPayload has 1 direct uses and at most three code lines` | 保留提示，隔离历史密文读取路径 |

### [peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/ClickWordCaptchServiceImpl.java](peach-component/peach-captcha/peach-captcha-autoconfigure/src/main/java/com/peach/captcha/service/impl/ClickWordCaptchServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0439 | 84 | 复核 | `Private method applyClickWordFontType has 1 direct uses and at most three code lines` | 已改，单次转发或赋值已并入调用方 |

### [peach-component/peach-code/peach-code-quickstart/src/test/java/com/peach/code/quickstart/generator/InMemoryCodeGenerator.java](peach-component/peach-code/peach-code-quickstart/src/test/java/com/peach/code/quickstart/generator/InMemoryCodeGenerator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0569 | 72 | 复核 | `Private method validatePart has 1 direct uses and at most three code lines` | 保留提示，拒绝非法编码片段 |

### [peach-component/peach-email/peach-email-autoconfigure/src/test/java/com/peach/email/idempotency/EmailAtomicIdempotencyTest.java](peach-component/peach-email/peach-email-autoconfigure/src/test/java/com/peach/email/idempotency/EmailAtomicIdempotencyTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0657 | 152 | 复核 | `Private method message has 1 direct uses and at most three code lines` | 保留提示，构造独立测试样本 |

### [peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/sql/ExecutableSqlRenderer.java](peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/sql/ExecutableSqlRenderer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0745 | 145 | 复核 | `Private method indexOfLineEnd has 1 direct uses and at most three code lines` | 保留提示，处理注释延续到文本末尾的扫描边界 |
| PC-0746 | 150 | 复核 | `Private method indexOfBlockCommentEnd has 1 direct uses and at most three code lines` | 保留提示，处理注释延续到文本末尾的扫描边界 |

### [peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/sql/SqlTexts.java](peach-component/peach-mybatis/peach-mybatis-autoconfigure/src/main/java/com/peach/mybatis/sql/SqlTexts.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0750 | 59 | 复核 | `Private method indexOfLineEnd has 1 direct uses and at most three code lines` | 保留提示，处理注释延续到文本末尾的扫描边界 |
| PC-0751 | 64 | 复核 | `Private method indexOfBlockCommentEnd has 1 direct uses and at most three code lines` | 保留提示，处理注释延续到文本末尾的扫描边界 |

### [peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/messaging/MicrometerMqTraceContextPropagator.java](peach-component/peach-observability/peach-observability-autoconfigure/src/main/java/com/peach/observability/messaging/MicrometerMqTraceContextPropagator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0771 | 57 | 复核 | `Private method safeTopic has 1 direct uses and at most three code lines` | 保留提示，缺失主题使用稳定指标标签 |

### [peach-component/peach-scheduler/peach-scheduler-provider-quartz/src/main/java/com/peach/scheduler/quartz/QuartzSchedulingProvider.java](peach-component/peach-scheduler/peach-scheduler-provider-quartz/src/main/java/com/peach/scheduler/quartz/QuartzSchedulingProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-0900 | 246 | 复核 | `Private method triggerKey has 1 direct uses and at most three code lines` | 保留提示，保持触发器与任务的调度组一致 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/StorageTransferRequest.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/request/StorageTransferRequest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1018 | 135 | 复核 | `Private method sameBucket has 1 direct uses and at most three code lines` | 保留提示，规范化桶名后判断是否同桶 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/provider/MinioStorageProvider.java](peach-component/peach-storage/peach-store-autoconfigure/src/main/java/com/peach/storage/provider/MinioStorageProvider.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1112 | 469 | 复核 | `Private method toMinioParts has 1 direct uses and at most three code lines` | 保留提示，隔离供应商分片类型转换 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/request/StorageRequestValidationTest.java](peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/request/StorageRequestValidationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1149 | 42 | 复核 | `Private method buildDownloadWithBlankKey has 1 direct uses and at most three code lines` | 保留提示，独立失败样本供异常断言调用 |
| PC-1150 | 46 | 复核 | `Private method buildHeadWithEmptyKey has 1 direct uses and at most three code lines` | 保留提示，独立失败样本供异常断言调用 |
| PC-1151 | 57 | 复核 | `Private method buildUploadWithoutContent has 1 direct uses and at most three code lines` | 保留提示，独立失败样本供异常断言调用 |
| PC-1152 | 70 | 复核 | `Private method buildListWithZeroMaxKeys has 1 direct uses and at most three code lines` | 保留提示，独立失败样本供异常断言调用 |
| PC-1153 | 74 | 复核 | `Private method buildListWithBlankDelimiter has 1 direct uses and at most three code lines` | 保留提示，独立失败样本供异常断言调用 |

### [peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/storage/factory/StorageProviderFactoryValidationTest.java](peach-component/peach-storage/peach-store-autoconfigure/src/test/java/com/peach/storage/factory/StorageProviderFactoryValidationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1161 | 33 | 复核 | `Private method validateS3Factory has 1 direct uses and at most three code lines` | 保留提示，独立失败样本供异常断言调用 |
| PC-1162 | 37 | 复核 | `Private method validateCephFactory has 1 direct uses and at most three code lines` | 保留提示，独立失败样本供异常断言调用 |
| PC-1163 | 52 | 复核 | `Private method validateOssFactory has 1 direct uses and at most three code lines` | 保留提示，独立失败样本供异常断言调用 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/executor/DefaultVirtualExecutorService.java](peach-component/peach-virtual-thread/peach-virtual-thread-autoconfigure/src/main/java/com/peach/virtualthread/executor/DefaultVirtualExecutorService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1282 | 444 | 复核 | `Private method ensureAccepting has 1 direct uses and at most three code lines` | 保留提示，拒绝已停机执行器接收新任务 |

### [peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/runner/VirtualThreadDemoRunner.java](peach-component/peach-virtual-thread/peach-virtual-thread-quickstart/src/main/java/com/peach/virtualthread/quickstart/runner/VirtualThreadDemoRunner.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1364 | 75 | 复核 | `Private method isDatabaseVirtualThread has 1 direct uses and at most three code lines` | 保留提示，校验执行组线程命名约定 |

### [peach-fileservice/peach-fileservice-rest/src/main/java/com/peach/fileservice/rest/advice/GlobalExceptionHandler.java](peach-fileservice/peach-fileservice-rest/src/main/java/com/peach/fileservice/rest/advice/GlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1492 | 162 | 复核 | `Private method isHandlerMethodValidationException has 1 direct uses and at most three code lines` | 保留提示，区分框架方法校验异常 |
| PC-1493 | 167 | 复核 | `Private method isDataConflictException has 1 direct uses and at most three code lines` | 保留提示，识别数据冲突 |

### [peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/FileDomainServiceImpl.java](peach-fileservice/peach-fileservice-service/src/main/java/com/peach/fileservice/service/impl/FileDomainServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1585 | 169 | 复核 | `Private method resolveFileName has 1 direct uses and at most three code lines` | 保留提示，文件名缺失时提供回退 |
| PC-1586 | 655 | 复核 | `Private method requireActiveSession has 1 direct uses and at most three code lines` | 保留提示，组合归属与会话状态校验 |
| PC-1587 | 819 | 复核 | `Private method normalizePathSegment has 1 direct uses and at most three code lines` | 保留提示，规范化空值和非法路径片段 |
| PC-1588 | 865 | 复核 | `Private method fillCurrentOrg has 1 direct uses and at most three code lines` | 已改，单次转发或赋值已并入调用方 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/filter/GatewayIpWhitelistGlobalFilter.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/filter/GatewayIpWhitelistGlobalFilter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1713 | 113 | 复核 | `Private method unavailable has 1 direct uses and at most three code lines` | 已改，单次转发或赋值已并入调用方 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/filter/GatewayRateLimitGlobalFilter.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/filter/GatewayRateLimitGlobalFilter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1721 | 115 | 复核 | `Private method retryAfterSeconds has 1 direct uses and at most three code lines` | 保留提示，重试间隔回退与秒数换算 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitLuaScriptValidator.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitLuaScriptValidator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1764 | 300 | 复核 | `Private method isIdentifierStart has 1 direct uses and at most three code lines` | 保留提示，区分Lua首字符和后续字符限制 |
| PC-1765 | 304 | 复核 | `Private method isIdentifierPart has 1 direct uses and at most three code lines` | 保留提示，区分Lua首字符和后续字符限制 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitRemoteScriptAddressValidator.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitRemoteScriptAddressValidator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1785 | 200 | 复核 | `Private method isMetadataHost has 1 direct uses and at most three code lines` | 保留提示，远程脚本地址授权边界 |
| PC-1786 | 281 | 复核 | `Private method addressSiteLocalIpv6 has 1 direct uses and at most three code lines` | 保留提示，远程脚本地址授权边界 |
| PC-1787 | 294 | 复核 | `Private method validateCidr has 1 direct uses and at most three code lines` | 已改，单次转发或赋值已并入调用方 |
| PC-1788 | 298 | 复核 | `Private method matchesAnyCidr has 1 direct uses and at most three code lines` | 保留提示，远程脚本地址授权边界 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitScriptRepository.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/script/RateLimitScriptRepository.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1800 | 246 | 复核 | `Private method empty has 1 direct uses and at most three code lines` | 保留提示，明确无脚本的初始快照 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitEnforcementService.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitEnforcementService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1809 | 160 | 复核 | `Private method unavailableWhileScriptsNotReady has 1 direct uses and at most three code lines` | 保留提示，返回未就绪结果前记录策略指标 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitRuleRegistry.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/ratelimit/service/RateLimitRuleRegistry.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1842 | 198 | 复核 | `Private method isBroadRule has 1 direct uses and at most three code lines` | 保留提示，识别空路径与宽泛规则 |
| PC-1843 | 203 | 复核 | `Private method requiresWindow has 1 direct uses and at most three code lines` | 保留提示，区分需要时间窗口的算法 |

### [peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/security/GatewaySecurityEndpointMatcher.java](peach-gateway/peach-gateway-core/src/main/java/com/peach/gateway/core/security/GatewaySecurityEndpointMatcher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1871 | 52 | 复核 | `Private method methodMatches has 1 direct uses and at most three code lines` | 保留提示，公开端点及请求方法匹配边界 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/filter/GatewayRateLimitGlobalFilterTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/filter/GatewayRateLimitGlobalFilterTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1894 | 106 | 复核 | `Private method rule has 1 direct uses and at most three code lines` | 保留提示，构造独立测试样本 |

### [peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/RateLimitFoundationTest.java](peach-gateway/peach-gateway-core/src/test/java/com/peach/gateway/core/ratelimit/RateLimitFoundationTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-1906 | 172 | 复核 | `Private method uriRule has 1 direct uses and at most three code lines` | 保留提示，构造独立测试样本 |

### [peach-generator/peach-generator-rest/src/main/java/com/peach/generator/rest/advice/GlobalExceptionHandler.java](peach-generator/peach-generator-rest/src/main/java/com/peach/generator/rest/advice/GlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2052 | 162 | 复核 | `Private method isHandlerMethodValidationException has 1 direct uses and at most three code lines` | 保留提示，区分框架方法校验异常 |
| PC-2053 | 167 | 复核 | `Private method isDataConflictException has 1 direct uses and at most three code lines` | 保留提示，识别数据冲突 |

### [peach-message/peach-message-rest/src/main/java/com/peach/message/rest/advice/GlobalExceptionHandler.java](peach-message/peach-message-rest/src/main/java/com/peach/message/rest/advice/GlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2095 | 162 | 复核 | `Private method isHandlerMethodValidationException has 1 direct uses and at most three code lines` | 保留提示，区分框架方法校验异常 |
| PC-2096 | 167 | 复核 | `Private method isDataConflictException has 1 direct uses and at most three code lines` | 保留提示，识别数据冲突 |

### [peach-message/peach-message-service/src/main/java/com/peach/message/service/impl/MessageServiceImpl.java](peach-message/peach-message-service/src/main/java/com/peach/message/service/impl/MessageServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2112 | 323 | 复核 | `Private method fillCurrentOrg has 1 direct uses and at most three code lines` | 已改，单次转发或赋值已并入调用方 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachFeignFallbackSupport.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachFeignFallbackSupport.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2206 | 69 | 复核 | `Private method resolveCause has 1 direct uses and at most three code lines` | 保留提示，异常原因缺失时使用稳定分类 |

### [peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachFeignFallbackValidator.java](peach-middleware/peach-openfeign/peach-openfeign-autoconfigure/src/main/java/com/peach/openfeign/support/PeachFeignFallbackValidator.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2210 | 129 | 复核 | `Private method hasFallback has 1 direct uses and at most three code lines` | 保留提示，同时识别降级类型与工厂 |

### [peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/listener/CacheMessage.java](peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/listener/CacheMessage.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2267 | 23 | 复核 | `Private method writeReplace has 0 direct uses and at most three code lines` | 保留提示，Java序列化回调隔离业务键 |
| PC-2268 | 40 | 复核 | `Private method readResolve has 0 direct uses and at most three code lines` | 保留提示，Java序列化回调隔离业务键 |

### [peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/manager/MultiCache.java](peach-middleware/peach-redis/peach-redis-multicache-autoconfigure/src/main/java/com/peach/redis/manager/MultiCache.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2276 | 43 | 复核 | `Private method localLockFor has 1 direct uses and at most three code lines` | 保留提示，将可能为负的散列值映射到锁分片 |

### [peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/tool/quickstart/RedisToolCapabilityTest.java](peach-middleware/peach-redis/peach-redis-quickstart/src/test/java/com/peach/redis/tool/quickstart/RedisToolCapabilityTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2400 | 170 | 复核 | `Private method redisDaoTemplate has 1 direct uses and at most three code lines` | 已改，单次转发或赋值已并入调用方 |

### [peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/main/java/com/peach/redis/stream/autoconfigure/RedisStreamAutoConfiguration.java](peach-middleware/peach-redis/peach-redis-stream-autoconfigure/src/main/java/com/peach/redis/stream/autoconfigure/RedisStreamAutoConfiguration.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2426 | 162 | 复核 | `Private method checkConsumerType has 1 direct uses and at most three code lines` | 保留提示，校验消费模式或发布通道 |

### [peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/main/java/com/peach/redis/tool/RedisDaoImpl.java](peach-middleware/peach-redis/peach-redis-tool-autoconfigure/src/main/java/com/peach/redis/tool/RedisDaoImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2453 | 925 | 复核 | `Private method validateChannel has 1 direct uses and at most three code lines` | 保留提示，校验消费模式或发布通道 |

### [peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/core/SegmentedBloomFilterService.java](peach-middleware/peach-redission/peach-redission-bloomfilter-autoconfigure/src/main/java/com/peach/redis/bloom/core/SegmentedBloomFilterService.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2507 | 207 | 复核 | `Private method afterAdd has 1 direct uses and at most three code lines` | 保留提示，写入计数后再判断分段扩容 |

### [peach-middleware/peach-redission/peach-redission-common/src/main/java/com/peach/redission/common/SpelParse.java](peach-middleware/peach-redission/peach-redission-common/src/main/java/com/peach/redission/common/SpelParse.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2564 | 31 | 复核 | `Private method init has 1 direct uses and at most three code lines` | 已改，单次转发或赋值已并入调用方 |

### [peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/distributedlock/quickstart/example/InventoryTemplateLockExample.java](peach-middleware/peach-redission/peach-redission-quickstart/src/main/java/com/peach/redission/distributedlock/quickstart/example/InventoryTemplateLockExample.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2645 | 111 | 复核 | `Private method isLockAcquisitionFailure has 1 direct uses and at most three code lines` | 保留提示，区分取锁失败与业务失败 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/InMemoryMqOutboxStore.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/outbox/InMemoryMqOutboxStore.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2882 | 239 | 复核 | `Private method ready has 1 direct uses and at most three code lines` | 保留提示，判断待发状态和下次投递时间 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/producer/RocketMqPublisher.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/producer/RocketMqPublisher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2909 | 301 | 复核 | `Private method resolveVersion has 1 direct uses and at most three code lines` | 保留提示，消息版本与缺省值处理 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/transaction/RocketMqTransactionMessageProducer.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/main/java/com/peach/rocket/transaction/RocketMqTransactionMessageProducer.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2948 | 403 | 复核 | `Private method resolveVersion has 1 direct uses and at most three code lines` | 保留提示，消息版本与缺省值处理 |
| PC-2949 | 546 | 复核 | `Private method execute has 1 direct uses and at most three code lines` | 保留提示，隔离事务执行和回查的泛型适配 |
| PC-2950 | 557 | 复核 | `Private method check has 1 direct uses and at most three code lines` | 保留提示，隔离事务执行和回查的泛型适配 |

### [peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/idempotent/InMemoryMqIdempotentStoreTest.java](peach-middleware/peach-rocket/peach-rocket-autoconfigure/src/test/java/com/peach/rocket/idempotent/InMemoryMqIdempotentStoreTest.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-2985 | 57 | 复核 | `Private method context has 1 direct uses and at most three code lines` | 保留提示，构造独立测试样本 |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/filter/UserContextFilter.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/filter/UserContextFilter.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3179 | 103 | 复核 | `Private method isPublic has 1 direct uses and at most three code lines` | 保留提示，公开端点及请求方法匹配边界 |

### [peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/security/SatokenEndpointMatcher.java](peach-middleware/peach-satoken/peach-satoken-autoconfigure/src/main/java/com/peach/satoken/security/SatokenEndpointMatcher.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3182 | 54 | 复核 | `Private method methodMatches has 1 direct uses and at most three code lines` | 保留提示，公开端点及请求方法匹配边界 |

### [peach-monitor/peach-monitor-rest/src/main/java/com/peach/monitor/rest/advice/GlobalExceptionHandler.java](peach-monitor/peach-monitor-rest/src/main/java/com/peach/monitor/rest/advice/GlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3229 | 162 | 复核 | `Private method isHandlerMethodValidationException has 1 direct uses and at most three code lines` | 保留提示，区分框架方法校验异常 |
| PC-3230 | 167 | 复核 | `Private method isDataConflictException has 1 direct uses and at most three code lines` | 保留提示，识别数据冲突 |

### [peach-scheduled/peach-scheduled-rest/src/main/java/com/peach/scheduled/rest/advice/GlobalExceptionHandler.java](peach-scheduled/peach-scheduled-rest/src/main/java/com/peach/scheduled/rest/advice/GlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3328 | 162 | 复核 | `Private method isHandlerMethodValidationException has 1 direct uses and at most three code lines` | 保留提示，区分框架方法校验异常 |
| PC-3329 | 167 | 复核 | `Private method isDataConflictException has 1 direct uses and at most three code lines` | 保留提示，识别数据冲突 |

### [peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/impl/SchedulerExecutionServiceImpl.java](peach-scheduled/peach-scheduled-service/src/main/java/com/peach/scheduler/service/impl/SchedulerExecutionServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3398 | 218 | 复核 | `Private method isTerminal has 1 direct uses and at most three code lines` | 保留提示，明确调度执行的终态集合 |

### [peach-setting/peach-setting-rest/src/main/java/com/peach/setting/rest/advice/GlobalExceptionHandler.java](peach-setting/peach-setting-rest/src/main/java/com/peach/setting/rest/advice/GlobalExceptionHandler.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3547 | 162 | 复核 | `Private method isHandlerMethodValidationException has 1 direct uses and at most three code lines` | 保留提示，区分框架方法校验异常 |
| PC-3548 | 167 | 复核 | `Private method isDataConflictException has 1 direct uses and at most three code lines` | 保留提示，识别数据冲突 |

### [peach-setting/peach-setting-service/src/main/java/com/peach/setting/service/impl/IpWhitelistServiceImpl.java](peach-setting/peach-setting-service/src/main/java/com/peach/setting/service/impl/IpWhitelistServiceImpl.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3558 | 131 | 复核 | `Private method fillCurrentOrg has 1 direct uses and at most three code lines` | 保留提示，校验平台身份后收窄配置范围 |

### [peach-setting/peach-setting-service/src/main/java/com/peach/setting/service/support/SettingVersionCache.java](peach-setting/peach-setting-service/src/main/java/com/peach/setting/service/support/SettingVersionCache.java)

| 编号 | 原行 | 等级 | 定位与说明 | 处置 |
| --- | ---: | --- | --- | --- |
| PC-3571 | 60 | 复核 | `Private method invalidate has 1 direct uses and at most three code lines` | 保留提示，同步清空版本缓存，保留锁边界 |
