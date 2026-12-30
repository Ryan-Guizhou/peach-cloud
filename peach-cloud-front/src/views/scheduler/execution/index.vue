<script setup lang="ts">
import {
  Alert as AAlert,
  Button as AButton,
  Card as ACard,
  DatePicker as ADatePicker,
  Empty as AEmpty,
  Form as AForm,
  FormItem as AFormItem,
  Input as AInput,
  Modal as AModal,
  Select as ASelect,
  Space as ASpace,
  Spin as ASpin,
  Tag as ATag,
  Textarea as ATextarea,
  Tooltip as ATooltip,
} from 'ant-design-vue'
import { t, tr } from '../../../composables/translations'

import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { message, type FormInstance } from 'ant-design-vue'
import AdminLayout from '../components/SchedulerLayout.vue'
import { actOnExecution, fetchExecution, fetchExecutions } from '../../../api/scheduler'
import type { SchedulerExecution } from '../../../types/scheduler'
import { displayTime, errorText, executionStates, options } from '../shared'
import SchedulerPager from '../components/SchedulerPager.vue'
import SchedulerDetail from '../components/SchedulerDetail.vue'

import { usePermission } from '../../../composables/usePermission'

const { hasPermission } = usePermission()
const route = useRoute()
const query = reactive({ pageNum: 1, pageSize: 20, executionId: '', triggerType: undefined as string | undefined, executorInstance: '', scheduledFrom: undefined as string | undefined, scheduledTo: undefined as string | undefined, jobCode: '', state: undefined as string | undefined })
const rows = ref<SchedulerExecution[]>([])
const loading = ref(false)
const failure = ref('')
const detail = ref<SchedulerExecution>()
const detailOpen = ref(false)
const detailLoading = ref(false)
const operation = ref<{ row: SchedulerExecution; action: 'retry' | 'cancel' }>()
const reasonForm = reactive({ reason: '' })
const formRef = ref<FormInstance>()
const saving = ref(false)
const operationFailure = ref('')
let sequence = 0
let detailSequence = 0
const REFRESH_MS = 10000
let refreshing = false
let timer: number | undefined
onMounted(() => {
  timer = window.setInterval(async () => {
    if (document.hidden || refreshing || loading.value || saving.value || operation.value || detailLoading.value) return
    refreshing = true
    try {
      if (rows.value.some(row => canCancel(row) || row.state === 'RUNNING')) await load(query.pageNum, true)
      const active = detail.value
      if (detailOpen.value && active && (canCancel(active) || active.state === 'RUNNING') && !detailLoading.value) {
        await showDetail(active, true)
      }
    } finally {
      refreshing = false
    }
  }, REFRESH_MS)
})
onBeforeUnmount(() => { detailOpen.value = false; window.clearInterval(timer); sequence++; detailSequence++ })
const triggerLabels = computed<Record<string, string>>(() => ({
  MANUAL: tr('ui.scheduler.manual'),
  SCHEDULED: tr('ui.scheduler.scheduled'),
  RETRY: tr('ui.scheduler.retry'),
}))
function dispatchHint(row: SchedulerExecution) {
  if (row.state === 'CREATED') return tr('ui.scheduler.awaiting.previous')
  if (row.state === 'QUEUED') return tr('ui.scheduler.awaiting.claim')
  return ''
}
function executionMessage(row: SchedulerExecution) {
  const message = row.errorMessage
  return message?.startsWith('ui.scheduler.') ? t(message, executionStates[row.state]) : message
}

const fields = computed(() => detail.value ? [
  { label: tr('ui.scheduler.execution'), value: detail.value.executionId }, { label: tr('ui.scheduler.job.id'), value: detail.value.jobId },
  { label: tr('ui.scheduler.job.code'), value: detail.value.jobCode }, { label: tr('ui.shell.status'), value: executionStates[detail.value.state] },
  { label: tr('ui.scheduler.trigger.source'), value: triggerLabels.value[detail.value.triggerType] ?? detail.value.triggerType }, { label: tr('ui.scheduler.trigger.key'), value: detail.value.occurrenceKey },
  { label: tr('ui.scheduler.scheduled.time'), value: displayTime(detail.value.scheduledTime) }, { label: tr('ui.scheduler.attempts'), value: detail.value.attempt },
  { label: tr('ui.scheduler.executor.instance'), value: detail.value.executorInstance }, { label: tr('ui.scheduler.lease.expires'), value: displayTime(detail.value.leaseUntil) },
  { label: tr('ui.scheduler.next.retry'), value: displayTime(detail.value.nextRetryTime) }, { label: tr('ui.log.start.time'), value: displayTime(detail.value.startTime) },
  { label: tr('ui.log.end.time'), value: displayTime(detail.value.finishTime) }, { label: tr('ui.scheduler.duration.ms'), value: detail.value.durationMs },
  { label: tr('ui.scheduler.trace.id'), value: detail.value.traceId }, { label: tr('ui.scheduler.error.type'), value: detail.value.errorType },
  { label: tr('ui.scheduler.error.summary'), value: executionMessage(detail.value) }, { label: tr('ui.file.created'), value: displayTime(detail.value.createdTime) },
] : [])
const canCancel = (row: SchedulerExecution) => ['CREATED', 'QUEUED', 'RETRY_WAIT'].includes(row.state)
async function load(page = query.pageNum, silent = false) {
  if (query.scheduledFrom && query.scheduledTo && query.scheduledFrom > query.scheduledTo) {
    message.warning(tr('ui.scheduler.scheduled.start.must.not.be.later.than'))
    return
  }
  query.pageNum = page
  const current = ++sequence
  if (!silent) loading.value = true
  failure.value = ''
  try { const result = await fetchExecutions({ ...query }); if (current === sequence) rows.value = result }
  catch (error: unknown) { if (current === sequence) { if (!silent) rows.value = []; failure.value = errorText(error) } }
  finally { if (current === sequence) loading.value = false }
}
async function showDetail(row: SchedulerExecution, silent = false) {
  const current = ++detailSequence
  if (!silent) detail.value = undefined
  detailOpen.value = true
  if (!silent) detailLoading.value = true
  try { const result = await fetchExecution(row.executionId); if (current === detailSequence) detail.value = result }
  catch (error: unknown) { if (current === detailSequence) { message.error(errorText(error)); detailOpen.value = false } }
  finally { if (current === detailSequence) detailLoading.value = false }
}
function openOperation(row: SchedulerExecution, action: 'retry' | 'cancel') {
  reasonForm.reason = ''
  operationFailure.value = ''
  operation.value = { row, action }
  formRef.value?.clearValidate()
}
async function submitOperation() {
  if (saving.value || !operation.value) return
  try { await formRef.value?.validate() } catch { return }
  saving.value = true
  operationFailure.value = ''
  try {
    await actOnExecution(operation.value.row.executionId, operation.value.action, reasonForm.reason.trim())
    message.success(tr('ui.scheduler.request.accepted'))
    operation.value = undefined
    await load()
  } catch (error: unknown) { operationFailure.value = errorText(error) }
  finally { saving.value = false }
}
watch(() => route.query.jobCode, (value) => { query.jobCode = typeof value === 'string' ? value : ''; void load(1) }, { immediate: true })
</script>

<template>
  <AdminLayout>
    <a-card class="admin-page-card">
      <template #title><div class="page-heading"><div><h2>{{ tr('ui.shell.executions') }}</h2><p>{{ tr('ui.scheduler.review.job.executions.and.intervene.based.on') }}</p></div></div></template>
      <a-space wrap class="scheduler-toolbar">
        <a-input v-model:value="query.jobCode" :aria-label="tr('ui.scheduler.job.code')" :placeholder="tr('ui.scheduler.job.code')" allow-clear @press-enter="load(1)" />
        <a-select v-model:value="query.state" :aria-label="tr('ui.scheduler.execution.status')" :placeholder="tr('ui.file.all.statuses')" allow-clear :options="options(executionStates)" style="width: 160px" />
        <a-input v-model:value="query.executionId" :aria-label="tr('ui.scheduler.execution.id')" :placeholder="tr('ui.scheduler.execution.id')" allow-clear @press-enter="load(1)" />
        <a-input v-model:value="query.executorInstance" :aria-label="tr('ui.scheduler.executor.instance')" :placeholder="tr('ui.scheduler.executor.instance')" allow-clear @press-enter="load(1)" />
        <a-select v-model:value="query.triggerType" :aria-label="tr('ui.scheduler.trigger.source')" :placeholder="tr('ui.scheduler.all.trigger.sources')" allow-clear :options="options(triggerLabels)" style="width: 160px" />
        <a-date-picker v-model:value="query.scheduledFrom" :aria-label="tr('ui.scheduler.scheduled.start')" :placeholder="tr('ui.scheduler.scheduled.start')" show-time value-format="YYYY-MM-DDTHH:mm:ss" />
        <a-date-picker v-model:value="query.scheduledTo" :aria-label="tr('ui.scheduler.scheduled.end')" :placeholder="tr('ui.scheduler.scheduled.end')" show-time value-format="YYYY-MM-DDTHH:mm:ss" />
        <a-button type="primary" :loading="loading" @click="load(1)">{{ tr('ui.shell.search') }}</a-button>
        <a-button :disabled="loading" @click="query.jobCode = ''; query.state = undefined; query.executionId = ''; query.executorInstance = ''; query.triggerType = undefined; query.scheduledFrom = undefined; query.scheduledTo = undefined; load(1)">{{ tr('ui.shell.reset') }}</a-button>
        <a-button :disabled="loading" @click="load()">{{ tr('ui.shell.refresh') }}</a-button>
      </a-space>
      <a-alert v-if="failure" type="error" show-icon :message="failure"><template #action><a-button size="small" @click="load()">{{ tr('ui.log.retry') }}</a-button></template></a-alert>
      <a-spin :spinning="loading">
        <a-empty v-if="!rows.length && !loading" :description="failure ? tr('ui.log.loading.failed.try.again') : tr('ui.scheduler.no.executions')" />
        <div class="execution-grid">
          <article v-for="record in rows" :key="record.executionId" class="execution-card">
            <header><strong>{{ record.jobCode }}</strong><a-tag :color="record.state === 'SUCCEEDED' ? 'success' : record.state === 'RUNNING' ? 'processing' : 'default'">{{ executionStates[record.state] }}</a-tag></header>
            <p v-if="dispatchHint(record)" class="dispatch-hint">{{ dispatchHint(record) }}</p>
            <p class="execution-id">{{ record.executionId }}</p>
            <dl>
              <div><dt>{{ tr('ui.scheduler.trigger.source') }}</dt><dd>{{ triggerLabels[record.triggerType] ?? record.triggerType }}</dd></div>
              <div><dt>{{ tr('ui.scheduler.scheduled.time') }}</dt><dd>{{ displayTime(record.scheduledTime) }}</dd></div>
              <div><dt>{{ tr('ui.log.start.time') }}</dt><dd>{{ displayTime(record.startTime) }}</dd></div>
              <div><dt>{{ tr('ui.log.end.time') }}</dt><dd>{{ displayTime(record.finishTime) }}</dd></div>
              <div><dt>{{ tr('ui.log.duration') }}</dt><dd>{{ record.durationMs == null ? '—' : tr('ui.scheduler.0.ms', [record.durationMs]) }}</dd></div>
              <div><dt>{{ tr('ui.scheduler.attempts') }}</dt><dd>{{ record.attempt }}</dd></div>
              <div><dt>{{ tr('ui.scheduler.executor') }}</dt><dd>{{ record.executorInstance || '—' }}</dd></div>
            </dl>
            <a-alert v-if="record.errorMessage" :type="record.state === 'CANCELLED' ? 'info' : 'error'" :message="executionMessage(record)" />
            <footer><a-space>
              <a-button size="small" @click="showDetail(record)">{{ tr('ui.log.details') }}</a-button>
              <a-tooltip v-if="hasPermission('POST:/api/scheduler/executions/*/retry')" :title="tr('ui.scheduler.only.executions.awaiting.retry.can.be.retried')"><span><a-button size="small" :disabled="saving || record.state !== 'RETRY_WAIT'" @click="openOperation(record, 'retry')">{{ tr('ui.log.retry') }}</a-button></span></a-tooltip>
              <a-tooltip v-if="hasPermission('POST:/api/scheduler/executions/*/cancel')" :title="tr('ui.scheduler.running.executions.cannot.be.cancelled')"><span><a-button size="small" danger :disabled="saving || !canCancel(record)" @click="openOperation(record, 'cancel')">{{ tr('ui.scheduler.cancel') }}</a-button></span></a-tooltip>
            </a-space></footer>
          </article>
        </div>
      </a-spin>
      <SchedulerPager :page="query.pageNum" :count="rows.length" :page-size="query.pageSize" :loading="loading" @change="load" />
    </a-card>
    <SchedulerDetail :open="detailOpen" :title="tr('ui.scheduler.execution.details')" :loading="detailLoading" :fields="fields" @close="detailOpen = false; detailSequence++" />
    <a-modal :open="Boolean(operation)" :title="operation?.action === 'retry' ? tr('ui.scheduler.retry.manually') : tr('ui.scheduler.cancel.execution')" :confirm-loading="saving" :mask-closable="false" :closable="!saving" :keyboard="!saving" :cancel-button-props="{ disabled: saving }" :ok-text="operation?.action === 'retry' ? tr('ui.scheduler.confirm.retry') : tr('ui.scheduler.confirm.cancellation')" :cancel-text="tr('ui.scheduler.back')" @ok="submitOperation" @cancel="operation = undefined">
      <p>{{ tr('ui.scheduler.execution.alt') }}{{ operation?.row.executionId }}</p>
      <a-alert v-if="operationFailure" type="error" show-icon :message="operationFailure" />
      <a-form ref="formRef" :model="reasonForm" layout="vertical" novalidate>
        <a-form-item :label="tr('ui.scheduler.reason')" name="reason" :rules="[{ required: true, whitespace: true, message: tr('ui.scheduler.enter.a.reason') }]"><a-textarea v-model:value="reasonForm.reason" :disabled="saving" :auto-size="{ minRows: 3, maxRows: 6 }" /></a-form-item>
      </a-form>
    </a-modal>
  </AdminLayout>
</template>

<style scoped>
.scheduler-toolbar { margin-bottom: var(--space-4); }
.execution-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 360px), 1fr)); gap: var(--space-4); }
.execution-card { min-width: 0; padding: var(--space-4); border: 1px solid var(--color-border); border-radius: var(--radius-sm); }
.execution-card header { display: flex; align-items: center; justify-content: space-between; gap: var(--space-2); }
.execution-card strong, .execution-card dd { overflow-wrap: anywhere; }
.execution-id { color: var(--color-text-muted); overflow-wrap: anywhere; margin: var(--space-2) 0; }
.execution-card dl { margin: var(--space-4) 0; }
.execution-card dl > div { display: grid; grid-template-columns: 80px minmax(0, 1fr); gap: var(--space-2); margin-bottom: var(--space-2); }
.execution-card dt { color: var(--color-text-muted); }
.execution-card dd { margin: 0; }
.execution-card footer { margin-top: var(--space-4); }
:deep(textarea) { resize: none; }
.dispatch-hint { margin:6px 0; font-size:13px; color:var(--color-text-secondary); }
</style>
