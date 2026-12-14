---
name: using-peach-front
description: 在 Peach Vue 前端新增页面、对接接口、处理表单或共享状态、接入菜单与路由权限时使用。
---

# Peach 前端

## 接入起点

先定位相邻页面的接口与权限，再按动作选样例。[列表查询](references/patterns.md#列表查询过期响应与卸载)处理过期响应，[表单提交](references/patterns.md#提交期间禁用重复操作)处理重复写入与失败后的编辑状态。

从现有相邻页面定位 API 封装、请求入口和权限约定。新增受控页面时同时核对后端路由数据、组件标识与前端映射。

## 按场景选择入口

| 当前目标 | 只读所需规范 / 容易忽略的边界 |
| --- | --- |
| 页面目录、命名 | [结构与命名](references/structure-and-naming.md) 对应条目 |
| 动态路由、权限、Axios | [路由与权限](references/routing-and-permissions.md)；组件标识只能进入本地白名单 |
| Vue/TypeScript/Pinia 编码 | [编码风格](references/coding-style.md) 对应章节，不全文加载无关规则 |
| 纯类型/API/Store 修复 | 保持现有 UI，不加载设计工作流 |
| 确有视觉/交互设计缺口 | 再按目标选择 UX 或 token 资料，不换成参考 Skill 的 UI 技术栈 |

先读相关规范，再核对 `package.json` 与当前模块合规实现。

## 核心不变量

- 页面采用 `src/views/<module>/<page>/index.vue`；不要重新引入扁平 `*View.vue` 风格。
- 后端是业务菜单、路由和资源权限事实源；前端只维护启动所需最小静态路由。
- 后端组件标识必须映射到 `import.meta.glob` 等本地白名单，禁止任意动态模块执行。
- Axios 统一入口和错误归一化；Pinia 只保存真实跨页面/持久化状态。
- 不以 `any`、非空断言、ignore 指令隐藏边界类型问题。
- UI 行为同时考虑 loading、empty、error、disabled、permission、responsive 和 keyboard/focus。

视觉/交互重设计沿项目现有组件、样式和 token 规范；确有知识缺口时才使用当前可用的设计能力，不引用已删除的 Skill。纯 API、类型、Store、权限、构建修复不展开设计工作流。

## 使用后增量自查

- [ ] 沿本次页面到 API、响应解包、DTO 类型和后端接口检查输入/返回契约；错误经过项目统一入口，不以 any、断言或 ignore 隐藏问题。
- [ ] 新增受控页面同时核对菜单/路由、组件白名单和权限；身份/机构切换清理真实共享状态，不把服务端路由当任意执行路径。
- [ ] 检查提交与查询的 loading、重复动作、finally 恢复、错误可见性；涉及异步列表时核对过期响应及卸载后更新。
- [ ] 复核本次 UI 的 empty/error/disabled/permission、响应式及键盘/焦点行为；纯 API 修改不扩展视觉重设计。
- [ ] 技术说明放在 `peach-cloud-front` 的 README，并同步导航和路径；未授权时不运行 npm、服务或 E2E。
