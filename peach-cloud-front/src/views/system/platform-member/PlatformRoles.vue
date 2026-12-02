<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { message } from 'ant-design-vue'
import { usePermission } from '../../../composables/usePermission'
import { fetchPlatformRoles, fetchPlatformRole, savePlatformRole, deletePlatformRole, type PlatformRole, type PlatformRoleCommand, type PlatformRoleWorkspace } from '../../../api/platform-role'

const { hasPermission } = usePermission()
const canWrite = computed(() => hasPermission('platformRole:write'))
const rows = ref<PlatformRole[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const open = ref(false)
const workspace = ref<PlatformRoleWorkspace>()
const emptyCommand = (): PlatformRoleCommand => ({ roleName: '', resourceIds: [], userIds: [], targetTenantIds: [] })
const form = ref(emptyCommand())
let request: AbortController | undefined
const columns = [{ title: '角色编码', dataIndex: 'roleCode' }, { title: '角色名称', dataIndex: 'roleName' }, { title: '类型', dataIndex: 'roleType' }, { title: '操作', key: 'actions' }]
const resourceOptions = computed(() => (workspace.value?.resources ?? []).filter(row => row.resourceId).map(row => ({ value: row.resourceId, label: `${row.funcCode ?? ''} · ${row.resourceName} (${row.resourceType})` })))

async function load() {
  if (!hasPermission('platformRole:view')) return
  request?.abort()
  const current = new AbortController(); request = current
  loading.value = true; error.value = ''
  try {
    const result = await fetchPlatformRoles(page.value, 20, current.signal)
    if (!current.signal.aborted) { rows.value = result.list; total.value = result.total }
  } catch (cause: unknown) {
    if (!current.signal.aborted) { rows.value = []; total.value = 0; error.value = cause instanceof Error ? cause.message : '加载失败' }
  } finally { if (request === current) loading.value = false }
}
async function edit(row?: PlatformRole) {
  if (!canWrite.value || loading.value) return
  loading.value = true; error.value = ''
  try {
    const result = await fetchPlatformRole(row?.roleId)
    workspace.value = result
    form.value = { roleId: result.role?.roleId, version: result.role?.version, roleName: result.role?.roleName ?? '', resourceIds: [...result.resourceIds], userIds: [...result.userIds], targetTenantIds: [...result.targetTenantIds] }
    open.value = true
  } catch (cause: unknown) { error.value = cause instanceof Error ? cause.message : '加载失败' }
  finally { loading.value = false }
}
async function save() {
  if (!canWrite.value || saving.value || !form.value.roleName.trim()) return
  saving.value = true
  try {
    await savePlatformRole(form.value)
    open.value = false
    message.success('平台角色已保存，权限空间需重新登录后生效')
    rows.value = []
  } catch (cause: unknown) { message.error(cause instanceof Error ? cause.message : '保存失败') }
  finally { saving.value = false }
}
async function remove(row: PlatformRole) {
  if (!canWrite.value || saving.value) return
  saving.value = true
  try { await deletePlatformRole(row.roleId, row.version); rows.value = []; message.success('角色已撤销，请重新登录刷新权限空间') }
  catch (cause: unknown) { message.error(cause instanceof Error ? cause.message : '撤销失败') }
  finally { saving.value = false }
}
function changePage(pagination: { current?: number }) {
  page.value = pagination.current ?? 1
  load()
}
function filterResourceOption(input: string, option?: { label?: unknown }) {
  return String(option?.label ?? '').toLowerCase().includes(input.toLowerCase())
}
onMounted(load)
onBeforeUnmount(() => request?.abort())
</script>

<template>
  <a-card v-if="hasPermission('platformRole:view')" title="普通平台角色" style="margin-top: 20px">
    <template #extra><a-space><a-button :loading="loading" @click="load">刷新</a-button><a-button v-if="canWrite" type="primary" @click="edit()">新增角色</a-button></a-space></template>
    <a-alert type="info" show-icon message="仅配置平台治理能力和明确目标租户。平台成员不会因此取得客户业务数据访问权。" />
    <a-alert v-if="error" type="error" :message="error" show-icon />
    <a-table :columns="columns" :data-source="rows" row-key="roleId" :loading="loading" :scroll="{ x: 640 }" :pagination="{ current: page, total, pageSize: 20 }" @change="changePage">
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'actions'"><a-space v-if="canWrite && record.roleType === 'CUSTOM'"><a-button type="link" @click="edit(record)">配置</a-button><a-popconfirm title="撤销该角色的全部授权与成员分配？" @confirm="remove(record)"><a-button danger type="link" :disabled="saving">撤销</a-button></a-popconfirm></a-space><span v-else>受保护角色</span></template>
      </template>
    </a-table>
    <a-modal v-model:open="open" title="平台普通角色配置" :confirm-loading="saving" :mask-closable="!saving" :ok-button-props="{ disabled: !form.roleName.trim() }" @ok="save">
      <a-form layout="vertical">
        <a-form-item label="角色名称" required><a-input v-model:value="form.roleName" :maxlength="64" :disabled="saving" /></a-form-item>
        <a-form-item label="普通平台资源"><a-select v-model:value="form.resourceIds" mode="multiple" :options="resourceOptions" :disabled="saving" :max-tag-count="4" show-search :filter-option="filterResourceOption" /></a-form-item>
        <a-form-item label="受任命全局用户 ID"><a-select v-model:value="form.userIds" mode="tags" :disabled="saving" placeholder="填写已核验的全局用户 ID" /></a-form-item>
        <a-form-item label="可管理真实租户 ID"><a-select v-model:value="form.targetTenantIds" mode="tags" :disabled="saving" placeholder="空集合不表示全部租户" /></a-form-item>
      </a-form>
      <a-alert type="warning" show-icon message="保存完整替换此角色的资源、成员和治理目标；不会授予超管或敏感能力，不能给自己追加权限。" />
    </a-modal>
  </a-card>
</template>
