# SaaS 权限重构交付与接入

对应 [Issue #273](https://github.com/Ryan-Guizhou/peach-cloud/issues/273)。原始规划以平台治理、真实租户、统一身份、组织范围、同路径行/字段许可、可靠开通及单前端闭环为方向，分 P0–P9，包含 T01–T44 验收场景。

本文记录源码交付状态，不代表验收通过。依用户本次交付约定，没有启动服务、运行 Maven/npm、统一验证入口、CI、数据库迁移或 T01–T44 验收；这些检查由用户后续执行。

## 已有基础与本次补全

本次续作基于集成分支 `release_20261201_saas_auth@097140e2`，最终面向 `main` 的同一个 PR 还包含该分支之前的改造提交。

| 范围 | 续作前已有基础 | 本次补全的源码闭环 |
| --- | --- | --- |
| 身份 | 密码哈希、RSA 认证、上下文选择票据、账号版本 | 邀请账号本人激活、可靠通知、找回密码、本人联系方式验证与独立 HMAC 登录索引、安全设置页面 |
| 平台 | 受保护超管、租户治理与部分目录接口 | 普通平台角色及指定租户治理范围、全局导航编辑、敏感能力和字段的显式任命页面 |
| 租户成员 | 初始 OWNER 邀请 | 普通成员邀请/接受/重发/停启、工作联系方式、机构归属、租户管理员任免、末位保护 |
| 权限引擎 | 基础 TENANT_ADMIN 授权路径、租户能力上限 | 普通稳定角色分配、数据范围、同路径字段许可、委派包含关系、独立 REVEAL 和同步审计 |
| 开通与组织 | 初始化任务骨架、本地根/角色与 OWNER 流程 | 真实 SETTING/CODE_RULE/MODULE_CHECK/ACTIVATE、机构移动预览与确认、模式管理、企业资料 |
| 撤销与调用 | 账号版本、网关基础校验 | 持久全局/租户修订与恢复、逐 Token 快照、到期关闭、Servlet 独立鉴权、用途/目标绑定的服务签名 |
| 下游 | 文件、消息、字典等既有业务 | 文件所有权与同范围列表/COUNT、分片和 URL 约束、全局头像与补偿、消息接收隔离、配置/IP 策略域隔离、编码命名空间 |
| 交付数据 | 历史目录和初始化数据 | 可重生成系统目录、无固定凭证的平台引导、隔离双租户待开通样本、增量迁移参考、SQL 镜像同步 |

主要入口：`AccountSecurityService`、`MemberService`、`PlatformRoleService`、`RolePolicyService`、`DataAuthorizationService`、`TenantInitializationService`、`AuthorizationChangeService`；前端分别位于 `system/member`、`system/platform-member`、`system/platform-catalog`、`system/role`、`system/tenant-profile`。

## 授权与撤销

```mermaid
flowchart LR
  A[本人凭证验证] --> B[一次性上下文选择]
  B --> C[真实平台或租户成员]
  C --> D[逐 Token API/按钮/导航快照]
  D --> E[网关校验版本与到期]
  E --> F[业务服务恢复可信上下文]
  F --> G[同角色路径的操作与记录范围]
  G --> H[同路径字段许可及同步审计]
  I[授权变更] --> J[数据库修订锁与 Redis BLOCKED]
  J --> K[事务提交或回滚]
  K --> L[持久真源恢复新世代]
  L --> E
```

平台超管不具备客户业务数据读取权。租户管理员的普通能力受租户开通上限约束；FIELD、REVEAL、存储浏览等敏感资源不能通过普通管理流程获得。初次敏感任命需要独立平台权限、明确目标角色/接收成员、授权依据和有效期，不能任命操作者自身或给已绑定操作者的角色提权。

数据策略只接受注册业务和操作，支持 TENANT_ALL、ORG、ORG_AND_CHILDREN、SELF，以及注册的 CUSTOM/ORG_SET。功能、API、记录范围、字段许可不能在不同角色路径之间拼接。普通目录只展示允许字段的掩码；明文读取为独立 REVEAL，先持久审计再响应，并使用 `Cache-Control: no-store`。

快照有效期最多 15 分钟，且不超过编译时已知授权最早到期时间；过期需要重新认证。数据库修订为撤销真源，Redis 丢键、BLOCKED、世代不一致或恢复未完成均拒绝。授权变更会使对应租户或全局的旧快照失效，操作完成后当前操作者也可能需要重新登录。没有自动降级到共享用户权限集合。

`NONE` 模式无需业务机构；技术根仅供内部树结构使用。管理员任免只能由真实有效租户管理员调用，租户修订锁覆盖任免和末位检查，不能通过普通角色工作区修改系统角色。

## 配置与外部依赖

所有密钥由部署侧提供。不要把实际值写进仓库或命令行历史。

| 配置 | 用途 |
| --- | --- |
| `PEACH_COMMON_ENCRYPT_AES_KEY` | 字段/存储密钥加密，16/24/32 字节或 `base64:` 编码；不再回退到构件内默认值 |
| `PEACH_COMMON_ENCRYPT_AES_KEY_ID` | 当前密钥标识，默认 `primary`；旧版本使用对应 `PEACH_COMMON_ENCRYPT_AES_KEY_<ID>` |
| `PEACH_COMMON_ENCRYPT_LEGACY_READ_UNTIL` | 可选旧密文限时读取窗口，格式 `yyyy-MM-dd HH:mm:ss`；不允许原值回退 |
| `PEACH_AUTH_IDENTITY_HMAC_KEY` | 独立 Base64 HMAC 密钥，至少 32 字节；用于已验证登录索引和挑战绑定 |
| `PEACH_SERVICE_SIGNING_KEY` | 当前发起服务的 Base64 签名密钥，至少 32 字节 |
| `PEACH_AUTH_SERVICE_VERIFY_KEY` | 接收服务验证 peach-auth 调用的对应密钥 |
| `PEACH_AUTHORIZATION_URL` | 下游权限编译地址，默认 `http://peach-auth:18081/auth/authorization/evaluate` |
| `PEACH_AUTH_IDENTITY_EMAIL_FROM` | 已配置邮件服务使用的发件人 |
| `PEACH_AUTH_IDENTITY_APPLICATION_URL` | 邀请邮件指向的 HTTPS 应用根地址，不能包含认证秘密或查询参数 |
| `PEACH_AUTH_IDENTITY_SMS_ENDPOINT` / `PEACH_AUTH_IDENTITY_SMS_TOKEN` | 可选受控 HTTPS 短信提供方；未配置不伪造短信发送成功 |
| `PEACH_IDENTITY_STORAGE_PROVIDER` | 明确指定全局头像存储 Provider，不从当前客户租户推导 |

字段加密、登录索引及服务签名密钥必须独立。身份服务启动时检查关键密钥。版本密文使用随机 AES-GCM 和密钥标识；旧密文仅在明确维护窗口读取，未知格式及解密失败均拒绝。历史明文联系方式不自动验证，不自动填充登录索引；历史存储明文密钥及未加密扩展配置需维护人员重新录入。存储扩展配置整体加密，展示接口不回传密钥、访问凭据或扩展原文；编辑时未提供这些值则保留现值。

服务调用仅限显式内部端点，签名绑定调用方、接收方、动作、目标、HTTP 方法、完整路径、时间、随机数和请求体摘要。用户透传 Header 不能建立服务身份。动作授权位于 `peach.internal-service.actions.<caller>`，接收方校验密钥位于 `keys.<caller>`。普通 `/file/internal` 文件接口仍是用户业务入口。

邮件依赖已有 EmailSendService 的真实 Provider；文件依赖真实 Storage Provider；开通检查依赖 setting/file/message 及已启用模块的真实就绪检查。未配置或不可用会失败/重试，不能把任务标为成功。

## 新库初始化与预置数据

生成器只写本地文件，不连接数据库：

```bash
node scripts/generate-saas-initial-data.mjs
node scripts/sync-database-sql.mjs
```

系统目录为 35 个功能、308 个资源，含 API/按钮/FIELD、全局菜单路由、系统角色模板、编码水位/已签发账本、公开登录展示配置和真实调度处理器配置。`sql/INIT.sql` 不包含客户租户、演示账号、密码、联系人或自动成员授权。两份聚合 schema 和部署 INIT 由同步脚本维护。

新库按现有 V1 入口加载 schema 和 INIT 后，在受控终端通过环境提供 `PEACH_BOOTSTRAP_USER_CODE`、可选 `PEACH_BOOTSTRAP_USER_NAME`、`PEACH_BOOTSTRAP_PASSWORD`，执行：

```bash
node scripts/prepare-platform-bootstrap.mjs
```

输出为 gitignored `runtime/bootstrap/platform-account.sql`，使用随机盐 PBKDF2，密码至少 12 个字符且最多 62 个 UTF-8 字节。脚本不打印密码或哈希、不连接数据库。人工审阅后只在受控环境执行；已有平台成员时拒绝再次引导。现有账号的受控任命另见 `sql/manual/bootstrap_platform_super_admin.sql`。生成文件含认证数据，应按秘密文件处理。

可选隔离开发库样本：提供现有全局账号 ID `PEACH_FIXTURE_OWNER_A_ID`、`PEACH_FIXTURE_OWNER_B_ID` 及独立平台操作者 ID `PEACH_FIXTURE_OPERATOR_ID`，执行 `node scripts/prepare-saas-fixtures.mjs`。生成 `runtime/bootstrap/saas-fixtures.sql`，只登记 NONE/TREE 两个待开通租户、OWNER 邀请及全部初始化步骤。账号本人仍须登录接受；真实初始化及能力检查未完成前不会激活，重复租户编码会事务失败。该脚本未执行，SQL 未导入。机构、普通成员和权限使用产品入口继续配置，避免种子绕开业务规则。

## 存量升级边界

不要在存量库重复执行新库 INIT，不要覆盖已有 Flyway V1 校验和，不执行 clean/repair、截断 ID、重置编码水位或自动升级旧管理员。

本次新增迁移参考按依赖顺序：

1. 现有分支此前的 v1 基础迁移。
2. `v1_authorization_policy_lifecycle.sql`。
3. `v1_identity_verification_and_member_delivery.sql`。
4. `v1_tenant_provisioning_and_config_scopes.sql`。
5. `v1_notice_authorization_and_read_confirmation.sql`。
6. `v1_security_revision_file_and_domains.sql`。

这些是人工维护窗口执行的参考 SQL，没有自动挂载执行。本次未执行迁移演练。新增列/索引检查 information_schema；重复业务唯一键保留失败，需人工核对，不能删除冲突记录“修复”。新增存储/IP 域列在迁移阶段允许 NULL，只为已有真实租户回填；未知旧记录保持不可见，平台归属必须人工确认后分类。历史文件 OWNER_ID 不按创建人猜测，SELF 不会因此获得旧文件；已批准的租户范围许可仍按原记录归属计算。

存量目录必须先对照稳定业务 ID、功能码、API key 和语义映射做差异审阅，再选择性接入新目录；生成的 INIT 只适用于新库，不能直接当作生产目录合并脚本。已加密字段换钥需要保留历史 key-id 对应密钥，登录 HMAC 换钥需要维护窗口重新验证/重建索引，不能静默覆盖。版本快照协议同批发布 auth、gateway 和下游，旧 Token 不能继续使用。

## T01–T44 源码证据与待验收范围

以下全部是待用户执行的验收项，均未标记通过。文件名对应本分支中的实现入口；真实依赖、并发、异常和部署行为仍需运行证明。

| 场景 | 源码入口 / 后续验收重点 |
| --- | --- |
| T01–T04 | PlatformMemberService、UserServiceImpl、LoginTicketService；平台无虚拟租户、NONE、选择票据一次消费 |
| T05–T08 | PasswordCredentialSupport、AccountSecurityService、SensitiveFieldCipher、VersionedSecretCipher；真实错误凭证、坏密文与缺少密钥 |
| T09–T11 | TenantLoginAvailability、GatewayTokenContextResolver、前端 http/Pinia 上下文；停用、双设备、切换迟到响应 |
| T12–T16 | AuthResourceDao、AuthorizationDao、RolePolicyService、TenantCapabilityService；上限、同路径、到期和委派 |
| T17 | MemberService.administrator/status、PlatformMemberService；末位管理员并发任免/停用 |
| T18–T20 | DataAuthorizationService、AuthorizationPath、TenantMemberDao、FileRecordDao、SettingScope；跨租户主键、平级/子树/SELF/CUSTOM |
| T21–T23 | OrganizationLifecycleService、RolePolicyService；移动版本确认、环路、深度和逐操作范围 |
| T24–T29 | AuthorizationDao.fields、DataAuthorization.fieldMode、MemberService.reveal、RolePolicyService.appointFields；字段与记录同路径、默认掩码、自我及间接提权 |
| T30–T33 | AuthorizationChangeService/Recovery、AuthorizationWriteGuard、GatewayAuthorizationGlobalFilter、UserContextFilter、TrustedServiceFilter；丢键、故障、乱序、直连与伪造请求 |
| T34 | FileDomainServiceImpl、IdentityAvatarService；真实对象、分片、所有者、URL 到期；已发出的对象 URL 到期前不能即时收回 |
| T35 | MessageServiceImpl、NoticeServiceImpl、SettingScope、CodeRuleService；接收人、域配置、阅读确认和命名空间 |
| T36 | TenantInitializationService、TenantProvisioningService、TenantModuleReadiness；真实开通、租约、幂等及失败不激活 |
| T37 | UserProfileServiceImpl、AvatarCleanupService；资料锁、补偿、候选重核与外部删除失败 |
| T38 | sql 单表/V1/INIT、生成器和迁移参考；MySQL 5.7 新库、重复启动及错误历史，尚无实际执行证据 |
| T39 | AccountChallengeDelivery、SecurityAuditService、各 DTO/VO 安全投影；还需运行环境日志、Feign/SQL 日志实际检查 |
| T40–T41 | member/role/platform-member/platform-catalog/tenant-profile 页面、权限快照与旧 API 兼容入口；构建和完整交互待执行 |
| T42 | v1 迁移参考及人工域/密钥/目录分类；真实存量有效权限差异演练待执行 |
| T43 | 同范围列表/COUNT、当前接收人、文件所有权、显式原始存储浏览权限、后台补偿；首期不提供敏感明文批量导出，仍需完整下游验收 |
| T44 | AuthLogServiceImpl、LoginLogService、UserOperLogServiceImpl、安全审计与保留任务；跨域查询、保留和清理待执行 |

按用户约定，本轮实际执行的仅为源码取证/审阅、目录生成和 SQL 文件同步。没有把这些操作写成编译、测试、安全验收或发布成功。后续按仓库统一入口、JDK 21 Maven、前端测试/构建、MySQL 5.7/Redis 3.x 与真实网关执行完整检查；发现问题应修复后验证最终 HEAD。PR 不代表允许合并或发布。
