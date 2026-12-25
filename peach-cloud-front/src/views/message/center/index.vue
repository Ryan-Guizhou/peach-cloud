<script setup lang="ts">
import NoticeCards from '../../../components/admin/NoticeCards.vue'
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { message } from 'ant-design-vue'

import { fetchMessagePage, readAllMessages, readMessage } from '../../../api/message'
import type { DataRecord } from '../../../api/admin'
import { useWebSocketStore } from '../../../stores/websocket'
import { useLocale } from '../../../composables/useLocale'
import AdminLayout from '../../../layouts/admin/index.vue'

type MessageCategory = 'message' | 'announcement' | 'todo'

const activeCategory = ref<MessageCategory>('message')
const loading = ref(false)
const { t } = useLocale()
const socket = useWebSocketStore()
const unreadCount = computed(() => socket.unreadCount)
const detail = ref<DataRecord>()
const reading = ref(false)
let requestId = 0

function messageText(row: DataRecord, field: 'title' | 'content') {
  const key = String(row[field + 'MessageKey'] || '')
  const fallback = String(row[field] || key || (field === 'title' ? '无标题' : '暂无正文'))
  return key ? t(key, fallback) : fallback
}
const rows = ref<DataRecord[]>([])
const total = ref(0)
const errorMessage = ref('')
const query = reactive({ pageNum: 1, pageSize: 10, readFlag: undefined as number | undefined })

const categoryTitle = computed(() => {
  const titleMap: Record<MessageCategory, string> = {
    message: '消息',
    announcement: '公告',
    todo: '待办',
  }
  return titleMap[activeCategory.value]
})
const emptyDescription = computed(() => `暂无${categoryTitle.value}数据。系统通知会通过 WebSocket 实时更新，也可以点击刷新重新获取。`)
const columns = [
  { title: '标题', dataIndex: 'title', ellipsis: true },
  { title: '类型', dataIndex: 'messageType', width: 130 },
  { title: '来源', dataIndex: 'sourceType', width: 130 },
  { title: '状态', dataIndex: 'readFlag', width: 110 },
  { title: '创建时间', dataIndex: 'createdTime', width: 190 },
  { title: '操作', dataIndex: 'actions', width: 120, fixed: 'right' as const },
]

function refreshCount() {
  void socket.refreshUnreadCount().catch(() => message.warning('未读数更新失败'))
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
    errorMessage.value = error instanceof Error ? error.message : '加载消息失败'
    message.error(errorMessage.value)
  } finally {
    if (current === requestId) loading.value = false
  }
}

async function markRead(record: DataRecord) {
  const messageId = String(record.id ?? record.messageId ?? '')
  if (!messageId) {
    message.warning('缺少消息ID')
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
    message.error(error instanceof Error ? error.message : '更新已读状态失败')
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

function changeCategory(category: MessageCategory) {
  activeCategory.value = category
  detail.value = undefined
  rows.value = []
  total.value = 0
  query.pageNum = 1
  void loadData()
}

function handleCategoryChange(key: string | number) {
  changeCategory(String(key) as MessageCategory)
}

function handleTableChange(pagination: { current?: number; pageSize?: number }) {
  query.pageNum = pagination.current ?? 1
  query.pageSize = pagination.pageSize ?? 10
  void loadData()
}

function readFlagText(value: unknown): string {
  return Number(value) === 1 ? '已读' : '未读'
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
            <h2>消息中心</h2>
            <p>集中查看消息、公告和待办；WebSocket 通知会实时更新未读数量。</p>
          </div>
          <a-space>
            <a-badge :count="unreadCount">
              <span class="ws-status ws-status--connected">未读</span>
            </a-badge>
            <a-select :value="query.readFlag" allow-clear placeholder="全部状态" style="width: 120px"
              :options="[{ value: 0, label: '未读' }, { value: 1, label: '已读' }]" @change="changeFilter" />
            <a-button @click="loadData">刷新</a-button>
            <a-button :loading="reading" type="primary" @click="markAllRead">{{ activeCategory === 'announcement' ? '其他公告消息全部已读' : '当前分类全部已读' }}</a-button>
          </a-space>
        </div>
      </template>
      <a-tabs :active-key="activeCategory" @change="handleCategoryChange">
        <a-tab-pane key="message" tab="消息" />
        <a-tab-pane key="announcement" tab="公告" />
        <a-tab-pane key="todo" tab="待办" />
      </a-tabs>
      <NoticeCards v-if="activeCategory === 'announcement'" @read="refreshCount" />
      <a-divider v-if="activeCategory === 'announcement'">其他公告消息</a-divider>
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
            title="消息加载失败"
            :sub-title="errorMessage"
          >
            <template #extra>
              <a-button type="primary" @click="loadData">重新加载</a-button>
            </template>
          </a-result>
          <a-empty v-else :description="emptyDescription" />
        </template>
        <template #bodyCell="{ column, record }">
          <a-button v-if="column.dataIndex === 'title'" type="link" @click="openDetail(record as DataRecord)">
            {{ messageText(record as DataRecord, 'title') }}
          </a-button>
          <a-tag v-else-if="column.dataIndex === 'readFlag'" :color="Number(record.readFlag) === 1 ? 'green' : 'blue'">
            {{ readFlagText(record.readFlag) }}
          </a-tag>
          <a-button
            v-else-if="column.dataIndex === 'actions'"
            type="link"
            :disabled="reading || Number(record.readFlag) === 1"
            @click="markRead(record as DataRecord)"
          >
            标记已读
          </a-button>
        </template>
      </a-table>
    </a-card>
    <a-modal v-if="detail" open :title="messageText(detail, 'title')" :footer="null" @cancel="detail = undefined">
      <a-typography-text type="secondary">{{ detail.createdTime }} · {{ detail.sourceType }}</a-typography-text>
      <p style="white-space: pre-wrap; overflow-wrap: anywhere; margin-top: 16px">{{ messageText(detail, 'content') }}</p>
    </a-modal>
  </AdminLayout>
</template>
