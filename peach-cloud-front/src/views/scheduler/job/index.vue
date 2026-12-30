<script setup lang="ts">
import StatusBadge from '../../../components/admin/StatusBadge.vue'
import { DownOutlined, PlusOutlined } from '@ant-design/icons-vue'
import {
  Alert as AAlert,
  Button as AButton,
  Card as ACard,
  Dropdown as ADropdown,
  Grid,
  Input as AInput,
  Menu as AMenu,
  MenuItem as AMenuItem,
  Select as ASelect,
  Space as ASpace,
  Table as ATable,
} from 'ant-design-vue'
import { tr } from '../../../composables/translations'

import { computed, onMounted, onBeforeUnmount, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { message, Modal } from 'ant-design-vue'
import AdminLayout from '../components/SchedulerLayout.vue'
import { actOnJob, fetchJob, fetchJobs } from '../../../api/scheduler'
import type { JobAction, SchedulerJob } from '../../../types/scheduler'
import { usePermission } from '../../../composables/usePermission'
import { actionLabels, canAct, displayTime, errorText, jobStates, options, scheduleLabels } from '../shared'
import JobEditor from '../components/JobEditor.vue'
import SchedulerDetail from '../components/SchedulerDetail.vue'
import SchedulerPager from '../components/SchedulerPager.vue'

const screens = Grid.useBreakpoint()
const router = useRouter()
const { hasPermission } = usePermission()
const allowedActions = computed(() => (Object.keys(actionLabels) as JobAction[]).filter(action =>
  hasPermission(action === 'delete' ? 'DELETE:/api/scheduler/jobs/*' : 'POST:/api/scheduler/jobs/*/' + action),
))
const query = reactive({ pageNum: 1, pageSize: 20, keyword: '', applicationName: '', state: undefined as string | undefined })
const rows = ref<SchedulerJob[]>([])
const loading = ref(false)
const failure = ref('')
const busy = ref(false)
const editorOpen = ref(false)
const editing = ref<SchedulerJob>()
const detail = ref<SchedulerJob>()
const detailOpen = ref(false)
const detailLoading = ref(false)
let sequence = 0
let detailSequence = 0
onBeforeUnmount(() => { sequence++; detailSequence++ })
const columns = computed(() => ([
  { title: tr('ui.scheduler.job.code.name'), key: 'job', width: 220 },
  { title: tr('ui.scheduler.application.handler'), key: 'handler', width: 220 },
  { title: tr('ui.scheduler.schedule'), key: 'schedule', width: 220 },
  { title: tr('ui.shell.status'), key: 'state', width: 126 },
  { title: tr('ui.scheduler.engine.sync'), dataIndex: 'syncStatus', width: 136 },
  { title: tr('ui.scheduler.next.trigger'), key: 'nextFireTime', width: 190 },
  { title: tr('ui.shell.actions'), key: 'actions', width: 280, fixed: screens.value.lg ? 'right' as const : undefined },
]))
const fields = computed(() => detail.value ? [
  { label: tr('ui.scheduler.job.id'), value: detail.value.id }, { label: tr('ui.scheduler.job.code'), value: detail.value.jobCode },
  { label: tr('ui.scheduler.job.name'), value: detail.value.jobName }, { label: tr('ui.scheduler.target.application'), value: detail.value.applicationName },
  { label: tr('ui.monitor.processor'), value: detail.value.handlerName }, { label: tr('ui.shell.status'), value: jobStates[detail.value.state] },
  { label: tr('ui.scheduler.schedule.type'), value: scheduleLabels[detail.value.scheduleType] }, { label: tr('ui.scheduler.cron.expression'), value: detail.value.cronExpression },
  { label: tr('ui.scheduler.interval.seconds.alt'), value: detail.value.intervalSeconds }, { label: tr('ui.scheduler.start.time'), value: displayTime(detail.value.startAt) },
  { label: tr('ui.monitor.time.zone'), value: detail.value.timeZone }, { label: tr('ui.scheduler.misfire.policy'), value: detail.value.misfirePolicy },
  { label: tr('ui.scheduler.concurrency.policy'), value: detail.value.concurrencyPolicy }, { label: tr('ui.scheduler.timeout.ms'), value: detail.value.timeoutMs },
  { label: tr('ui.scheduler.max.attempts'), value: detail.value.maxAttempts }, { label: tr('ui.scheduler.retry.interval.seconds'), value: detail.value.retryIntervalSeconds },
  { label: tr('ui.scheduler.parameters'), value: detail.value.parametersJson }, { label: tr('ui.ui.description'), value: detail.value.description },
  { label: tr('ui.scheduler.sync.status'), value: tr('scheduler.sync.' + detail.value.syncStatus) }, { label: tr('ui.scheduler.sync.error'), value: detail.value.lastSyncError },
  { label: tr('ui.scheduler.schedule.version'), value: detail.value.scheduleVersion }, { label: tr('ui.scheduler.last.trigger'), value: displayTime(detail.value.lastFireTime) },
  { label: tr('ui.scheduler.next.trigger'), value: displayTime(detail.value.nextFireTime) }, { label: tr('ui.file.created'), value: displayTime(detail.value.createdTime) },
] : [])

async function load(page = query.pageNum) {
  query.pageNum = page
  const current = ++sequence
  loading.value = true
  failure.value = ''
  try { const result = await fetchJobs({ ...query }); if (current === sequence) rows.value = result }
  catch (error: unknown) { if (current === sequence) { rows.value = []; failure.value = errorText(error) } }
  finally { if (current === sequence) loading.value = false }
}
async function openJob(row: SchedulerJob, edit: boolean) {
  if (busy.value) return
  busy.value = true
  const current = ++detailSequence
  if (!edit) { detail.value = undefined; detailOpen.value = true; detailLoading.value = true }
  try {
    const job = await fetchJob(row.id)
    if (current !== detailSequence) return
    if (edit) { editing.value = job; editorOpen.value = true } else detail.value = job
  } catch (error: unknown) { message.error(errorText(error)); detailOpen.value = false }
  finally { busy.value = false; detailLoading.value = false }
}
function create() { editing.value = undefined; editorOpen.value = true }
async function saved() { editorOpen.value = false; await load(1) }
function confirmAction(row: SchedulerJob, action: JobAction) {
  if (busy.value || !canAct(row.state, action)) return
  Modal.confirm({
    title: `${actionLabels[action]}「${row.jobName}」？`,
    content: action === 'run' ? tr('ui.scheduler.creates.a.manual.execution.without.changing.the') : action === 'delete' ? tr('ui.scheduler.the.job.will.be.marked.as.deleted') : tr('ui.scheduler.job.status.will.refresh.check.sync.status'),
    okText: actionLabels[action], cancelText: tr('ui.scheduler.cancel'), okType: action === 'delete' ? 'danger' : 'primary',
    async onOk() {
      if (busy.value) return
      busy.value = true
      try {
        const result = await actOnJob(row.id, action)
        message.success(action === 'run' ? tr('ui.scheduler.execution.created.0', [String(result ?? '')]) : tr('ui.scheduler.operation.successful'))
        await load()
      } catch (error: unknown) { message.error(errorText(error)); throw error }
      finally { busy.value = false }
    },
  })
}
onMounted(() => load())
</script>

<template>
  <AdminLayout>
    <a-card class="admin-page-card jobs-card">
      <template #title><div class="page-heading"><div><h2>{{ tr('ui.shell.jobs') }}</h2><p>{{ tr('ui.scheduler.configure.schedules.manage.jobs.and.trigger.manual') }}</p></div></div></template>
      <template #extra><a-button v-if="hasPermission('POST:/api/scheduler/jobs')" type="primary" @click="create"><template #icon><PlusOutlined /></template>{{ tr('ui.scheduler.add.job') }}</a-button></template>
      <div class="scheduler-toolbar">
        <a-input v-model:value="query.keyword" :aria-label="tr('ui.scheduler.job.code.or.name')" :placeholder="tr('ui.scheduler.job.code.or.name')" allow-clear @press-enter="load(1)" />
        <a-input v-model:value="query.applicationName" :aria-label="tr('ui.scheduler.target.application')" :placeholder="tr('ui.scheduler.target.application')" allow-clear @press-enter="load(1)" />
        <a-select v-model:value="query.state" :aria-label="tr('ui.scheduler.job.status')" :placeholder="tr('ui.file.all.statuses')" allow-clear :options="options(Object.fromEntries(Object.entries(jobStates).filter(([state]) => state !== 'DELETED')))" />
        <div class="filter-actions">
          <a-button type="primary" :loading="loading" @click="load(1)">{{ tr('ui.shell.search') }}</a-button>
          <a-button :disabled="loading" @click="query.keyword = ''; query.applicationName = ''; query.state = undefined; load(1)">{{ tr('ui.shell.reset') }}</a-button>
        </div>
      </div>
      <a-alert v-if="failure" type="error" show-icon :message="failure"><template #action><a-button size="small" @click="load()">{{ tr('ui.log.retry') }}</a-button></template></a-alert>
      <a-table row-key="id" :columns="columns" :data-source="rows" :loading="loading" :pagination="false" :scroll="{ x: 1392 }" :locale="{ emptyText: failure ? tr('ui.log.loading.failed.try.again') : tr('ui.scheduler.no.scheduled.jobs') }">
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'job'"><strong>{{ record.jobName }}</strong><div>{{ record.jobCode }}</div></template>
          <template v-else-if="column.key === 'handler'">{{ record.applicationName }}<div>{{ record.handlerName }}</div></template>
          <template v-else-if="column.key === 'schedule'">{{ scheduleLabels[record.scheduleType as keyof typeof scheduleLabels] }}<div>{{ record.scheduleType === 'CRON' ? record.cronExpression : record.scheduleType === 'FIXED_INTERVAL' ? tr('ui.scheduler.0.seconds', [record.intervalSeconds]) : displayTime(record.startAt) }}</div><small>{{ record.timeZone }}</small></template>
          <template v-else-if="column.key === 'state'"><StatusBadge :value="record.state">{{ jobStates[record.state as keyof typeof jobStates] }}</StatusBadge></template>
          <template v-else-if="column.dataIndex === 'syncStatus'"><StatusBadge :value="record.syncStatus">{{ tr('scheduler.sync.' + record.syncStatus) }}</StatusBadge></template>
          <template v-else-if="column.key === 'nextFireTime'">{{ displayTime(record.nextFireTime) }}</template>
          <template v-else-if="column.key === 'actions'">
            <a-space wrap size="small">
              <a-button size="small" type="link" :disabled="busy" @click="openJob(record as SchedulerJob, false)">{{ tr('ui.log.details') }}</a-button>
              <a-button v-if="hasPermission('PUT:/api/scheduler/jobs/*')" size="small" type="link" :disabled="busy || record.state === 'DELETED'" @click="openJob(record as SchedulerJob, true)">{{ tr('common.edit') }}</a-button>
              <a-button size="small" type="link" @click="router.push({ path: '/scheduler/executions', query: { jobCode: record.jobCode } })">{{ tr('ui.shell.executions') }}</a-button>
              <a-dropdown v-if="allowedActions.length" :trigger="['click']" :disabled="busy">
                <a-button size="small" type="link" :disabled="busy" aria-haspopup="menu">
                  {{ tr('ui.shell.actions') }} <DownOutlined />
                </a-button>
                <template #overlay>
                  <a-menu>
                    <a-menu-item v-for="action in allowedActions" :key="action"
                      :disabled="busy || !canAct(record.state, action)" :danger="action === 'delete'"
                      :title="canAct(record.state, action) ? undefined : tr('ui.scheduler.action.unavailable.in.this.state')"
                      @click="confirmAction(record as SchedulerJob, action)">
                      {{ actionLabels[action] }}
                    </a-menu-item>
                  </a-menu>
                </template>
              </a-dropdown>
            </a-space>
          </template>
        </template>
      </a-table>
      <SchedulerPager :page="query.pageNum" :count="rows.length" :page-size="query.pageSize" :loading="loading" @change="load" />
    </a-card>
    <JobEditor :open="editorOpen" :job="editing" @close="editorOpen = false" @saved="saved" />
    <SchedulerDetail :open="detailOpen" :title="tr('ui.scheduler.job.details')" :loading="detailLoading" :fields="fields" @close="detailOpen = false" />
  </AdminLayout>
</template>
