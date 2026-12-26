<script setup lang="ts">
import {
  Alert as AAlert,
  Button as AButton,
  Card as ACard,
  Empty as AEmpty,
  Form as AForm,
  FormItem as AFormItem,
  Input as AInput,
  InputSearch as AInputSearch,
  Modal as AModal,
  Popconfirm as APopconfirm,
  Result as AResult,
  Select as ASelect,
  Space as ASpace,
  Spin as ASpin,
  Switch as ASwitch,
  Table as ATable,
  Tag as ATag,
  Tree as ATree,
} from 'ant-design-vue'
import { tr } from '../../../composables/translations'

import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { message, type FormInstance } from 'ant-design-vue'
import AdminLayout from '../../../layouts/admin/index.vue'
import { deleteById, postRecord, type DataRecord } from '../../../api/admin'
import { fetchFunctions, fetchResources, type FunctionDefinition, type FunctionResource } from '../../../api/function'
import { usePermission } from '../../../composables/usePermission'
import { buildFunctionTree } from './tree'

const { hasPermission } = usePermission()
const functions = ref<FunctionDefinition[]>([])
const resources = ref<FunctionResource[]>([])
const selectedId = ref('')
const selected = computed(() => functions.value.find(row => row.funcId === selectedId.value))
const treeKeyword = ref('')
const tree = computed(() => buildFunctionTree(functions.value, treeKeyword.value))
const expandedKeys = ref<string[]>([])
const treeLoading = ref(false)
const resourceLoading = ref(false)
const treeError = ref('')
const resourceError = ref('')
const query = reactive({ resourceType: undefined as string | undefined, keyword: '', pageNum: 1, pageSize: 10 })
const total = ref(0)
const modalOpen = ref(false)
const editorKind = ref<'function' | 'resource'>('function')
const editingId = ref('')
const saving = ref(false)
const deletingId = ref('')
const formRef = ref<FormInstance>()
const form = reactive<DataRecord>({})
const resourceTypes = computed(() => ([{ value: 'BUTTON', label: tr('ui.system.button') }, { value: 'API', label: tr('ui.system.api.endpoint') }]))
const columns = computed(() => ([
  { title: tr('ui.system.code'), dataIndex: 'resourceCode', ellipsis: true },
  { title: tr('ui.file.name'), dataIndex: 'resourceName', ellipsis: true },
  { title: tr('ui.file.type'), dataIndex: 'resourceType', width: 120 },
  { title: tr('ui.shell.actions'), dataIndex: 'actions', width: 150 },
]))
const functionFields = computed(() => ([
  { name: 'funcCode', label: tr('ui.system.feature.code'), required: false, max: 32 },
  { name: 'funcName', label: tr('ui.system.feature.name'), required: true, max: 32 },
  { name: 'parentFuncCode', label: tr('ui.system.parent.feature'), max: 32 },
  { name: 'funcSeq', label: tr('ui.system.sort.order'), max: 100 },
  { name: 'funcType', label: tr('ui.system.feature.type'), max: 20 },
  { name: 'funcUrl', label: tr('ui.system.feature.url'), max: 128 },
  { name: 'funcDesc', label: tr('ui.system.feature.description'), max: 32 },
]))
const resourceFields = computed(() => ([
  { name: 'funcCode', label: tr('ui.system.feature'), required: true, max: 32 },
  { name: 'resourceCode', label: tr('ui.system.resource.code'), required: true, max: 64 },
  { name: 'resourceName', label: tr('ui.system.resource.name'), required: true, max: 32 },
  { name: 'resourceType', label: tr('ui.system.resource.type'), required: true, max: 20 },
]))
const fields = computed(() => editorKind.value === 'function' ? functionFields.value : resourceFields.value)
const modalTitle = computed(() => `${editingId.value ? tr('ui.system.edit') : tr('common.create')}${editorKind.value === 'function' ? tr('ui.system.feature.alt') : tr('ui.system.resource')}`)
const rules = computed(() => Object.fromEntries(fields.value.filter(field => field.required).map(field => [field.name, [{ required: true, whitespace: true, message: tr('ui.system.enter.0', [field.label]) }]])))
const parentOptions = computed(() => functions.value
  .filter(row => row.funcId !== editingId.value)
  .map(row => ({ value: row.funcCode, label: `${row.funcCode} ${row.funcName}` })))
let treeRequest: AbortController | undefined
let resourceRequest: AbortController | undefined
let disposed = false
const errorText = (error: unknown) => error instanceof Error ? error.message : tr('ui.system.request.failed.try.again')
const can = (kind: 'function' | 'resource', action: string) => hasPermission(`${kind}:${action}`)

async function loadTree() {
  treeRequest?.abort()
  const request = new AbortController()
  treeRequest = request
  treeLoading.value = true
  treeError.value = ''
  try {
    const rows = await fetchFunctions(request.signal)
    if (disposed || request.signal.aborted) return
    functions.value = rows
    expandedKeys.value = rows.map(row => row.funcId)
    if (!rows.some(row => row.funcId === selectedId.value)) selectedId.value = rows[0]?.funcId ?? ''
  } catch (error: unknown) {
    if (!disposed && !request.signal.aborted) {
      functions.value = []
      selectedId.value = ''
      treeError.value = errorText(error)
    }
  } finally {
    if (!disposed && treeRequest === request) treeLoading.value = false
  }
}
async function loadResources() {
  resourceRequest?.abort()
  const request = new AbortController()
  resourceRequest = request
  resources.value = []
  total.value = 0
  resourceError.value = ''
  const owner = selected.value
  if (!owner || !can('resource', 'view')) { resourceLoading.value = false; return }
  resourceLoading.value = true
  try {
    const page = await fetchResources({ ...query, funcCode: owner.funcCode }, request.signal)
    if (disposed || request.signal.aborted) return
    resources.value = page.list ?? page.result ?? []
    total.value = page.total ?? page.topTotal ?? 0
  } catch (error: unknown) {
    if (!disposed && !request.signal.aborted) resourceError.value = errorText(error)
  } finally {
    if (!disposed && resourceRequest === request) resourceLoading.value = false
  }
}
watch(selectedId, () => { query.pageNum = 1; void loadResources() })
watch(treeKeyword, () => { expandedKeys.value = functions.value.map(row => row.funcId) })
function selectNode(keys: (string | number)[]) { selectedId.value = String(keys[0] ?? '') }
function searchResources() { query.pageNum = 1; void loadResources() }
function changePage(page: { current?: number; pageSize?: number }) {
  query.pageNum = page.current ?? 1
  query.pageSize = page.pageSize ?? 10
  void loadResources()
}
function openEditor(kind: 'function' | 'resource', record?: FunctionDefinition | FunctionResource, parent?: FunctionDefinition) {
  if (!can(kind, record ? 'update' : 'add')) return
  if (kind === 'resource' && !selected.value) return
  editorKind.value = kind
  editingId.value = record ? String(kind === 'function' ? record.funcId : record.resourceId) : ''
  Object.keys(form).forEach(key => delete form[key])
  Object.assign(form, record ?? (kind === 'function'
    ? { parentFuncCode: parent?.funcCode ?? '', funcType: 'MENU', isMenu: 0, isAuthorize: 1, isDisable: 0 }
    : { funcCode: selected.value?.funcCode, resourceType: 'BUTTON' }))
  modalOpen.value = true
  formRef.value?.clearValidate()
}
async function save() {
  if (saving.value || !can(editorKind.value, editingId.value ? 'update' : 'add')) return
  try { await formRef.value?.validate() } catch { return }
  saving.value = true
  try {
    const kind = editorKind.value
    const idField = kind === 'function' ? 'funcId' : 'resourceId'
    const payload = { ...form }
    if (kind === 'function') delete payload.funcCode
    if (editingId.value) payload[idField] = editingId.value
    await postRecord(`/auth/${kind}/${editingId.value ? 'update' : 'add'}`, payload)
    if (disposed) return
    message.success(tr('common.saveSuccess'))
    modalOpen.value = false
    if (kind === 'function') await loadTree()
    else await loadResources()
  } catch (error: unknown) { if (!disposed) message.error(errorText(error)) }
  finally { saving.value = false }
}
async function remove(kind: 'function' | 'resource', id: string) {
  if (deletingId.value || !can(kind, 'delete')) return
  deletingId.value = id
  try {
    await deleteById(`/auth/${kind}/delById`, kind === 'function' ? 'funcId' : 'resourceId', id)
    if (disposed) return
    message.success(tr('common.deleteSuccess'))
    if (kind === 'function') await loadTree()
    else { if (resources.value.length === 1 && query.pageNum > 1) query.pageNum--; await loadResources() }
  } catch (error: unknown) { if (!disposed) message.error(errorText(error)) }
  finally { deletingId.value = '' }
}
onMounted(loadTree)
onBeforeUnmount(() => { disposed = true; treeRequest?.abort(); resourceRequest?.abort() })
</script>

<template>
  <AdminLayout responsive>
    <div class="definition-heading"><h2>{{ tr('ui.shell.functions') }}</h2><p>{{ tr('ui.system.maintain.the.feature.hierarchy.buttons.and.api') }}</p></div>
    <div class="definition-workspace">
      <a-card class="function-panel" :title="tr('ui.system.feature.alt')">
        <template #extra><a-space><a-button size="small" :loading="treeLoading" @click="loadTree">{{ tr('ui.shell.refresh') }}</a-button><a-button v-if="can('function', 'add')" type="primary" size="small" @click="openEditor('function')">{{ tr('ui.system.add.root.feature') }}</a-button></a-space></template>
        <a-input-search v-model:value="treeKeyword" :aria-label="tr('ui.system.filter.features')" :placeholder="tr('ui.system.feature.code.or.name')" allow-clear />
        <a-alert v-if="treeError" type="error" :message="treeError" show-icon><template #action><a-button size="small" @click="loadTree">{{ tr('ui.shell.refresh') }}</a-button></template></a-alert>
        <a-spin :spinning="treeLoading">
          <a-tree v-if="tree.length" v-model:expanded-keys="expandedKeys" class="function-tree" :tree-data="tree" :selected-keys="selectedId ? [selectedId] : []" block-node @select="selectNode">
            <template #title="node">
              <div class="function-node">
                <span class="function-label" :title="node.title">{{ node.title }} <a-tag v-if="node.anomaly" color="warning">{{ tr(node.anomaly) }}</a-tag></span>
                <a-space size="small" class="node-actions" @click.stop>
                  <a-button v-if="can('function', 'add')" type="link" size="small" :aria-label="tr('ui.system.add.child.to.0', [node.record.funcName])" @click="openEditor('function', undefined, node.record)">{{ tr('ui.system.add.child') }}</a-button>
                  <a-button v-if="can('function', 'update')" type="link" size="small" @click="openEditor('function', node.record)">{{ tr('ui.system.edit') }}</a-button>
                  <a-popconfirm v-if="can('function', 'delete')" :title="tr('ui.system.delete.this.feature')" :description="tr('ui.system.remove.child.features.and.references.first')" @confirm="remove('function', node.record.funcId)"><a-button type="link" danger size="small" :disabled="!!deletingId">{{ tr('ui.shell.delete') }}</a-button></a-popconfirm>
                </a-space>
              </div>
            </template>
          </a-tree>
          <a-empty v-else-if="!treeError" :description="treeKeyword ? tr('ui.system.no.matches.adjust.your.search') : tr('ui.system.no.features.add.a.root.feature')" />
        </a-spin>
      </a-card>
      <a-card class="resource-panel">
        <template #title><span>{{ selected ? tr('ui.system.0.resources', [selected.funcName]) : tr('ui.system.resource.details') }}</span></template>
        <template #extra><a-tag v-if="selected">{{ selected.funcCode }}</a-tag></template>
        <a-empty v-if="!selected" :description="tr('ui.system.choose.a.feature.on.the.left')" />
        <a-result v-else-if="!can('resource', 'view')" status="403" :title="tr('ui.system.no.permission.to.view.resources')" />
        <template v-else>
          <a-form :model="query" layout="inline" class="resource-filters" @finish="searchResources">
            <a-form-item :label="tr('ui.system.resource.type')"><a-select v-model:value="query.resourceType" :aria-label="tr('ui.system.resource.type')" :options="resourceTypes" :placeholder="tr('ui.system.all.types')" allow-clear class="type-filter" /></a-form-item>
            <a-form-item :label="tr('ui.system.code.name')"><a-input v-model:value="query.keyword" :aria-label="tr('ui.system.resource.code.or.name')" :placeholder="tr('ui.system.enter.resource.code.or.name')" allow-clear /></a-form-item>
            <a-form-item><a-space><a-button html-type="submit" :loading="resourceLoading">{{ tr('ui.shell.search') }}</a-button><a-button @click="query.keyword = ''; query.resourceType = undefined; searchResources()">{{ tr('ui.shell.reset') }}</a-button></a-space></a-form-item>
            <a-form-item class="resource-create"><a-button v-if="can('resource', 'add')" type="primary" @click="openEditor('resource')">{{ tr('ui.system.add.resource') }}</a-button></a-form-item>
          </a-form>
          <a-alert v-if="resourceError" type="error" :message="resourceError" show-icon><template #action><a-button size="small" @click="loadResources">{{ tr('ui.log.retry') }}</a-button></template></a-alert>
          <a-table :columns="columns" :data-source="resources" row-key="resourceId" :loading="resourceLoading" size="small" bordered :scroll="{ x: 600 }" :pagination="{ current: query.pageNum, pageSize: query.pageSize, total, showSizeChanger: true }" @change="changePage">
            <template #emptyText><a-empty :description="resourceError ? tr('ui.system.could.not.load.resources.try.again') : tr('ui.system.no.resources.add.one.or.adjust.filters')" /></template>
            <template #bodyCell="{ column, record }">
              <template v-if="column.dataIndex === 'resourceType'">{{ resourceTypes.find(type => type.value === record.resourceType)?.label ?? record.resourceType }}</template>
              <a-space v-else-if="column.dataIndex === 'actions'">
                <a-button v-if="can('resource', 'update')" type="link" size="small" @click="openEditor('resource', record as FunctionResource)">{{ tr('ui.system.edit') }}</a-button>
                <a-popconfirm v-if="can('resource', 'delete')" :title="tr('ui.system.delete.this.resource')" :description="tr('ui.system.revoke.existing.grants.first')" @confirm="remove('resource', record.resourceId)"><a-button type="link" danger size="small" :disabled="!!deletingId">{{ tr('ui.shell.delete') }}</a-button></a-popconfirm>
              </a-space>
            </template>
          </a-table>
        </template>
      </a-card>
    </div>
    <a-modal v-model:open="modalOpen" :title="modalTitle" :confirm-loading="saving" :closable="!saving" :mask-closable="false" :keyboard="!saving" :cancel-button-props="{ disabled: saving }" @ok="save">
      <a-form ref="formRef" :model="form" :rules="rules" layout="vertical">
        <a-form-item v-for="field in fields" :key="field.name" :name="field.name" :label="field.label" :required="field.required">
          <a-select v-if="field.name === 'resourceType'" v-model:value="form[field.name] as string | undefined" :options="resourceTypes" />
          <a-select v-else-if="field.name === 'parentFuncCode'" v-model:value="form[field.name] as string | undefined" :options="parentOptions" show-search allow-clear option-filter-prop="label" :placeholder="tr('ui.system.leave.empty.for.a.root.feature')" @clear="form.parentFuncCode = ''" />
          <a-input v-else v-model:value="form[field.name] as string | undefined" :maxlength="field.max" :placeholder="editorKind === 'function' && field.name === 'funcCode' ? tr('ui.shell.generated.on.save') : undefined" :disabled="field.name === 'funcCode'" />
        </a-form-item>
        <template v-if="editorKind === 'function'">
          <a-form-item :label="tr('ui.system.show.in.menu')"><a-switch :checked="form.isMenu === 1" @change="(value: boolean | string | number) => form.isMenu = value ? 1 : 0" /></a-form-item>
          <a-form-item :label="tr('ui.system.requires.permission')"><a-switch :checked="form.isAuthorize === 1" @change="(value: boolean | string | number) => form.isAuthorize = value ? 1 : 0" /></a-form-item>
          <a-form-item :label="tr('ui.scheduler.disabled')"><a-switch :checked="form.isDisable === 1" @change="(value: boolean | string | number) => form.isDisable = value ? 1 : 0" /></a-form-item>
        </template>
      </a-form>
    </a-modal>
  </AdminLayout>
</template>

<style scoped>
.definition-heading { margin-bottom: 20px; }
.definition-heading h2 { margin: 0 0 6px; font-size: 22px; }
.definition-heading p { margin: 0; color: var(--color-text-muted); }
.definition-workspace { display: grid; grid-template-columns: minmax(380px, 36%) minmax(0, 1fr); gap: 20px; align-items: stretch; }
.function-panel, .resource-panel { min-width: 0; min-height: 560px; }
.function-tree { margin-top: 16px; max-height: 65vh; overflow: auto; }
.function-node { display: flex; align-items: center; gap: 8px; min-width: 0; }
.function-label { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; flex: 1; }
.node-actions { flex-shrink: 0; }
.node-actions :deep(.ant-btn) { padding-inline: 2px; font-size: 12px; }
.function-tree :deep(.ant-tree-node-content-wrapper) { min-width: 0; }
.resource-filters { gap: 12px 0; margin-bottom: 16px; }
.type-filter { width: 130px; }
.resource-create { margin-inline-start: auto; margin-inline-end: 0; }
@media (max-width: 1100px) {
  .definition-workspace { grid-template-columns: 1fr; }
  .function-panel, .resource-panel { min-height: 0; }
  .function-tree { max-height: 340px; }
}
@media (max-width: 640px) {
  .resource-panel :deep(.ant-card-head-wrapper) { flex-wrap: wrap; gap: 8px; padding-block: 12px; }
}
@media (max-width: 560px) {
  .function-node { flex-wrap: wrap; }
  .function-label { flex-basis: 100%; }
  .resource-create { margin-inline-start: 0; }
  .definition-workspace { gap: 12px; }
}
</style>
