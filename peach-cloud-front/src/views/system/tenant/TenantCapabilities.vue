<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { message } from 'ant-design-vue'
import { usePermission } from '../../../composables/usePermission'
import { fetchTenant, type Tenant } from '../../../api/tenant'
import { fetchTenantCapabilities, changeTenantCapability, changeSensitiveTenantCapability, type CapabilityKind, type CapabilityState, type TenantCapability } from '../../../api/tenant-capability'

const props = defineProps<{ open: boolean; tenant: Tenant }>()
const emit = defineEmits<{ 'update:open': [value: boolean] }>()
const { hasPermission } = usePermission()
const currentTenant = ref(props.tenant)
const query = reactive({ kind: 'FUNCTION' as CapabilityKind, keyword: '', pageNum: 1, pageSize: 10 })
const rows = ref<TenantCapability[]>([])
const total = ref(0)
const error = ref('')
const loading = ref(false)
const mutating = ref(false)
const canWrite = computed(() => hasPermission('tenantCapability:write') && ['PENDING', 'ACTIVE', 'SUSPENDED'].includes(currentTenant.value.status))
const sensitiveOpen = ref(false)
const sensitiveTarget = ref<TenantCapability>()
const sensitiveState = ref<CapabilityState>('ENABLED')
const sensitiveForm = reactive({ reasonCode: '', endTime: '' })
const states: Record<CapabilityState, string> = { ENABLED: '已开通', DISABLED: '已停用', REVOKED: '已撤销' }
const actions: Record<CapabilityState, string> = { ENABLED: '开通', DISABLED: '停用', REVOKED: '撤销' }
const columns = computed(() => [
  { title: '能力编码', dataIndex: 'definitionCode', width: 260, ellipsis: true },
  { title: '定义ID', dataIndex: 'definitionId', width: 290 },
  { title: '名称', dataIndex: 'definitionName', width: 150 },
  ...(query.kind === 'RESOURCE' ? [{ title: '类型', dataIndex: 'resourceType', width: 80 }] : []),
  { title: '定义属性', dataIndex: 'attributes', width: 170 },
  { title: '开通状态', dataIndex: 'state', width: 100 },
  { title: '来源', dataIndex: 'grantSource', width: 90 },
  { title: '有效期', dataIndex: 'validity', width: 185 },
  { title: '操作', dataIndex: 'actions', width: 155, fixed: 'right' as const },
])
let request: AbortController | undefined
let disposed = false

async function load() {
  request?.abort()
  const controller = new AbortController()
  request = controller
  loading.value = true
  error.value = ''
  try {
    const detail = await fetchTenant(props.tenant.id)
    if (controller.signal.aborted || disposed) return
    currentTenant.value = detail
    const result = await fetchTenantCapabilities({ tenantId: detail.tenantId, ...query }, controller.signal)
    if (controller.signal.aborted || disposed) return
    rows.value = result.list
    total.value = result.total
  } catch (cause: unknown) {
    if (controller.signal.aborted || disposed) return
    rows.value = []
    total.value = 0
    error.value = cause instanceof Error ? cause.message : '加载能力失败'
  } finally {
    if (request === controller && !disposed) loading.value = false
  }
}

function search() {
  query.pageNum = 1
  void load()
}

function switchKind(value: string | number) {
  query.kind = value === 'RESOURCE' ? 'RESOURCE' : 'FUNCTION'
  search()
}

function availableActions(row: TenantCapability): CapabilityState[] {
  if (!canWrite.value || row.definitionTenantId || row.entitlementDeleted === 1 || row.isDelete === 1) return []
  const result: CapabilityState[] = []
  const protectedResource = row.isPrivileged === 1 || row.resourceType === 'FIELD'
  if (protectedResource && !hasPermission('tenantCapability:sensitive')) return []
  if (row.state !== 'ENABLED' && row.isGrantable === 1 && row.isDisable === 0
    && ['TENANT', 'SHARED'].includes(row.definitionScope ?? '')
    && (query.kind === 'FUNCTION' || ['API', 'BUTTON', 'FIELD'].includes(row.resourceType ?? ''))) {
    result.push('ENABLED')
  }
  if (row.entitlementId && row.isRequired !== 1) {
    if (row.state === 'ENABLED') result.push('DISABLED')
    if (row.state !== 'REVOKED') result.push('REVOKED')
  }
  return result
}

async function change(row: TenantCapability, state: CapabilityState) {
  if (mutating.value || loading.value || !availableActions(row).includes(state)) return
  if (row.isPrivileged === 1 || row.resourceType === 'FIELD') {
    sensitiveTarget.value = row
    sensitiveState.value = state
    sensitiveForm.reasonCode = ''
    sensitiveForm.endTime = ''
    sensitiveOpen.value = true
    return
  }
  mutating.value = true
  try {
    await changeTenantCapability(currentTenant.value.tenantId, query.kind, row, state)
    if (disposed) return
    message.success('能力状态已更新')
    await load()
  } catch (cause: unknown) {
    if (!disposed) message.error(cause instanceof Error ? cause.message : '能力变更失败')
  } finally {
    if (!disposed) mutating.value = false
  }
}

async function changeSensitive() {
  if (!sensitiveTarget.value || mutating.value || !hasPermission('tenantCapability:sensitive')) return
  if (!/^[A-Za-z0-9_.:-]{1,100}$/.test(sensitiveForm.reasonCode) || !/^\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}$/.test(sensitiveForm.endTime)) {
    message.error('请输入有效的确认依据编号和明确失效时间')
    return
  }
  mutating.value = true
  try {
    await changeSensitiveTenantCapability(currentTenant.value.tenantId, sensitiveTarget.value, sensitiveState.value, sensitiveForm.reasonCode, sensitiveForm.endTime)
    if (disposed) return
    sensitiveOpen.value = false
    message.success('敏感能力上限已变更；角色字段许可仍需独立任命')
    await load()
  } catch (cause: unknown) {
    if (!disposed) message.error(cause instanceof Error ? cause.message : '敏感能力变更失败')
  } finally {
    if (!disposed) mutating.value = false
  }
}

function paginate(page: { current?: number; pageSize?: number }) {
  query.pageNum = page.current ?? 1
  query.pageSize = page.pageSize ?? 10
  void load()
}

function close() {
  if (!mutating.value) emit('update:open', false)
}

onMounted(() => { void load() })
onBeforeUnmount(() => { disposed = true; request?.abort() })
</script>

<template>
  <a-modal :open="open" :title="`租户能力 · ${currentTenant.tenantName}`" width="1100px" :footer="null"
    :closable="!mutating" :mask-closable="!mutating" :keyboard="!mutating" @cancel="close">
    <a-alert v-if="!canWrite" type="info" show-icon message="当前身份或租户状态仅允许查看能力记录。" />
    <a-alert v-else-if="currentTenant.activatedTime" type="warning" show-icon message="活动租户变更会使旧授权会话失效。撤销后普通角色历史许可不会随重新开通自动恢复。" />
    <a-tabs :active-key="query.kind" :tab-bar-style="{ marginTop: '12px' }" @change="switchKind">
      <a-tab-pane key="FUNCTION" tab="功能能力" />
      <a-tab-pane key="RESOURCE" tab="资源能力" />
    </a-tabs>
    <a-form layout="inline" @finish="search">
      <a-form-item label="关键词"><a-input v-model:value="query.keyword" allow-clear :maxlength="128" placeholder="编码或名称" /></a-form-item>
      <a-form-item><a-button type="primary" html-type="submit" :disabled="mutating">查询</a-button></a-form-item>
      <a-form-item><a-button :loading="loading" :disabled="mutating" @click="load">刷新</a-button></a-form-item>
    </a-form>
    <a-alert v-if="error" type="error" show-icon :message="error" />
    <a-table :columns="columns" :data-source="rows" row-key="definitionId" :loading="loading"
      :scroll="{ x: 1150 }" :pagination="{ current: query.pageNum, pageSize: query.pageSize, total, showSizeChanger: true }" @change="paginate">
      <template #bodyCell="{ column, record }">
        <template v-if="column.dataIndex === 'definitionId'"><a-typography-text :copyable="{ text: record.definitionId }">{{ record.definitionId }}</a-typography-text></template>
        <template v-else-if="column.dataIndex === 'attributes'">
          <a-space wrap>
            <a-tag v-if="record.definitionTenantId">历史定义</a-tag>
            <a-tag v-if="record.isRequired === 1">必需</a-tag>
            <a-tag v-if="record.isGrantable === 1" color="blue">可开通</a-tag>
            <a-tag v-if="record.isPrivileged === 1" color="orange">敏感</a-tag>
            <a-tag v-if="record.isDisable === 1 || record.isDelete === 1">不可用</a-tag>
          </a-space>
        </template>
        <template v-else-if="column.dataIndex === 'state'">
          <a-tag :color="record.state === 'ENABLED' ? 'green' : 'default'">{{ record.entitlementDeleted === 1 ? '已删除' : states[record.state as CapabilityState] ?? '未开通' }}</a-tag>
        </template>
        <template v-else-if="column.dataIndex === 'grantSource'">{{ record.grantSource === 'INIT' ? '初始化' : record.grantSource === 'MANUAL' ? '手工' : record.grantSource ?? '—' }}</template>
        <template v-else-if="column.dataIndex === 'validity'">
          <template v-if="record.entitlementId">{{ record.startTime ?? '立即生效' }} 至 {{ record.endTime ?? '长期' }}</template>
          <span v-else>—</span>
        </template>
        <template v-else-if="column.dataIndex === 'actions'">
          <a-space wrap>
            <a-popconfirm v-for="state in availableActions(record as TenantCapability)" :key="state"
              :title="`确认${actions[state]}「${record.definitionName}」？`" :disabled="mutating || loading"
              ok-text="确认" cancel-text="取消" @confirm="change(record as TenantCapability, state)">
              <a-button type="link" :danger="state === 'REVOKED'" :disabled="mutating || loading">{{ actions[state] }}</a-button>
            </a-popconfirm>
            <span v-if="availableActions(record as TenantCapability).length === 0">—</span>
          </a-space>
        </template>
      </template>
    </a-table>
    <a-modal v-model:open="sensitiveOpen" title="受保护的敏感能力任命" :confirm-loading="mutating" :mask-closable="!mutating" @ok="changeSensitive">
      <a-alert type="warning" show-icon message="此操作只调整租户能力上限，不向平台人员授予客户数据读取权。字段许可需由独立角色任命流程明确授予。" />
      <a-form :model="sensitiveForm" layout="vertical">
        <a-form-item label="租户确认依据编号" name="reasonCode" :rules="[{ required: true, pattern: /^[A-Za-z0-9_.:-]{1,100}$/ }]">
          <a-input v-model:value="sensitiveForm.reasonCode" :maxlength="100" placeholder="工单或授权依据编号，不填写个人敏感信息" />
        </a-form-item>
        <a-form-item label="明确失效时间" name="endTime" :rules="[{ required: true }]">
          <a-input v-model:value="sensitiveForm.endTime" placeholder="yyyy-MM-dd HH:mm:ss，使用业务时区" :maxlength="19" />
        </a-form-item>
      </a-form>
    </a-modal>
  </a-modal>
</template>
