<script setup lang="ts">
import { computed, onBeforeUnmount, ref } from 'vue'
import { message, Modal } from 'ant-design-vue'
import http, { unwrapApiResponse } from '../../../api/http'
import type { ApiResponse } from '../../../types/auth'
import type { DataPolicy, FieldPolicy, PolicyWorkspace } from '../../../api/role-policies'
import { usePermission } from '../../../composables/usePermission'

const { hasPermission } = usePermission()
const target = ref('')
const workspace = ref<PolicyWorkspace>()
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const reference = ref('')
const expiresAt = ref('')
const resourceIds = ref('')
const dataRows = ref<DataPolicy[]>([])
const fieldRows = ref<FieldPolicy[]>([])
let request: AbortController | undefined
const options = (items: string[]) => items.map(value => ({ value, label: value }))
const businesses = computed(() => Object.keys(workspace.value?.fields ?? {}).filter(key => (workspace.value?.fields[key]?.length ?? 0) > 0))
const operations = (business: string) => options(Object.keys(workspace.value?.operations[business] ?? {}))
const fields = (business: string) => options(workspace.value?.fields[business] ?? [])

async function load() {
  request?.abort()
  workspace.value = undefined
  error.value = ''
  if (!target.value.trim() || !hasPermission('platformField:appoint')) return
  const current = new AbortController()
  request = current
  loading.value = true
  try {
    const { data } = await http.get<ApiResponse<PolicyWorkspace>>('/auth/platform/field/workspace', { params: { roleId: target.value.trim() }, signal: current.signal })
    if (current.signal.aborted) return
    const result = unwrapApiResponse(data, '加载任命目标失败', { requireData: true })
    workspace.value = result
    dataRows.value = result.dataPolicies.map(row => ({ ...row, organizationIds: [...(row.organizationIds ?? [])] }))
    fieldRows.value = result.fieldPolicies.map(row => ({ ...row }))
  } catch (cause: unknown) {
    if (!current.signal.aborted) error.value = cause instanceof Error ? cause.message : '加载任命目标失败'
  } finally {
    if (request === current) loading.value = false
  }
}

function submit(kind: 'fields' | 'capabilities') {
  const current = workspace.value
  if (!current || saving.value || !/^[A-Za-z0-9_.:-]{1,100}$/.test(reference.value)
    || !/^\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}$/.test(expiresAt.value)) {
    message.error('先加载目标角色，并填写确认依据编号和到期时间')
    return
  }
  Modal.confirm({ title: '确认限时敏感任命', content: '仅为租户确认的角色成员授予已开通能力；该操作会记录同步安全审计，受影响成员需要重新认证。',
    okText: '确认任命', cancelText: '取消', async onOk() {
      saving.value = true
      try {
        const body = kind === 'fields'
          ? { roleId: current.role.roleId, version: current.role.version, authorizationReference: reference.value,
              dataPolicies: dataRows.value, fieldPolicies: fieldRows.value.map(row => ({ ...row, endTime: expiresAt.value })) }
          : { roleId: current.role.roleId, version: current.role.version, authorizationReference: reference.value,
              resourceIds: resourceIds.value.split(/[\s,]+/).filter(Boolean), endTime: expiresAt.value }
        const endpoint = kind === 'fields' ? '/auth/platform/field/appoint' : '/auth/platform/capability/appoint'
        const { data } = await http.post<ApiResponse<void>>(endpoint, body)
        unwrapApiResponse(data, '敏感任命失败')
        workspace.value = undefined
        message.success('敏感任命已保存，请重新认证后查看最新权限')
      } catch (cause: unknown) {
        message.error(cause instanceof Error ? cause.message : '敏感任命失败')
      } finally { saving.value = false }
    },
  })
}
onBeforeUnmount(() => request?.abort())
</script>

<template>
  <a-card v-if="hasPermission('platformField:appoint')" title="受保护的敏感权限任命" class="admin-page-card">
    <a-alert type="warning" show-icon message="先在目标租户显式开通敏感上限，再按租户确认名单任命。平台身份不会因此取得客户数据读取权；不能给自己或自己可取得的角色增加敏感权限。" />
    <a-space wrap>
      <a-input v-model:value="target" aria-label="租户确认的普通角色ID" placeholder="目标租户普通角色 ID" :maxlength="32" :disabled="saving" />
      <a-button :loading="loading" :disabled="saving || !target.trim()" @click="load">加载目标及确认名单</a-button>
    </a-space>
    <a-alert v-if="error" type="error" :message="error" />
    <a-form v-if="workspace" layout="vertical">
      <p>目标租户：{{ workspace.role.tenantId }}；角色：{{ workspace.role.roleName }}；已分配成员：{{ workspace.assignments.map(row => row.userId).join('、') || '无，任命将被拒绝' }}</p>
      <a-form-item label="租户确认依据编号" required><a-input v-model:value="reference" :maxlength="100" :disabled="saving" placeholder="仅填写工单/确认编号，不填写联系方式或客户数据" /></a-form-item>
      <a-form-item label="到期时间" required><a-input v-model:value="expiresAt" :disabled="saving" placeholder="yyyy-MM-dd HH:mm:ss" /></a-form-item>
      <a-tabs>
        <a-tab-pane key="fields" tab="数据范围与字段许可">
          <p>提交完整策略集合；撤销一行会停止该角色对应的许可。</p>
          <a-space v-for="(row, index) in dataRows" :key="index" wrap>
            <a-select v-model:value="row.businessCode" :options="options(businesses)" aria-label="数据对象" :disabled="saving" />
            <a-select v-model:value="row.operationCode" :options="operations(row.businessCode)" aria-label="数据操作" :disabled="saving" />
            <a-select v-model:value="row.dataScope" :options="options(['TENANT_ALL', 'ORG', 'ORG_AND_CHILDREN', 'SELF'])" aria-label="数据范围" :disabled="saving" />
            <a-button danger :disabled="saving" @click="dataRows.splice(index, 1)">移除数据策略</a-button>
          </a-space>
          <a-button :disabled="saving" @click="dataRows.push({ businessCode: 'MEMBER', operationCode: 'REVEAL', dataScope: 'ORG' })">添加数据策略</a-button>
          <a-space v-for="(row, index) in fieldRows" :key="index" wrap>
            <a-select v-model:value="row.businessCode" :options="options(businesses)" aria-label="字段业务对象" :disabled="saving" />
            <a-select v-model:value="row.operationCode" :options="operations(row.businessCode)" aria-label="字段操作" :disabled="saving" />
            <a-select v-model:value="row.fieldCode" :options="fields(row.businessCode)" aria-label="字段" :disabled="saving" />
            <a-select v-model:value="row.viewMode" :options="options(['DENY', 'MASK', 'FULL'])" aria-label="查看模式" :disabled="saving" />
            <a-checkbox v-model:checked="row.editable" :disabled="saving">允许编辑</a-checkbox>
            <a-checkbox v-model:checked="row.canDelegate" :disabled="saving">允许委派</a-checkbox>
            <a-button danger :disabled="saving" @click="fieldRows.splice(index, 1)">移除字段许可</a-button>
          </a-space>
          <a-button :disabled="saving" @click="fieldRows.push({ businessCode: 'MEMBER', operationCode: 'REVEAL', fieldCode: 'WORK_EMAIL', viewMode: 'MASK', editable: false, canDelegate: false })">添加字段许可</a-button>
          <a-button type="primary" :loading="saving" :disabled="!fieldRows.length" @click="submit('fields')">确认字段任命</a-button>
        </a-tab-pane>
        <a-tab-pane key="capabilities" tab="敏感操作许可">
          <a-form-item label="已在目标租户开通的敏感 API/按钮定义 ID" required>
            <a-textarea v-model:value="resourceIds" :disabled="saving" placeholder="从租户能力页面复制定义 ID，以逗号或空格分隔，最多 100 项" />
          </a-form-item>
          <a-button type="primary" :loading="saving" :disabled="!resourceIds.trim()" @click="submit('capabilities')">确认敏感操作任命</a-button>
        </a-tab-pane>
      </a-tabs>
    </a-form>
  </a-card>
</template>
