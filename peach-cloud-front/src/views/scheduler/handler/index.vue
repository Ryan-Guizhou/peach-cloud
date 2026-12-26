<script setup lang="ts">
import {
  Alert as AAlert,
  Button as AButton,
  Card as ACard,
  Input as AInput,
  Select as ASelect,
  Space as ASpace,
  Table as ATable,
  Tag as ATag,
} from 'ant-design-vue'
import { computed } from 'vue'
import { tr } from '../../../composables/translations'

import { onBeforeUnmount, onMounted, ref } from 'vue'
import AdminLayout from '../components/SchedulerLayout.vue'
import { fetchHandlers } from '../../../api/scheduler'
import type { SchedulerHandler } from '../../../types/scheduler'
import { displayTime, errorText } from '../shared'

const rows = ref<SchedulerHandler[]>([])
const loading = ref(false)
const failure = ref('')
const keyword = ref('')
const application = ref('')
const status = ref<string>()
let sequence = 0
onBeforeUnmount(() => { sequence++ })
const columns = computed(() => ([
  { title: tr('ui.scheduler.application.name'), dataIndex: 'applicationName', width: 200 }, { title: tr('ui.monitor.processor'), dataIndex: 'handlerName', width: 200 },
  { title: tr('ui.ui.description'), dataIndex: 'description', width: 240 }, { title: tr('ui.scheduler.online.status'), key: 'status', width: 110 },
  { title: tr('ui.scheduler.instance'), dataIndex: 'instanceId', width: 240 }, { title: tr('ui.scheduler.last.heartbeat'), key: 'lastHeartbeatTime', width: 190 },
]))
async function load() {
  const current = ++sequence
  loading.value = true
  failure.value = ''
  try { const result = await fetchHandlers({ keyword: keyword.value.trim(), applicationName: application.value, status: status.value }); if (current === sequence) rows.value = result }
  catch (error: unknown) { if (current === sequence) { rows.value = []; failure.value = errorText(error) } }
  finally { if (current === sequence) loading.value = false }
}
onMounted(load)
</script>

<template>
  <AdminLayout>
    <a-card class="admin-page-card">
      <template #title><div class="page-heading"><div><h2>{{ tr('ui.shell.handlers') }}</h2><p>{{ tr('ui.scheduler.review.registered.handlers.and.their.heartbeat.status') }}</p></div></div></template>
      <a-space wrap class="scheduler-toolbar">
        <a-input v-model:value="keyword" :aria-label="tr('ui.scheduler.search.application.or.handler')" :placeholder="tr('ui.scheduler.search.applications.handlers.or.descriptions')" allow-clear @press-enter="load" />
        <a-input v-model:value="application" :aria-label="tr('ui.scheduler.application')" :placeholder="tr('ui.scheduler.application.name.exact')" allow-clear @press-enter="load" />
        <a-select v-model:value="status" :aria-label="tr('ui.scheduler.online.status')" :placeholder="tr('ui.scheduler.all.connection.states')" allow-clear :options="[{ value: 'ONLINE', label: tr('ui.scheduler.online') }, { value: 'OFFLINE', label: tr('ui.scheduler.offline') }]" style="width: 150px" />
        <a-button @click="keyword = ''; application = ''; status = undefined; load()">{{ tr('ui.shell.reset') }}</a-button>
        <a-button type="primary" :loading="loading" @click="load">{{ tr('ui.shell.search') }}</a-button>
        <a-button :disabled="loading" @click="load">{{ tr('ui.shell.refresh') }}</a-button>
      </a-space>
      <a-alert v-if="failure" type="error" show-icon :message="failure"><template #action><a-button size="small" @click="load">{{ tr('ui.log.retry') }}</a-button></template></a-alert>
      <a-table row-key="id" :columns="columns" :data-source="rows" :loading="loading" :scroll="{ x: 1170 }" :pagination="{ pageSize: 20, showSizeChanger: false }" :locale="{ emptyText: failure ? tr('ui.log.loading.failed.try.again') : keyword ? tr('ui.scheduler.no.matching.handlers') : tr('ui.scheduler.no.handlers') }">
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'status'"><a-tag :color="record.status === 'ONLINE' ? 'success' : 'default'">{{ record.status === 'ONLINE' ? tr('ui.scheduler.online') : tr('ui.scheduler.offline') }}</a-tag></template>
          <template v-else-if="column.key === 'lastHeartbeatTime'">{{ displayTime(record.lastHeartbeatTime) }}</template>
        </template>
      </a-table>
    </a-card>
  </AdminLayout>
</template>

<style scoped>
.scheduler-toolbar { margin-bottom: var(--space-4); }
</style>
