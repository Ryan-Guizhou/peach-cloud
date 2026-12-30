<script setup lang="ts">
import StatusBadge from '../../../components/admin/StatusBadge.vue'
import {
  Button as AButton,
  Card as ACard,
  Empty as AEmpty,
  Form as AForm,
  FormItem as AFormItem,
  Input as AInput,
  InputPassword as AInputPassword,
  Modal as AModal,
  Popconfirm as APopconfirm,
  Select as ASelect,
  Space as ASpace,
  Table as ATable,
  Tag as ATag,
  Textarea as ATextarea,
} from 'ant-design-vue'
import { useLatestRequest } from '../../../composables/useLatestRequest'
import SearchActions from '../../../components/admin/SearchActions.vue'
import { tr } from '../../../composables/translations'

import { computed, onMounted, reactive, ref } from 'vue'
import { message } from 'ant-design-vue'

import { deleteStorageInstance, fetchStorageInstances, saveStorageInstance } from '../../../api/file'
import type { DataRecord } from '../../../api/admin'
import { usePermission } from '../../../composables/usePermission'
import AdminLayout from '../../../layouts/admin/index.vue'

const { hasPermission } = usePermission()
const { loading, begin } = useLatestRequest()
const saving = ref(false)
const modalOpen = ref(false)
const rows = ref<DataRecord[]>([])
const keyword = ref('')
const enabled = ref<number>()
const pagination = reactive({ current: 1, pageSize: 10, showSizeChanger: true })
const filters = reactive<{ keyword?: string; enabled?: number }>({})
const storeTypes = ['LOCAL', 'MINIO', 'S3', 'OSS', 'OBS', 'COS', 'BOS', 'CEPH']
const choices = computed(() => [{ value: 1, label: tr('common.enable') }, { value: 0, label: tr('common.disable') }])

function search(reset = false) {
  if (reset) {
    keyword.value = ''
    enabled.value = undefined
  }
  filters.keyword = keyword.value?.trim() || undefined
  filters.enabled = enabled.value
  pagination.current = 1
  return loadData()
}

function changePage(page: { current?: number; pageSize?: number }) {
  pagination.current = page.current ?? 1
  pagination.pageSize = page.pageSize ?? 10
}

const editingId = ref('')
const formState = reactive<DataRecord>({})

const canAdd = computed(() => hasPermission('storageInstance:add'))
const columns = computed(() => ([
  { title: tr('ui.shell.no'), key: 'rowNumber', width: 76, customRender: ({ index }: { index: number }) => (pagination.current - 1) * pagination.pageSize + index + 1 },
  { title: tr('ui.file.instance.name'), dataIndex: 'instanceName', ellipsis: true },
  { title: tr('ui.file.storage.type'), dataIndex: 'storeType', width: 130 },
  { title: tr('ui.file.endpoint'), dataIndex: 'endpoint', ellipsis: true },
  { title: tr('ui.file.bucket'), dataIndex: 'bucketName', ellipsis: true },
  { title: tr('ui.file.enabled.status'), dataIndex: 'enabled', width: 110 },
  { title: tr('ui.file.built.in'), dataIndex: 'builtIn', width: 90 },
  { title: tr('ui.shell.actions'), dataIndex: 'actions', width: 160, fixed: 'right' as const },
]))

async function loadData() {
  const task = begin()
  try {
    const result = await fetchStorageInstances({ ...filters })
    if (task.current()) {
      rows.value = result
      pagination.current = Math.min(pagination.current, Math.max(1, Math.ceil(result.length / pagination.pageSize)))
    }
  } catch (error: unknown) {
    if (!task.current()) return
    rows.value = []
    message.error(error instanceof Error ? error.message : tr('ui.file.failed.to.load.storage.instances'))
  } finally {
    task.finish()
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
  Object.assign(formState, { storeType: 'LOCAL', enabled: 1, pathStyleAccess: 0 })
  modalOpen.value = true
}

function openEdit(record: DataRecord) {
  if (!hasPermission('storageInstance:update')) {
    return
  }
  editingId.value = String(record.instanceId ?? '')
  resetFormState()
  if (!editingId.value) return
  for (const key of ['instanceId', 'instanceName', 'storeType', 'endpoint', 'region', 'bucketName', 'prefix',
    'accessKey', 'rootPath', 'domain', 'pathStyleAccess', 'publicRead', 'enabled', 'remark']) {
    formState[key] = record[key]
  }
  modalOpen.value = true
}

function validateForm(): boolean {
  if (!String(formState.instanceName ?? '').trim()) {
    message.warning(tr('ui.file.enter.an.instance.name'))
    return false
  }
  if (!String(formState.storeType ?? '').trim()) {
    message.warning(tr('ui.file.enter.a.storage.type'))
    return false
  }
  const root = String(formState.rootPath ?? '')
  if (formState.storeType === 'LOCAL' && (!root.trim() || /[:\\]/.test(root)
    || root.split('/').some(part => !part.trim() || part === '.' || part === '..'))) {
    message.warning(tr('ui.file.rootHint'))
    return false
  }
  if (formState.storeType !== 'LOCAL' && (!formState.bucketName || (!editingId.value && (!formState.accessKey || !formState.secretKey)) || (formState.accessKey && !formState.secretKey))) {
    message.warning(tr('ui.file.providerRequired'))
    return false
  }
  return true
}

async function saveData() {
  if (saving.value || !hasPermission(editingId.value ? 'storageInstance:update' : 'storageInstance:add') || !validateForm()) {
    return
  }
  saving.value = true
  try {
    const payload = { ...formState }
    if (payload.storeType === 'LOCAL') {
      delete payload.secretKey
      delete payload.accessKey
    }
    await saveStorageInstance(payload, Boolean(editingId.value))
    message.success(tr('common.saveSuccess'))
    modalOpen.value = false
    await search(true)
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : tr('ui.shell.save.failed'))
  } finally {
    delete formState.secretKey
    saving.value = false
  }
}

async function removeRecord(record: DataRecord) {
  if (!hasPermission('storageInstance:delete')) {
    return
  }
  const instanceId = String(record.instanceId ?? '')
  if (!instanceId) {
    message.warning(tr('ui.file.cannot.delete.without.an.instance.id'))
    return
  }
  try {
    await deleteStorageInstance(instanceId)
    message.success(tr('common.deleteSuccess'))
    await loadData()
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : tr('ui.shell.delete.failed'))
  }
}

function enabledText(value: unknown): string {
  return Number(value) === 1 ? tr('common.enable') : tr('common.disable')
}

function booleanText(value: unknown): string {
  return Number(value) === 1 ? tr('ui.file.yes') : tr('ui.file.no')
}

onMounted(loadData)
</script>

<template>
  <AdminLayout>
    <a-card class="admin-page-card">
      <template #title>
        <div class="page-heading">
          <div>
            <h2>{{ tr('ui.shell.storage.instances') }}</h2>
            <p>{{ tr('ui.file.configure.storage.providers.and.enable.or.disable') }}</p>
          </div>
          <a-space>
            <a-button :loading="loading" @click="loadData">{{ tr('ui.shell.refresh') }}</a-button>
            <a-button v-if="canAdd" type="primary" @click="openCreate">{{ tr('common.create') }}</a-button>
          </a-space>
        </div>
      </template>
      <a-form :model="{ keyword, enabled }" layout="inline" class="storage-filters" @finish="search()">
        <a-input v-model:value="keyword" :maxlength="256" :aria-label="tr('ui.file.find.storage.instances')" :placeholder="tr('ui.file.name.storage.type.or.bucket')" allow-clear style="width:240px" />
        <a-select v-model:value="enabled" :aria-label="tr('ui.file.enabled.status')" :placeholder="tr('ui.file.all.statuses')" allow-clear style="width:140px"
          :options="[{ value: 1, label: tr('common.enable') }, { value: 0, label: tr('common.disable') }]" />
        <SearchActions :loading="loading" @reset="search(true)" />
      </a-form>
      <a-table
        class="admin-data-table"
        :loading="loading"
        :data-source="rows"
        row-key="instanceId"
        :pagination="pagination"
        @change="changePage"
        :columns="columns"
        :scroll="{ x: 'max-content' }"
      >
        <template #emptyText>
          <a-empty :description="filters.keyword || filters.enabled !== undefined ? tr('ui.file.no.matching.storage.instances') : tr('ui.file.no.storage.instances')" />
        </template>
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'storeType' && record.storeType === 'LOCAL'">{{ tr('ui.file.local') }}</template>
          <StatusBadge v-else-if="column.dataIndex === 'enabled'" :value="record.enabled">
            {{ enabledText(record.enabled) }}
          </StatusBadge>
          <a-tag v-else-if="column.dataIndex === 'builtIn'" :color="Number(record.builtIn) === 1 ? 'blue' : 'default'">
            {{ booleanText(record.builtIn) }}
          </a-tag>
          <a-space v-else-if="column.dataIndex === 'actions'">
            <a-button v-if="hasPermission('storageInstance:update')" type="link" @click="openEdit(record as DataRecord)">{{ tr('common.edit') }}</a-button>
            <a-popconfirm
              v-if="hasPermission('storageInstance:delete')"
              :title="tr('ui.file.delete.this.storage.instance')"
              @confirm="removeRecord(record as DataRecord)"
            >
              <a-button type="link" danger>{{ tr('ui.shell.delete') }}</a-button>
            </a-popconfirm>
          </a-space>
        </template>
      </a-table>
    </a-card>

    <a-modal v-model:open="modalOpen" :title="tr('ui.shell.storage.instances')" :confirm-loading="saving" :mask-closable="!saving" :keyboard="!saving" :closable="!saving" :cancel-button-props="{ disabled: saving }" @cancel="resetFormState" @ok="saveData">
      <a-form layout="vertical">
        <a-form-item :label="tr('ui.file.instance.name')" required>
          <a-input :maxlength="128" v-model:value="formState.instanceName as string | undefined" />
        </a-form-item>
        <a-form-item :label="tr('ui.file.storage.type')" required>
          <a-select v-model:value="formState.storeType as string" :disabled="!!editingId"
            :options="storeTypes.map(value => ({ value, label: value === 'LOCAL' ? tr('ui.file.local') : value }))" />
        </a-form-item>
        <template v-if="formState.storeType !== 'LOCAL'">
        <a-form-item :label="tr('ui.file.endpoint')">
          <a-input :maxlength="512" v-model:value="formState.endpoint as string | undefined" />
        </a-form-item>
        <a-form-item :label="tr('ui.file.region')">
          <a-input :maxlength="64" v-model:value="formState.region as string | undefined" />
        </a-form-item>
        <a-form-item :label="tr('ui.file.accessKey')" :required="!editingId">
          <a-input :maxlength="256" v-model:value="formState.accessKey as string" autocomplete="off" :placeholder="editingId ? tr('ui.file.keepSecret') : ''" />
        </a-form-item>
        <a-form-item :label="tr('ui.file.secretKey')" :required="!editingId">
          <a-input-password v-model:value="formState.secretKey as string" autocomplete="new-password" :placeholder="editingId ? tr('ui.file.keepSecret') : ''" />
        </a-form-item>
        <a-form-item :label="tr('ui.file.pathStyle')">
          <a-select v-model:value="formState.pathStyleAccess as number" :options="choices" />
        </a-form-item>
        </template>
        <a-form-item :label="tr('ui.file.bucket')" :required="formState.storeType !== 'LOCAL'">
          <a-input :maxlength="128" v-model:value="formState.bucketName as string | undefined" />
        </a-form-item>
        <a-form-item :label="tr('ui.file.prefix')">
          <a-input :maxlength="512" v-model:value="formState.prefix as string | undefined" />
        </a-form-item>
        <a-form-item v-if="formState.storeType === 'LOCAL'" :label="tr('ui.file.root')" required>
          <a-input v-model:value="formState.rootPath as string | undefined" :placeholder="tr('ui.file.rootHint')" :maxlength="512" />
        </a-form-item>
        <a-form-item :label="tr('ui.file.access.domain')">
          <a-input :maxlength="512" v-model:value="formState.domain as string | undefined" />
        </a-form-item>
        <a-form-item :label="tr('ui.file.enabled.status')">
          <a-select v-model:value="formState.enabled as number" :options="choices" />
        </a-form-item>
        <a-form-item :label="tr('ui.file.notes')">
          <a-textarea :maxlength="512" v-model:value="formState.remark as string | undefined" :rows="3" />
        </a-form-item>
      </a-form>
    </a-modal>
  </AdminLayout>
</template>
