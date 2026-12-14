# Vue 业务接入样例

## 现有请求封装与返回类型

以下结构来自 peach-cloud-front/src/api/auth.ts。http 与 unwrapApiResponse 来自同目录 http.ts，类型来自 src/types/auth。

```typescript
import http, { unwrapApiResponse } from './http'
import type { ApiResponse, LoginInitInfo } from '../types/auth'

export async function initLogin(): Promise<LoginInitInfo> {
  const { data } = await http.post<ApiResponse<LoginInitInfo>>('/auth/init')
  return unwrapApiResponse(data, '初始化登录环境失败', { requireData: true })
}
```

新增接口沿当前 API 契约选择请求类型、响应类型与 requireData。页面调用 API 函数，开始动作时设置 loading，finally 恢复，catch 使用现有反馈组件处理错误。成功后更新仍属于当前页面或身份的数据。

## 细化场景

| 场景 | 联动内容 |
| --- | --- |
| 新受控页面 | src/views 页面、后端菜单/路由、组件白名单与权限数据 |
| 表单提交 | model/rules、DTO 类型、API、loading 与字段错误 |
| 页面查询 | 就地管理筛选、分页和请求结果，按需处理过期响应 |
| 跨页状态 | 当前 Pinia action 与身份切换清理 |
| 注销或切换身份 | 会话、动态路由与权限同步清理 |

## 列表查询、过期响应与卸载

以下根据 src/views/log/login/index.vue 和 src/api/login-log.ts 改写，放在该页面的 script setup 中。导入 Vue 的 onBeforeUnmount/reactive/ref，以及实际 API fetchLoginLogs、类型 LoginLog/LoginLogQuery；API 模块路径按页面位置解析。本片段管理列表状态，模板绑定 rows/total/loading/errorMessage，错误必须在页面可见，不能只吞掉异常。

```typescript
import { onBeforeUnmount, reactive, ref } from 'vue'
import { fetchLoginLogs, type LoginLog, type LoginLogQuery } from '../../../api/login-log'

const query = reactive<LoginLogQuery>({
  pageNum: 1,
  pageSize: 20,
  scope: 'ORG',
  account: '',
  ipAddress: '',
})
const rows = ref<LoginLog[]>([])
const total = ref(0)
const loading = ref(false)
const errorMessage = ref('')
let request: AbortController | undefined
let disposed = false

async function load(): Promise<void> {
  request?.abort()
  const current = new AbortController()
  request = current
  loading.value = true
  errorMessage.value = ''
  rows.value = []
  total.value = 0
  try {
    const page = await fetchLoginLogs({ ...query }, current.signal)
    if (disposed || current.signal.aborted || request !== current) return
    rows.value = page.list ?? page.result ?? []
    total.value = page.total ?? page.topTotal ?? 0
  } catch (error: unknown) {
    if (!disposed && !current.signal.aborted && request === current) {
      errorMessage.value = error instanceof Error ? error.message : '加载登录日志失败'
    }
  } finally {
    if (!disposed && request === current) loading.value = false
  }
}

onBeforeUnmount(() => {
  disposed = true
  request?.abort()
})
```

加载、搜索和分页事件调用 load，页码与筛选沿当前页面契约更新；空列表与错误分开呈现。list/result、total/topTotal 是当前 PageResult 的兼容结构，新增 API 应依据真实响应选择字段，不能把兼容回退复制为所有接口的固定规则。此处保留当前登录日志 API 的 scope，不能向其他列表硬塞该参数。组件卸载后不再写状态，新请求也不会被旧请求的 finally 关闭 loading。

表单提交与列表查询不同：提交前校验、进行中禁止重复提交，服务端失败保留可编辑内容；中止前端请求不代表后端写入回滚，不照搬“新查询取消旧查询”实现重复写入。沿用现有认证和业务码解包，不在页面另建 HTTP 客户端或手动拼接认证头。

## 提交期间禁用重复操作

以下放在 Vue 页面的 `script setup` 中，`ref` 来自 Vue。`validateForm`、`saveRole`、`showSaveError` 和 `closeEditor` 是业务占位函数，分别接入当前表单校验、统一 API、反馈组件和页面状态。API 函数约定业务失败时抛出异常。

```typescript
const submitting = ref(false)

async function handleSubmit(): Promise<void> {
  if (submitting.value) return
  submitting.value = true
  try {
    if (!(await validateForm())) return
    await saveRole()
    closeEditor()
  } catch (error: unknown) {
    showSaveError(error)
  } finally {
    submitting.value = false
  }
}
```

提交按钮绑定 `submitting` 的加载和禁用状态。表单未通过时保留现有字段提示，保存失败时保留编辑内容。校验开始前先锁定提交状态，避免连点触发两次异步校验和保存。重试可能跨页面或客户端时，服务端按实际命令契约控制重复写入。
