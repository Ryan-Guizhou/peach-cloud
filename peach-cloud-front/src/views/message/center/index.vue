<script setup lang="ts">
import StatusBadge from '../../../components/admin/StatusBadge.vue'
import {
  Badge as ABadge,
  Button as AButton,
  Card as ACard,
  Divider as ADivider,
  Empty as AEmpty,
  Modal as AModal,
  Result as AResult,
  Select as ASelect,
  Space as ASpace,
  TabPane as ATabPane,
  Table as ATable,
  Tabs as ATabs,
  TypographyText as ATypographyText,
} from 'ant-design-vue'
import { tr } from '../../../composables/translations'

import { useRoute, useRouter } from 'vue-router'
import NoticeCards from '../../../components/admin/NoticeCards.vue'
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { message } from 'ant-design-vue'

import { fetchMessagePage, readAllMessages, readMessage } from '../../../api/message'
import type { DataRecord } from '../../../api/admin'
import { useWebSocketStore } from '../../../stores/websocket'
import { useLocale } from '../../../composables/useLocale'
import AdminLayout from '../../../layouts/admin/index.vue'

type MessageCategory = 'message' | 'announcement' | 'todo'

const route = useRoute()
const router = useRouter()
const activeCategory = computed<MessageCategory>(() => {
  const key = route.query.category
  return key === 'announcement' || key === 'todo' ? key : 'message'
})
const loading = ref(false)
const { t } = useLocale()
const socket = useWebSocketStore()
const unreadCount = computed(() => socket.unreadCount)
const detail = ref<DataRecord>()
const reading = ref(false)
let requestId = 0

function messageText(row: DataRecord, field: 'title' | 'content') {
  const key = String(row[field + 'MessageKey'] || '')
  const fallback = String(row[field] || key || (field === 'title' ? tr('ui.message.untitled') : tr('ui.message.no.content')))
  return key ? t(key, fallback) : fallback
}
const rows = ref<DataRecord[]>([])
const total = ref(0)
const errorMessage = ref('')
const query = reactive({ pageNum: 1, pageSize: 10, readFlag: undefined as number | undefined })

const categoryTitle = computed(() => {
  const titleMap: Record<MessageCategory, string> = {
    message: tr('ui.shell.notifications'),
    announcement: tr('ui.shell.announcements'),
    todo: tr('ui.shell.to.do'),
  }
  return titleMap[activeCategory.value]
})
const emptyDescription = computed(() => tr('ui.message.no.records.in.0.notifications.update.automatically', [categoryTitle.value]))
const typeLabels = computed(() => (new Map([
  ['SYSTEM', tr('ui.message.system.message')], ['NOTICE', tr('ui.message.notification')], ['CUSTOM', tr('ui.message.custom.message')],
  ['APPROVAL', tr('ui.message.approval')], ['TASK', tr('ui.message.task.message')], ['INFO', tr('ui.message.information')],
  ['WARNING', tr('ui.message.warning')], ['MAINTENANCE', tr('ui.message.maintenance')], ['PROMOTION', tr('ui.message.promotion')],
])))
const sources = computed(() => (new Map([['MESSAGE', tr('ui.shell.notifications')], ['ANNOUNCEMENT', tr('ui.shell.announcements')], ['TODO', tr('ui.shell.to.do')], ['CUSTOM', tr('ui.message.custom')]])))
function sourceLabel(value: unknown) {
  return sources.value.get(String(value)) ?? String(value || '—')
}
const columns = computed(() => ([
  { title: tr('ui.message.title'), dataIndex: 'title', ellipsis: true },
  { title: tr('ui.file.type'), dataIndex: 'messageType', width: 130 },
  { title: tr('ui.message.source'), dataIndex: 'sourceType', width: 130 },
  { title: tr('ui.shell.status'), dataIndex: 'readFlag', width: 110 },
  { title: tr('ui.file.created'), dataIndex: 'createdTime', width: 190 },
  { title: tr('ui.shell.actions'), dataIndex: 'actions', width: 120, fixed: 'right' as const },
]))

function refreshCount() {
  void socket.refreshUnreadCount().catch(() => message.warning(tr('ui.shell.unable.to.refresh.unread.counts')))
}

async function loadData() {
  const current = ++requestId
  loading.value = true
  errorMessage.value = ''
  try {
    const page = await fetchMessagePage(activeCategory.value, { ...query })
    if (current !== requestId) return
    rows.value = page.list ?? []
    total.value = page.total ?? rows.value.length
    refreshCount()
  } catch (error: unknown) {
    if (current !== requestId) return
    rows.value = []
    total.value = 0
    errorMessage.value = error instanceof Error ? error.message : tr('ui.message.could.not.load.messages')
    message.error(errorMessage.value)
  } finally {
    if (current === requestId) loading.value = false
  }
}

async function markRead(record: DataRecord) {
  const messageId = String(record.id ?? record.messageId ?? '')
  if (!messageId) {
    message.warning(tr('ui.message.missing.message.id'))
    return
  }
  await updateReadStatus(() => readMessage(messageId))
}

async function updateReadStatus(action: () => Promise<void>) {
  if (reading.value) return
  reading.value = true
  try {
    await action()
    if (detail.value) detail.value.readFlag = 1
    await loadData()
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : tr('ui.message.could.not.update.read.status'))
  } finally {
    reading.value = false
  }
}

function markAllRead() {
  return updateReadStatus(() => readAllMessages(activeCategory.value))
}

function openDetail(row: DataRecord) {
  if (reading.value) return
  detail.value = row
  if (Number(row.readFlag) !== 1) void markRead(row)
}

function changeFilter(value?: number) {
  query.readFlag = value
  query.pageNum = 1
  void loadData()
}

watch(activeCategory, () => {
  detail.value = undefined
  rows.value = []
  total.value = 0
  query.pageNum = 1
  void loadData()
})

function handleCategoryChange(key: string | number) {
  void router.replace({ query: { ...route.query, category: String(key) } })
}

function handleTableChange(pagination: { current?: number; pageSize?: number }) {
  query.pageNum = pagination.current ?? 1
  query.pageSize = pagination.pageSize ?? 10
  void loadData()
}

function readFlagText(value: unknown): string {
  return Number(value) === 1 ? tr('notice.read') : tr('notice.unread')
}

watch(unreadCount, (count, previous) => {
  if (count > previous && !loading.value) void loadData()
})
onMounted(loadData)
onBeforeUnmount(() => { ++requestId })
</script>

<template>
  <AdminLayout>
    <a-card class="admin-page-card">
      <template #title>
        <div class="page-heading">
          <div>
            <h2>{{ tr('message.center.title') }}</h2>
            <p>{{ tr('ui.message.view.notifications.announcements.and.tasks.unread.counts') }}</p>
          </div>
          <a-space>
            <a-badge :count="unreadCount">
              <span class="ws-status ws-status--connected">{{ tr('notice.unread') }}</span>
            </a-badge>
            <a-select :value="query.readFlag" allow-clear :placeholder="tr('ui.file.all.statuses')" style="width: 120px"
              :options="[{ value: 0, label: tr('notice.unread') }, { value: 1, label: tr('notice.read') }]" @change="value => changeFilter(typeof value === 'number' ? value : undefined)" />
            <a-button @click="loadData">{{ tr('ui.shell.refresh') }}</a-button>
            <a-button :loading="reading" type="primary" @click="markAllRead">{{ activeCategory === 'announcement' ? tr('ui.message.mark.all.other.announcements.as.read') : tr('ui.message.mark.category.as.read') }}</a-button>
          </a-space>
        </div>
      </template>
      <a-tabs :active-key="activeCategory" @change="handleCategoryChange">
        <a-tab-pane key="message" :tab="t('ui.shell.notifications')" />
        <a-tab-pane key="announcement" :tab="t('ui.shell.announcements')" />
        <a-tab-pane key="todo" :tab="t('ui.shell.to.do')" />
      </a-tabs>
      <NoticeCards v-if="activeCategory === 'announcement'" @read="refreshCount" />
      <a-divider v-if="activeCategory === 'announcement'">{{ tr('ui.message.other.announcements') }}</a-divider>
      <a-table
        class="admin-data-table"
        :loading="loading"
        :data-source="rows"
        row-key="id"
        :pagination="{ current: query.pageNum, pageSize: query.pageSize, total, showSizeChanger: true }"
        :columns="columns"
        :scroll="{ x: 'max-content' }"
        @change="handleTableChange"
      >
        <template #emptyText>
          <a-result
            v-if="errorMessage"
            status="warning"
            :title="tr('ui.message.message.loading.failed')"
            :sub-title="errorMessage"
          >
            <template #extra>
              <a-button type="primary" @click="loadData">{{ tr('ui.shell.reload') }}</a-button>
            </template>
          </a-result>
          <a-empty v-else :description="emptyDescription" />
        </template>
        <template #bodyCell="{ column, record }">
          <a-button v-if="column.dataIndex === 'title'" type="link" @click="openDetail(record as DataRecord)">
            {{ messageText(record as DataRecord, 'title') }}
          </a-button>
          <template v-else-if="column.dataIndex === 'messageType'">{{ typeLabels.get(String(record.messageType)) ?? record.messageType }}</template>
          <template v-else-if="column.dataIndex === 'sourceType'">{{ sourceLabel(record.sourceType) }}</template>
          <StatusBadge v-else-if="column.dataIndex === 'readFlag'" :value="Number(record.readFlag) === 1 ? 'READ' : 'UNREAD'">
            {{ readFlagText(record.readFlag) }}
          </StatusBadge>
          <a-button
            v-else-if="column.dataIndex === 'actions'"
            type="link"
            :disabled="reading || Number(record.readFlag) === 1"
            @click="markRead(record as DataRecord)"
          >
            {{ tr('ui.message.mark.as.read') }}
          </a-button>
        </template>
      </a-table>
    </a-card>
    <a-modal v-if="detail" open :title="messageText(detail, 'title')" :footer="null" @cancel="detail = undefined">
      <a-typography-text type="secondary">{{ detail.createdTime }} · {{ sourceLabel(detail.sourceType) }}</a-typography-text>
      <p style="white-space: pre-wrap; overflow-wrap: anywhere; margin-top: 16px">{{ messageText(detail, 'content') }}</p>
    </a-modal>
  </AdminLayout>
</template>
