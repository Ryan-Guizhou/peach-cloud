<script setup lang="ts">
import {
  Button as AButton,
  Card as ACard,
  Empty as AEmpty,
  Grid,
  Form as AForm,
  FormItem as AFormItem,
  Input as AInput,
  InputNumber as AInputNumber,
  InputPassword as AInputPassword,
  Modal as AModal,
  Popconfirm as APopconfirm,
  Result as AResult,
  Select as ASelect,
  Space as ASpace,
  Table as ATable,
  Textarea as ATextarea,
  TypographyText as ATypographyText,
} from 'ant-design-vue'
import { useLatestRequest } from '../../composables/useLatestRequest'
import { fieldError, type FieldRules } from '../../composables/useFieldValidation'
import SearchActions from '../../components/admin/SearchActions.vue'
import { tr } from '../../composables/translations'

import { useLocale } from '../../composables/useLocale'
import { computed, h, onMounted, reactive, ref } from 'vue'
import { PlusOutlined, ReloadOutlined } from '@ant-design/icons-vue'
import StatusBadge from './StatusBadge.vue'
import { message } from 'ant-design-vue'

import { deleteById, fetchPage, fetchRecord, postRecord, type CrudEndpoint, type DataRecord } from '../../api/admin'
import { usePermission } from '../../composables/usePermission'
import { useAuthStore } from '../../stores/auth'
import AdminLayout from '../../layouts/admin/index.vue'
const { t } = useLocale()

export interface CrudColumn {
  title: string
  dataIndex: string
  statusColors?: Record<string, 'success' | 'error'>
  format?: (value: unknown, record: DataRecord) => string
  width?: number
  ellipsis?: boolean
}

export interface CrudField extends FieldRules {
  label: string
  name: string
  generated?: boolean
  createOnly?: boolean
  nullable?: boolean
  type?: 'text' | 'password' | 'number' | 'textarea' | 'select'
  optionError?: string
  aliases?: Record<string, string>
  options?: Array<{ value: string | number; label: string }>
}

const props = defineProps<{
  title: string
  description: string
  endpoint: CrudEndpoint
  columns: CrudColumn[]
  fields: CrudField[]
  rowKey: string
  permissionPrefix: string
  numbered?: boolean
  embedded?: boolean
  filters?: (CrudField & { wide?: boolean })[]
}>()

const { hasPermission } = usePermission()
const authStore = useAuthStore()
const query = reactive<DataRecord>({ pageNum: 1, pageSize: 10 })
const filterValues = reactive<DataRecord>({})

function search(reset = false) {
  if (!reset && String(filterValues.keyword ?? '').trim().length > 256) {
    message.warning(tr('ui.form.keyword'))
    return
  }
  for (const filter of props.filters ?? []) {
    if (reset) delete filterValues[filter.name]
    const value = filterValues[filter.name]
    query[filter.name] = typeof value === 'string' ? value.trim() || undefined : value
  }
  query.pageNum = 1
  void loadData()
}

const rows = ref<DataRecord[]>([])
const total = ref(0)
const { loading, begin } = useLatestRequest()
const saving = ref(false)
const modalOpen = ref(false)
const editingId = ref('')
const errorMessage = ref('')
const formState = reactive<DataRecord>({})
function optionValue(field: CrudField, value: unknown) {
  return field.aliases?.[String(value)] ?? value
}

const editorFields = computed(() => props.fields.filter(field => !editingId.value || !field.createOnly))

const hasRowActions = computed(() => Boolean(props.endpoint.update || props.endpoint.delById))
const canAdd = computed(() => Boolean(props.endpoint.add) && props.fields.length > 0 && hasPermission(`${props.permissionPrefix}:add`))
const canUpdate = computed(() => Boolean(props.endpoint.update) && props.fields.length > 0 && hasPermission(`${props.permissionPrefix}:update`))
const canDelete = computed(() => Boolean(props.endpoint.delById) && hasPermission(`${props.permissionPrefix}:delete`))
const emptyDescription = computed(() => {
  if (canAdd.value) {
    return tr('ui.shell.no.records.in.0.select.add.to', [props.title])
  }
  return tr('ui.shell.no.records.in.0.refresh.or.check', [props.title])
})
const screens = Grid.useBreakpoint()
const tableColumns = computed(() => {
  const columns = props.columns.map(column => {
    const field = props.fields.find(item => item.name === column.dataIndex && item.type === 'select')
      ?? props.filters?.find(item => item.name === column.dataIndex && item.type === 'select')
    const { format, statusColors, ...definition } = column
    const base = { ellipsis: true, ...definition, title: t(column.title) }
    if (format) return { ...base, customRender: ({ text, record }: { text: unknown; record: DataRecord }) => format(text, record) }
    if (!field) return base
    const isStatus = statusColors || column.dataIndex === 'status' || column.dataIndex === 'fileStatus'
    return { ...base, customRender: ({ text }: { text: unknown }) => {
      const value = optionValue(field, text)
      const label = field.options?.find(option => option.value === value)?.label ?? String(text ?? '—')
      return isStatus ? h(StatusBadge, { value, tone: statusColors?.[String(text)] }, () => label) : label
    } }
  })
  const visibleColumns = props.numbered
    ? [{
      title: t('ui.shell.no'), dataIndex: 'rowNumber', width: 76, ellipsis: false,
      customRender: ({ index }: { index: number }) => String((Number(query.pageNum) - 1) * Number(query.pageSize) + index + 1),
    }, ...columns]
    : columns
  if (!hasRowActions.value) {
    return visibleColumns
  }
  return [
    ...visibleColumns,
    {
      title: t('ui.shell.actions'),
      dataIndex: 'actions',
      width: props.permissionPrefix === 'valueSet' ? 260 : 180,
      fixed: screens.value.md ? 'right' as const : undefined,
    },
  ]
})

function applySessionScope() {
  if (props.rowKey !== 'orgId' && authStore.session?.orgId) {
    query.orgId = authStore.session.orgId
  }
}

async function loadData() {
  const task = begin()
  applySessionScope()
  errorMessage.value = ''
  try {
    const page = await fetchPage<DataRecord>(props.endpoint.pageList, { ...query })
    if (!task.current()) return
    rows.value = page.list ?? []
    total.value = page.total ?? rows.value.length
  } catch (error: unknown) {
    if (!task.current()) return
    rows.value = []
    total.value = 0
    errorMessage.value = error instanceof Error ? error.message : tr('ui.shell.could.not.load.data')
    message.error(errorMessage.value)
  } finally {
    task.finish()
  }
}

const attempted = ref(false)
const errors = computed(() => {
  const result: Record<string, string> = {}
  if (attempted.value) {
    for (const field of editorFields.value) {
      if (!field.generated) result[field.name] = fieldError(field, formState[field.name])
    }
  }
  return result
})

function resetFormState() {
  attempted.value = false
  Object.keys(formState).forEach(key => delete formState[key])
}

function openCreate() {
  if (!canAdd.value) {
    return
  }
  editingId.value = ''
  resetFormState()
  props.fields.forEach((field) => {
    formState[field.name] = undefined
  })
  modalOpen.value = true
}

async function openEdit(record: DataRecord) {
  if (!canUpdate.value || loading.value) {
    return
  }
  const task = begin()
  try {
    const id = String(record[props.rowKey] ?? '')
    const detail = props.endpoint.selectById
      ? await fetchRecord(props.endpoint.selectById, props.endpoint.idField ?? props.rowKey, id)
      : record
    if (!task.current()) return
    editingId.value = id
    resetFormState()
    editorFields.value.forEach((field) => {
      formState[field.name] = optionValue(field, detail[field.name]) as string | number | boolean | null | undefined
    })
    modalOpen.value = true
  } catch (error: unknown) {
    if (task.current()) message.error(error instanceof Error ? error.message : tr('ui.shell.unable.to.load.record'))
  } finally {
    task.finish()
  }
}

async function saveRecord() {
  if (saving.value || (editingId.value ? !canUpdate.value : !canAdd.value)) return
  attempted.value = true
  if (Object.values(errors.value).some(Boolean)) return
  const url = editingId.value ? props.endpoint.update : props.endpoint.add
  if (!url) {
    message.warning(tr('ui.shell.no.save.endpoint.configured'))
    return
  }
  saving.value = true
  try {
    const creating = !editingId.value
    const payload: DataRecord = { ...formState }
    const clearFields = editorFields.value.filter(field => !creating && field.nullable
      && (payload[field.name] === null || payload[field.name] === undefined)).map(field => field.name)
    if (clearFields.length) payload.clearFields = clearFields
    props.fields.filter(field => field.generated).forEach(field => delete payload[field.name])
    if (editingId.value) {
      props.fields.filter(field => field.createOnly).forEach(field => delete payload[field.name])
    }
    if (editingId.value) {
      payload[props.rowKey] = editingId.value
    }
    await postRecord(url, payload)
    if (url.startsWith('/setting/')) window.dispatchEvent(new Event('peach:settings-changed'))
    message.success(t('common.saveSuccess'))
    modalOpen.value = false
    if (creating) {
      query.pageNum = 1
      for (const field of props.filters ?? []) {
        delete query[field.name]
        delete filterValues[field.name]
      }
    }
    await loadData()
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : tr('ui.shell.save.failed'))
  } finally {
    saving.value = false
  }
}

const deleting = ref(false)
async function removeRecord(record: DataRecord) {
  if (deleting.value) return
  if (!canDelete.value || !props.endpoint.delById) {
    message.warning(tr('ui.shell.no.delete.endpoint.configured'))
    return
  }
  const id = String(record[props.rowKey] ?? '')
  if (!id) {
    message.warning(tr('ui.shell.missing.record.key.cannot.delete'))
    return
  }
  deleting.value = true
  try {
    await deleteById(props.endpoint.delById, props.endpoint.idField ?? props.rowKey, id, props.endpoint.deleteMode)
    if (props.endpoint.delById.startsWith('/setting/')) window.dispatchEvent(new Event('peach:settings-changed'))
    message.success(t('common.deleteSuccess'))
    if (rows.value.length === 1 && Number(query.pageNum) > 1) query.pageNum = Number(query.pageNum) - 1
    await loadData()
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : tr('ui.shell.delete.failed'))
  } finally {
    deleting.value = false
  }
}

function handleTableChange(pagination: { current?: number; pageSize?: number }) {
  query.pageNum = pagination.current ?? 1
  query.pageSize = pagination.pageSize ?? 10
  void loadData()
}

onMounted(() => {
  applySessionScope()
  void loadData()
})
</script>

<template>
  <component :is="embedded ? 'section' : AdminLayout">
    <a-card class="admin-page-card">
      <template #title>
        <div class="page-heading">
          <div>
            <h2>{{ t(title) }}</h2>
            <p>{{ t(description) }}</p>
          </div>
          <a-space>
            <a-button :loading="loading" @click="loadData"><template #icon><ReloadOutlined /></template>{{ t('ui.shell.refresh') }}</a-button>
            <slot name="toolbar" :reload="() => search(true)" />
            <a-button v-if="canAdd" :disabled="loading" type="primary" @click="openCreate"><template #icon><PlusOutlined /></template>{{ t('common.create') }}</a-button>
          </a-space>
        </div>
      </template>

      <a-form v-if="filters?.length" :model="filterValues" layout="vertical" class="catalog-filters" @finish="search()">
        <a-form-item v-for="filter in filters" :key="filter.name" :class="{ 'filter-wide': filter.wide }" :label="t(filter.label)">
          <a-select v-if="filter.type === 'select'" v-model:value="filterValues[filter.name] as string | undefined"
            :aria-label="t(filter.label)" :options="filter.options" allow-clear :placeholder="tr('ui.shell.all')" />
          <a-input v-else :aria-label="t(filter.label)" v-model:value="filterValues[filter.name] as string | undefined" allow-clear />
        </a-form-item>
        <SearchActions :loading="loading" @reset="search(true)" />
      </a-form>
      <a-table
        class="admin-data-table"
        :columns="tableColumns"
        :data-source="rows"
        :row-key="rowKey"
        :loading="loading"
        :scroll="{ x: 'max-content' }"
        :pagination="{ current: Number(query.pageNum), pageSize: Number(query.pageSize), total, showSizeChanger: true }"
        @change="handleTableChange"
      >
        <template #emptyText>
          <a-result
            v-if="errorMessage"
            status="warning"
            :title="t('common.loadError')"
            :sub-title="errorMessage"
          >
            <template #extra>
              <a-button type="primary" @click="loadData">{{ tr('ui.shell.reload') }}</a-button>
            </template>
          </a-result>
          <a-empty v-else :description="emptyDescription" />
        </template>
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'actions'">
            <a-space>
              <slot name="rowActions" :record="record" />
              <a-button v-if="canUpdate" type="link" @click="openEdit(record as DataRecord)">{{ t('common.edit') }}</a-button>
              <a-popconfirm v-if="canDelete" :title="t('common.deleteConfirm')" @confirm="removeRecord(record as DataRecord)">
                <a-button type="link" danger>{{ t('ui.shell.delete') }}</a-button>
              </a-popconfirm>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <a-modal
      v-model:open="modalOpen"
      :title="(editingId ? t('common.edit') : t('common.create')) + ' ' + t(title)"
      :confirm-loading="saving"
      :closable="!saving" :keyboard="!saving" :mask-closable="!saving" :cancel-button-props="{ disabled: saving }"
      @ok="saveRecord"
    >
      <a-form layout="vertical">
        <slot name="editor-before" />
        <a-form-item v-for="field in editorFields" :key="field.name" :label="t(field.label)" :required="field.required && !field.generated"
          :validate-status="errors[field.name] ? 'error' : undefined" :help="errors[field.name] || undefined">
          <a-input v-if="field.generated" :value="formState[field.name] as string | undefined" disabled :placeholder="tr('ui.shell.generated.on.save')" />
          <a-input-password v-else-if="field.type === 'password'" v-model:value="formState[field.name] as string | undefined" autocomplete="new-password" />
          <a-select v-else-if="field.type === 'select'" v-model:value="formState[field.name] as string | number | undefined" :options="field.options" show-search option-filter-prop="label" allow-clear />
          <a-input-number
            v-else-if="field.type === 'number'"
            v-model:value="formState[field.name] as number | undefined"
            class="full-control"
          />
          <a-textarea
            v-else-if="field.type === 'textarea'"
            v-model:value="formState[field.name] as string | undefined"
            :rows="4"
          />
          <a-input v-else v-model:value="formState[field.name] as string | undefined" />
          <a-button v-if="field.nullable" size="small" type="link" @click="formState[field.name] = null">
            {{ t('common.clear') }}
          </a-button>
          <a-typography-text v-if="field.optionError" type="danger">{{ field.optionError }}</a-typography-text>
        </a-form-item>
      </a-form>
    </a-modal>
  </component>
</template>
