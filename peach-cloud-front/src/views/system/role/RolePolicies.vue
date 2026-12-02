<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { message } from 'ant-design-vue'
import { fetchPolicies, savePolicies, type PolicyWorkspace, type DataPolicy, type FieldPolicy, type ScopeAssignment } from '../../../api/role-policies'
import { usePermission } from '../../../composables/usePermission'
const props = defineProps<{ roleId: string }>()
const { hasPermission } = usePermission()
const workspace = ref<PolicyWorkspace>()
const dataRows = ref<DataPolicy[]>([])
const fieldRows = ref<FieldPolicy[]>([])
const assignments = ref<ScopeAssignment[]>([])
const loading = ref(false)
const saving = ref(false)
const error = ref('')
let request: AbortController | undefined
const editable = computed(() => hasPermission('authorization:update') && workspace.value?.role.roleType === 'CUSTOM')
const options = (values: string[]) => values.map(value => ({ value, label: value }))
const businessOptions = computed(() => options(Object.keys(workspace.value?.operations ?? {})))
const operationOptions = (business: string) => options(Object.keys(workspace.value?.operations[business] ?? {}))
const fieldOptions = (business: string) => options(workspace.value?.fields[business] ?? [])
async function load() {
  request?.abort()
  if (!props.roleId) return
  const current = new AbortController(); request = current
  loading.value = true; error.value = ''; workspace.value = undefined
  try {
    const result = await fetchPolicies(props.roleId, current.signal)
    if (current.signal.aborted) return
    workspace.value = result
    dataRows.value = result.dataPolicies.map(row => ({ ...row, organizationIds: [...(row.organizationIds ?? [])] }))
    fieldRows.value = result.fieldPolicies.map(row => ({ ...row }))
    assignments.value = result.assignments.map(row => ({ ...row }))
  } catch (cause: unknown) { if (!current.signal.aborted) error.value = cause instanceof Error ? cause.message : '加载策略失败' }
  finally { if (request === current) loading.value = false }
}
async function save(action: 'savePolicies' | 'saveAssignments') {
  const current = workspace.value
  if (!current || saving.value || !editable.value) return
  saving.value = true
  try {
    await savePolicies(action, { roleId: current.role.roleId, version: current.role.version,
      ...(action === 'savePolicies' ? { dataPolicies: dataRows.value, fieldPolicies: fieldRows.value } : { assignments: assignments.value }) })
    message.success('策略已保存，受影响会话将重新认证'); await load()
  } catch (cause: unknown) { message.error(cause instanceof Error ? cause.message : '保存失败') }
  finally { saving.value = false }
}
watch(() => props.roleId, load, { immediate: true })
onBeforeUnmount(() => request?.abort())
</script>
<template>
  <a-card title="成员作用域、数据范围与字段许可" size="small" class="policy-card">
    <a-alert v-if="error" type="error" :message="error"><template #action><a-button @click="load">重试</a-button></template></a-alert>
    <a-alert v-if="workspace && !editable" type="info" message="内置角色通过受保护流程维护。敏感许可必须显式任命，不由管理员身份自动获得。" />
    <a-spin :spinning="loading"><a-tabs v-if="workspace">
      <a-tab-pane key="assignments" tab="成员与作用域">
        <p>填写有效成员用户 ID 和真实租户/机构 ID；技术根不能作为业务机构。分配关系独立于机构归属。</p>
        <a-space v-for="(row, i) in assignments" :key="i" wrap class="policy-row">
          <a-input v-model:value="row.userId" aria-label="成员用户ID" placeholder="成员用户 ID" :disabled="!editable || saving" />
          <a-select v-model:value="row.scopeType" aria-label="分配范围" :options="options(['TENANT', 'ORG', 'ORG_SUBTREE'])" :disabled="!editable || saving" />
          <a-input v-model:value="row.scopeRef" aria-label="范围锚点" placeholder="租户或机构 ID" :disabled="!editable || saving" />
          <a-input v-model:value="row.endTime" aria-label="分配到期时间" placeholder="yyyy-MM-dd HH:mm:ss" :disabled="!editable || saving" />
          <a-button v-if="editable" danger :disabled="saving" @click="assignments.splice(i, 1)">移除</a-button>
        </a-space>
        <a-empty v-if="!assignments.length" description="没有角色分配" />
        <a-space v-if="editable"><a-button :disabled="saving" @click="assignments.push({ userId: '', scopeType: 'TENANT', scopeRef: workspace.role.tenantId })">增加分配</a-button><a-button type="primary" :loading="saving" @click="save('saveAssignments')">保存完整分配</a-button></a-space>
      </a-tab-pane>
      <a-tab-pane key="data" tab="数据范围">
        <a-space v-for="(row, i) in dataRows" :key="i" wrap class="policy-row">
          <a-select v-model:value="row.businessCode" aria-label="数据业务对象" :options="businessOptions" placeholder="业务对象" :disabled="!editable || saving" @change="row.operationCode = ''" />
          <a-select v-model:value="row.operationCode" aria-label="数据操作" :options="operationOptions(row.businessCode)" placeholder="操作" :disabled="!editable || saving" />
          <a-select v-model:value="row.dataScope" aria-label="数据范围" :options="options(['TENANT_ALL', 'ORG', 'ORG_AND_CHILDREN', 'SELF', 'CUSTOM'])" :disabled="!editable || saving" />
          <template v-if="row.dataScope === 'CUSTOM'"><a-select v-model:value="row.policyCode" aria-label="自定义策略" :options="[{ value: 'ORG_SET', label: '明确机构集合' }]" :disabled="!editable || saving" /><a-select v-model:value="row.organizationIds" mode="tags" aria-label="机构ID集合" placeholder="本租户机构 ID" :disabled="!editable || saving" /></template>
          <a-button v-if="editable" danger :disabled="saving" @click="dataRows.splice(i, 1)">移除</a-button>
        </a-space>
        <a-empty v-if="!dataRows.length" description="没有数据策略，普通角色默认无记录访问权" />
        <a-space v-if="editable"><a-button :disabled="saving" @click="dataRows.push({ businessCode: '', operationCode: '', dataScope: 'SELF' })">增加数据策略</a-button><a-button type="primary" :loading="saving" @click="save('savePolicies')">保存数据和字段策略</a-button></a-space>
      </a-tab-pane>
      <a-tab-pane key="fields" tab="字段许可">
        <p>FULL、编辑和委派分别授权。敏感许可须有到期时间；FULL 不产生明文导出权。</p>
        <a-space v-for="(row, i) in fieldRows" :key="i" wrap class="policy-row">
          <a-select v-model:value="row.businessCode" aria-label="字段业务对象" :options="businessOptions" placeholder="业务对象" :disabled="!editable || saving" @change="row.fieldCode = ''; row.operationCode = ''" />
          <a-select v-model:value="row.operationCode" aria-label="字段操作" :options="operationOptions(row.businessCode)" placeholder="操作" :disabled="!editable || saving" />
          <a-select v-model:value="row.fieldCode" aria-label="字段" :options="fieldOptions(row.businessCode)" placeholder="字段" :disabled="!editable || saving" />
          <a-select v-model:value="row.viewMode" aria-label="字段读取许可" :options="options(['DENY', 'MASK', 'FULL'])" :disabled="!editable || saving" />
          <a-checkbox v-model:checked="row.editable" :disabled="!editable || saving">编辑</a-checkbox><a-checkbox v-model:checked="row.canDelegate" :disabled="!editable || saving">委派</a-checkbox>
          <a-input v-model:value="row.endTime" aria-label="字段许可到期时间" placeholder="yyyy-MM-dd HH:mm:ss" :disabled="!editable || saving" />
          <a-button v-if="editable" danger :disabled="saving" @click="fieldRows.splice(i, 1)">移除</a-button>
        </a-space>
        <a-empty v-if="!fieldRows.length" description="没有显式字段许可" />
        <a-space v-if="editable"><a-button :disabled="saving" @click="fieldRows.push({ businessCode: '', operationCode: '', fieldCode: '', viewMode: 'DENY', editable: false, canDelegate: false })">增加字段许可</a-button><a-button type="primary" :loading="saving" @click="save('savePolicies')">保存数据和字段策略</a-button></a-space>
      </a-tab-pane>
    </a-tabs></a-spin>
  </a-card>
</template>
<style scoped>
.policy-card { margin-top: 16px; }
.policy-row { display: flex; padding: 12px 0; border-bottom: 1px solid var(--color-border, #eee); margin-bottom: 12px; }
.policy-row :deep(.ant-select) { min-width: 160px; }
.policy-row :deep(.ant-input) { width: 240px; max-width: 100%; }
</style>
