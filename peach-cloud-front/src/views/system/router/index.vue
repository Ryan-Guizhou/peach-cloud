<script setup lang="ts">
import {
  Alert as AAlert,
  Button as AButton,
  Card as ACard,
  Empty as AEmpty,
  Form as AForm,
  FormItem as AFormItem,
  Input as AInput,
  InputNumber as AInputNumber,
  Modal as AModal,
  Select as ASelect,
  Table as ATable,
} from 'ant-design-vue'
import SearchActions from '../../../components/admin/SearchActions.vue'
import { computed } from 'vue'
import { tr } from '../../../composables/translations'

import { onMounted, onBeforeUnmount, reactive, ref } from 'vue'
import { message, type FormInstance } from 'ant-design-vue'
import AdminLayout from '../../../layouts/admin/index.vue'
import { usePermission } from '../../../composables/usePermission'
import { fetchRouters, saveRouter, type RouterRecord } from '../../../api/router'
import { fetchFunctions } from '../../../api/function'
type PageChange = { current?: number; pageSize?: number }
const { hasPermission } = usePermission()
const query = reactive({ pageNum: 1, pageSize: 20, moduleCode: '', routerCode: '', routerUrl: '' })
const rows = ref<RouterRecord[]>([])
const total = ref(0)
const loading = ref(false)
const errorMessage = ref('')
const saving = ref(false)
const open = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<Partial<RouterRecord>>({})
const functions = ref<{ value: string; label: string }[]>([])
const optionsError = ref('')
const componentOptions = Object.keys(import.meta.glob('../../**/index.vue')).map(path => path.replace('../../', '').replace('/index.vue', '')).filter(path => !/^(auth|error)\//.test(path)).sort().map(value => ({ value, label: value }))
const columns = computed(() => ([
  { title: tr('ui.system.module.code'), dataIndex: 'moduleCode', width: 110 },
  { title: tr('ui.system.route.code'), dataIndex: 'routerCode', width: 210, ellipsis: true },
  { title: tr('ui.system.route.name'), dataIndex: 'routerName', width: 170, ellipsis: true },
  { title: tr('ui.system.route.url'), dataIndex: 'routerUrl', width: 230, ellipsis: true },
  { title: tr('ui.system.file.path'), dataIndex: 'filePath', width: 240, ellipsis: true },
  { title: tr('ui.system.route.level'), dataIndex: 'routerLevel', width: 90 },
  { title: tr('ui.shell.actions'), dataIndex: 'actions', width: 90, fixed: 'right' as const },
]))
const fields = computed(() => ([{ name: 'moduleCode', label: tr('ui.system.module.code'), max: 10 },  { name: 'routerName', label: tr('ui.system.route.name'), max: 100 }, { name: 'routerUrl', label: tr('ui.system.route.url'), max: 100 }]))
const rules = computed(() => (Object.fromEntries([...fields.value, { name: 'filePath', label: tr('ui.system.file.path') }, { name: 'funcCode', label: tr('ui.system.linked.feature') }].map(field => [field.name, [{ required: true, whitespace: true, message: tr('ui.system.enter.0', [field.label]) }]]))))
let request: AbortController | undefined
let optionsRequest: AbortController | undefined
let disposed = false
const errorText = (error: unknown) => error instanceof Error ? error.message : tr('ui.system.request.failed.try.again')
async function load() {
  request?.abort(); const current = new AbortController(); request = current
  loading.value = true; errorMessage.value = ''; rows.value = []; total.value = 0
  try { const page = await fetchRouters({ ...query }, current.signal); if (!disposed && !current.signal.aborted) { rows.value = page.list ?? page.result ?? []; total.value = page.total ?? page.topTotal ?? 0 } }
  catch (error: unknown) { if (!disposed && !current.signal.aborted) errorMessage.value = errorText(error) }
  finally { if (!disposed && request === current) loading.value = false }
}
async function loadOptions() {
  optionsRequest?.abort(); const current = new AbortController(); optionsRequest = current; optionsError.value = ''
  try { const items = await fetchFunctions(current.signal); if (!disposed && !current.signal.aborted) functions.value = items.map(row => ({ value: row.funcCode, label: `${row.funcCode} ${row.funcName}` })) }
  catch (error: unknown) { if (!disposed && !current.signal.aborted) optionsError.value = errorText(error) }
}
function search() { query.pageNum = 1; void load() }
function reset() { Object.assign(query, { moduleCode: '', routerCode: '', routerUrl: '', pageNum: 1 }); void load() }
function edit(record?: RouterRecord) {
  if (!hasPermission(record ? 'router:update' : 'router:add')) return
  Object.keys(form).forEach(key => delete form[key])
  Object.assign(form, record ?? { moduleCode: 'system', routerLevel: 2 })
  open.value = true; formRef.value?.clearValidate()
}
async function save() {
  if (saving.value || !hasPermission(form.routerId ? 'router:update' : 'router:add')) return
  try { await formRef.value?.validate() } catch { return }
  saving.value = true
  try {
    await saveRouter({ routerId: form.routerId, moduleCode: form.moduleCode, routerName: form.routerName, routerUrl: form.routerUrl, filePath: form.filePath, routerLevel: form.routerLevel, funcCode: form.funcCode })
    if (!disposed) { message.success(tr('ui.system.route.saved')); open.value = false; await load() }
  } catch (error: unknown) { if (!disposed) message.error(errorText(error)) }
  finally { saving.value = false }
}
onMounted(() => { void load(); void loadOptions() })
onBeforeUnmount(() => { disposed = true; request?.abort(); optionsRequest?.abort() })
</script>

<template>
  <AdminLayout responsive>
    <a-card class="admin-page-card">
      <template #title><div class="page-heading"><div><h2>{{ tr('ui.system.routes') }}</h2><p>{{ tr('ui.system.manage.page.urls.component.paths.and.linked') }}</p></div><a-button v-if="hasPermission('router:add')" type="primary" @click="edit()">{{ tr('ui.system.add') }}</a-button></div></template>
      <a-form name="router-query" :model="query" layout="inline" class="route-filters" @finish="search">
        <a-form-item :label="tr('ui.system.module.code')" name="moduleCode"><a-input v-model:value="query.moduleCode" :placeholder="tr('ui.system.enter.module.code')" allow-clear /></a-form-item>
        <a-form-item :label="tr('ui.system.route.code')" name="routerCode"><a-input v-model:value="query.routerCode" :placeholder="tr('ui.system.enter.route.code')" allow-clear /></a-form-item>
        <a-form-item :label="tr('ui.system.route.url')" name="routerUrl"><a-input v-model:value="query.routerUrl" :placeholder="tr('ui.system.enter.route.url')" allow-clear /></a-form-item>
        <a-form-item><SearchActions :loading="loading" @reset="reset" /></a-form-item>
      </a-form>
      <a-alert v-if="errorMessage" :message="errorMessage" type="error" show-icon><template #action><a-button size="small" @click="load">{{ tr('ui.log.retry') }}</a-button></template></a-alert>
      <a-table :columns="columns" :data-source="rows" row-key="routerId" :loading="loading" size="small" bordered :scroll="{ x: 1140 }" :pagination="{ current: query.pageNum, pageSize: query.pageSize, total, showSizeChanger: true }" @change="(page: PageChange) => { query.pageNum = page.current ?? 1; query.pageSize = page.pageSize ?? 20; load() }">
        <template #emptyText><a-empty :description="errorMessage ? tr('ui.system.could.not.load.routes.try.again') : tr('ui.system.no.matching.routes.adjust.filters.or.add')" /></template>
        <template #bodyCell="{ column, record }"><a-button v-if="column.dataIndex === 'actions' && hasPermission('router:update')" type="link" @click="edit(record as RouterRecord)">{{ tr('ui.system.edit') }}</a-button></template>
      </a-table>
    </a-card>
    <a-modal v-model:open="open" :title="form.routerId ? tr('ui.system.edit.route') : tr('ui.system.add.route')" :confirm-loading="saving" :mask-closable="false" :closable="!saving" :cancel-button-props="{ disabled: saving }" @ok="save">
      <a-form name="router-editor" ref="formRef" :model="form" :rules="rules" layout="vertical">
        <a-form-item :label="tr('ui.system.route.code')"><a-input :value="form.routerCode" disabled :placeholder="form.routerId ? tr('ui.system.previous.code') : tr('ui.shell.generated.on.save')" /></a-form-item>
        <a-form-item v-for="field in fields" :key="field.name" :label="field.label" :name="field.name"><a-input v-model:value="form[field.name] as string | undefined" :maxlength="field.max" /></a-form-item>
        <a-form-item :label="tr('ui.system.file.path')" name="filePath"><a-select v-model:value="form.filePath" :options="componentOptions" show-search option-filter-prop="label" :placeholder="tr('ui.system.select.a.page.component')" /></a-form-item>
        <a-form-item :label="tr('ui.system.linked.feature')" name="funcCode"><a-select v-model:value="form.funcCode" :options="functions" show-search option-filter-prop="label" :placeholder="tr('ui.system.choose.a.feature.for.this.route')" /></a-form-item>
        <a-alert v-if="optionsError" :message="optionsError" type="error"><template #action><a-button size="small" @click="loadOptions">{{ tr('ui.log.retry') }}</a-button></template></a-alert>
        <a-form-item :label="tr('ui.system.route.level')" name="routerLevel"><a-input-number v-model:value="form.routerLevel" :min="1" :max="20" /></a-form-item>
      </a-form>
    </a-modal>
  </AdminLayout>
</template>
<style scoped>
.route-filters { gap: 12px 0; margin-bottom: 20px; }
</style>
