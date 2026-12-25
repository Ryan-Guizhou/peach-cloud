<script setup lang="ts">
import { useLocale } from '../../composables/useLocale'
import { computed, onMounted, reactive, ref } from 'vue'
import { message } from 'ant-design-vue'

import { deleteById, fetchPage, fetchRecord, postRecord, type CrudEndpoint, type DataRecord } from '../../api/admin'
import { usePermission } from '../../composables/usePermission'
import { useAuthStore } from '../../stores/auth'
import AdminLayout from '../../layouts/admin/index.vue'
const { t } = useLocale()

export interface CrudColumn {
  title: string
  dataIndex: string
  format?: (value: unknown) => string
  width?: number
  ellipsis?: boolean
}

export interface CrudField {
  label: string
  name: string
  required?: boolean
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
  embedded?: boolean
  filters?: CrudField[]
}>()

const { hasPermission } = usePermission()
const authStore = useAuthStore()
const query = reactive<DataRecord>({ pageNum: 1, pageSize: 10 })
const rows = ref<DataRecord[]>([])
const total = ref(0)
const loading = ref(false)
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
    return `暂无${props.title}数据，可点击右上角新增创建第一条记录。`
  }
  return `暂无${props.title}数据，可点击刷新重新获取，或确认当前账号是否有对应权限。`
})
const tableColumns = computed(() => {
  const columns = props.columns.map(column => {
    const field = props.fields.find(item => item.name === column.dataIndex && item.type === 'select')
    const { format, ...definition } = column
    const base = { ellipsis: true, ...definition, title: t(column.title) }
    if (format) return { ...base, customRender: ({ text }: { text: unknown }) => format(text) }
    if (!field) return base
    return { ...base, customRender: ({ text }: { text: unknown }) => {
      const value = optionValue(field, text)
      return field.options?.find(option => option.value === value)?.label ?? String(text ?? '')
    } }
  })
  if (!hasRowActions.value) {
    return columns
  }
  return [
    ...columns,
    {
      title: t('操作'),
      dataIndex: 'actions',
      width: props.permissionPrefix === 'valueSet' ? 260 : 180,
      fixed: 'right' as const,
    },
  ]
})

function applySessionScope() {
  if (authStore.session?.orgId) {
    query.orgId = authStore.session.orgId
  }
}

async function loadData() {
  applySessionScope()
  loading.value = true
  errorMessage.value = ''
  try {
    const page = await fetchPage<DataRecord>(props.endpoint.pageList, query)
    rows.value = page.list ?? []
    total.value = page.total ?? rows.value.length
  } catch (error: unknown) {
    rows.value = []
    total.value = 0
    errorMessage.value = error instanceof Error ? error.message : '加载数据失败'
    message.error(errorMessage.value)
  } finally {
    loading.value = false
  }
}

function resetFormState() {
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
  loading.value = true
  try {
    const id = String(record[props.rowKey] ?? '')
    const detail = props.endpoint.selectById
      ? await fetchRecord(props.endpoint.selectById, props.endpoint.idField ?? props.rowKey, id)
      : record
    editingId.value = id
    resetFormState()
    editorFields.value.forEach((field) => {
      formState[field.name] = optionValue(field, detail[field.name]) as string | number | boolean | null | undefined
    })
    modalOpen.value = true
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : '加载记录失败')
  } finally {
    loading.value = false
  }
}

function validateRequiredFields(): boolean {
  const missingField = editorFields.value.find((field) => {
    const value = formState[field.name]
    return !field.generated && field.required && (value === undefined || value === null || String(value).trim().length === 0)
  })
  if (!missingField) {
    return true
  }
  message.warning(t('common.required', '请填写必填字段') + ': ' + t(missingField.label))
  return false
}

async function saveRecord() {
  if (saving.value || (editingId.value ? !canUpdate.value : !canAdd.value)) return
  if (!validateRequiredFields()) {
    return
  }
  const url = editingId.value ? props.endpoint.update : props.endpoint.add
  if (!url) {
    message.warning('当前接口未配置保存地址')
    return
  }
  saving.value = true
  try {
    const payload: DataRecord = { ...formState }
    const clearFields = props.fields.filter(field => field.nullable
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
    window.dispatchEvent(new Event('peach:settings-changed'))
    message.success(t('common.saveSuccess', '保存成功'))
    modalOpen.value = false
    await loadData()
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : '保存失败')
  } finally {
    saving.value = false
  }
}

async function removeRecord(record: DataRecord) {
  if (!canDelete.value || !props.endpoint.delById) {
    message.warning('当前接口未配置删除地址')
    return
  }
  const id = String(record[props.rowKey] ?? '')
  if (!id) {
    message.warning('缺少主键，无法删除')
    return
  }
  try {
    await deleteById(props.endpoint.delById, props.endpoint.idField ?? props.rowKey, id, props.endpoint.deleteMode)
    window.dispatchEvent(new Event('peach:settings-changed'))
    message.success(t('common.deleteSuccess', '删除成功'))
    await loadData()
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : '删除失败')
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
            <a-button @click="loadData">{{ t('刷新') }}</a-button>
            <a-button v-if="canAdd" type="primary" @click="openCreate">{{ t('新增') }}</a-button>
          </a-space>
        </div>
      </template>

      <a-form v-if="filters?.length" layout="inline" style="margin-bottom:16px" @finish="query.pageNum = 1; loadData()">
        <a-form-item v-for="filter in filters" :key="filter.name" :label="t(filter.label)">
          <a-select v-if="filter.type === 'select'" v-model:value="query[filter.name] as string | undefined"
            :options="filter.options" allow-clear style="min-width:140px" />
          <a-input v-else v-model:value="query[filter.name] as string | undefined" allow-clear style="max-width:180px" />
        </a-form-item>
        <a-button html-type="submit">{{ t('查询', '查询') }}</a-button>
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
            :title="t('common.loadError', '数据加载失败')"
            :sub-title="errorMessage"
          >
            <template #extra>
              <a-button type="primary" @click="loadData">重新加载</a-button>
            </template>
          </a-result>
          <a-empty v-else :description="emptyDescription" />
        </template>
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'actions'">
            <a-space>
              <slot name="rowActions" :record="record" />
              <a-button v-if="canUpdate" type="link" @click="openEdit(record as DataRecord)">{{ t('编辑') }}</a-button>
              <a-popconfirm v-if="canDelete" :title="t('common.deleteConfirm', '确认删除该记录？')" @confirm="removeRecord(record as DataRecord)">
                <a-button type="link" danger>{{ t('删除') }}</a-button>
              </a-popconfirm>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <a-modal
      v-model:open="modalOpen"
      :title="(editingId ? t('common.edit','编辑') : t('common.create','新增')) + ' ' + t(title)"
      :confirm-loading="saving"
      @ok="saveRecord"
    >
      <a-form layout="vertical">
        <slot name="editor-before" />
        <a-form-item v-for="field in editorFields" :key="field.name" :label="t(field.label)" :required="field.required && !field.generated">
          <a-input v-if="field.generated" :value="formState[field.name] as string | undefined" disabled placeholder="保存后自动生成" />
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
            {{ t('common.clear', '清空') }}
          </a-button>
          <a-typography-text v-if="field.optionError" type="danger">{{ field.optionError }}</a-typography-text>
        </a-form-item>
      </a-form>
    </a-modal>
  </component>
</template>
