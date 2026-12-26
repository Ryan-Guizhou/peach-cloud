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
  Popconfirm as APopconfirm,
  Select as ASelect,
  Space as ASpace,
  Table as ATable,
} from 'ant-design-vue'
import { useLatestRequest } from '../../../composables/useLatestRequest'
import { tr } from '../../../composables/translations'

import { computed, onMounted, ref } from 'vue'
import { message } from 'ant-design-vue'

import {
  createStorageDirectory,
  deleteStorageObject,
  fetchEnabledStorageInstances,
  fetchStorageObjects,
} from '../../../api/file'
import type { DataRecord } from '../../../api/admin'
import { usePermission } from '../../../composables/usePermission'
import FileUploadButton from '../../../components/admin/FileUploadButton.vue'
import AdminLayout from '../../../layouts/admin/index.vue'

const { hasPermission } = usePermission()
const { loading, begin } = useLatestRequest()
const instanceId = ref('')
const currentPath = ref('')
const pathInput = ref('')
const nextToken = ref<string>()
const busy = ref(false)
const errorText = ref('')
const newDirectory = ref('')
const instances = ref<DataRecord[]>([])
const rows = ref<DataRecord[]>([])

const hasInstance = computed(() => instanceOptions.value.length > 0)
const instanceOptions = computed(() => instances.value.map(item => ({
  label: String(item.instanceName ?? item.instanceId ?? tr('ui.shell.storage.instances')),
  value: String(item.instanceId ?? ''),
})).filter(item => item.value.length > 0))
const emptyDescription = computed(() => {
  if (!hasInstance.value) {
    return tr('ui.file.no.storage.instances.enabled.add.and.enable')
  }
  return tr('ui.file.this.path.is.empty.change.paths.refresh')
})
const columns = computed(() => ([
  { title: tr('ui.file.object.key'), dataIndex: 'objectKey', ellipsis: true },
  { title: tr('ui.file.name'), dataIndex: 'name', ellipsis: true },
  { title: tr('ui.file.size'), dataIndex: 'size', width: 120 },
  { title: tr('ui.file.type'), dataIndex: 'type', width: 120 },
  { title: tr('ui.file.last.modified'), dataIndex: 'lastModified', width: 190 },
  { title: tr('ui.shell.actions'), dataIndex: 'actions', width: 120, fixed: 'right' as const },
]))

function normalized(path: string) {
  return path.trim().replace(/^\/+|\/+$/g, '')
}

async function loadObjects(path = currentPath.value, more = false, reload = false) {
  if (busy.value) return
  const task = begin()
  errorText.value = ''
  if (!more) {
    rows.value = []
    nextToken.value = undefined
  }
  try {
    if (reload) {
      const available = await fetchEnabledStorageInstances()
      if (!task.current()) return
      instances.value = available
      if (!instanceOptions.value.some(item => item.value === instanceId.value)) {
        instanceId.value = instanceOptions.value[0]?.value ?? ''
        path = ''
      }
    }
    currentPath.value = normalized(path)
    pathInput.value = currentPath.value
    if (!instanceId.value) return
    const prefix = currentPath.value ? currentPath.value + '/' : ''
    const page = await fetchStorageObjects(instanceId.value, prefix, more ? nextToken.value : undefined)
    if (!task.current()) return
    const unique = new Map((more ? rows.value : []).map(item => [item.objectKey, item]))
    for (const item of page.items) {
      if (item.objectKey !== prefix) unique.set(item.objectKey, item)
    }
    rows.value = [...unique.values()]
    nextToken.value = page.truncated ? page.nextContinuationToken : undefined
  } catch (error: unknown) {
    if (task.current()) errorText.value = error instanceof Error ? error.message : tr('ui.file.unable.to.list.objects')
  } finally {
    task.finish()
  }
}

async function mutate(action: () => Promise<void>, success: string) {
  if (busy.value || loading.value || !instanceId.value) return
  busy.value = true
  try {
    await action()
    message.success(tr(success))
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : tr('ui.shell.save.failed'))
    return
  } finally {
    busy.value = false
  }
  await loadObjects()
}

async function createDirectory() {
  if (!hasPermission('objectBrowser:add')) return
  const directory = normalized(newDirectory.value)
  if (!directory || directory.split('/').some(part => !part || part === '..' || part === '.')) {
    message.warning(tr('ui.file.enter.a.directory.name'))
    return
  }
  await mutate(async () => {
    await createStorageDirectory(instanceId.value, [currentPath.value, directory].filter(Boolean).join('/'))
    newDirectory.value = ''
  }, 'ui.file.directory.created')
}

async function removeObject(record: DataRecord) {
  if (!hasPermission('objectBrowser:delete') || record.directory || !record.objectKey || !rows.value.includes(record)) return
  await mutate(() => deleteStorageObject(instanceId.value, String(record.objectKey)), 'ui.file.object.deleted')
}

onMounted(() => loadObjects('', false, true))
</script>

<template>
  <AdminLayout>
    <a-card class="admin-page-card">
      <template #title>
        <div class="page-heading">
          <div>
            <h2>{{ tr('ui.shell.object.browser') }}</h2>
            <p>{{ tr('ui.file.browse.storage.objects.create.directories.and.delete') }}</p>
          </div>
          <a-space>
            <FileUploadButton :target="{ instanceId, path: currentPath }" :disabled="!instanceId || loading || busy || !!errorText"
              @busy="busy = $event" @uploaded="busy = false; loadObjects()" />
            <a-button :loading="loading" :disabled="busy" @click="loadObjects(currentPath, false, true)">{{ tr('ui.shell.refresh') }}</a-button>
          </a-space>
        </div>
      </template>
      <a-form layout="vertical" class="catalog-filters">
        <a-form-item :label="tr('ui.shell.storage.instances')">
          <a-select
            v-model:value="instanceId"
            class="context-select"
            :options="instanceOptions"
            :placeholder="tr('ui.file.select.storage.instance')"
            :disabled="busy || loading" @change="loadObjects('')"
          />
        </a-form-item>
        <a-form-item :label="tr('ui.file.path')">
          <a-input-search v-model:value="pathInput" placeholder="/" :disabled="busy || loading || !hasInstance"
            @search="loadObjects(pathInput)" />
        </a-form-item>
        <a-form-item v-if="hasPermission('objectBrowser:add')" :label="tr('ui.file.new.directory')">
          <a-input v-model:value="newDirectory" :placeholder="tr('ui.file.for.example.reports.2026')" :disabled="busy || loading" @press-enter.prevent="createDirectory" />
        </a-form-item>
        <a-form-item>
          <a-button
            v-if="hasPermission('objectBrowser:add')"
            type="primary"
            :disabled="busy || loading || !hasInstance"
            @click="createDirectory"
          >
            {{ tr('ui.file.create.directory') }}
          </a-button>
        </a-form-item>
      </a-form>
      <a-alert v-if="errorText" type="error" show-icon :message="errorText" />
      <a-button v-if="currentPath" :disabled="busy || loading" @click="loadObjects(currentPath.split('/').slice(0, -1).join('/'))">
        ↑ {{ currentPath }}
      </a-button>
      <a-table
        class="admin-section admin-data-table"
        :loading="loading"
        :data-source="rows"
        row-key="objectKey"
        :columns="columns"
        :scroll="{ x: 'max-content' }"
      >
        <template #emptyText>
          <a-empty :description="emptyDescription" />
        </template>
        <template #bodyCell="{ column, record }">
          <a-button v-if="column.dataIndex === 'name' && record.directory" type="link" :disabled="loading || busy"
            @click="loadObjects(String(record.path))">{{ record.name }}/</a-button>
          <template v-else-if="column.dataIndex === 'type'">{{ record.directory ? tr('ui.file.folder') : record.contentType || tr('ui.file.object') }}</template>
          <a-popconfirm
            v-else-if="column.dataIndex === 'actions' && !record.directory && hasPermission('objectBrowser:delete')"
            :title="tr('ui.file.delete.this.object')"
            @confirm="removeObject(record as DataRecord)"
          >
            <a-button type="link" danger :disabled="busy || loading">{{ tr('ui.shell.delete') }}</a-button>
          </a-popconfirm>
        </template>
      </a-table>
      <a-button v-if="nextToken" :loading="loading" :disabled="busy" @click="loadObjects(currentPath, true)">{{ tr('ui.file.more') }}</a-button>
    </a-card>
  </AdminLayout>
</template>
