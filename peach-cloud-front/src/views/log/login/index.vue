<script setup lang="ts">
import StatusBadge from '../../../components/admin/StatusBadge.vue'
import {
  Alert as AAlert,
  Button as AButton,
  Card as ACard,
  Descriptions as ADescriptions,
  DescriptionsItem as ADescriptionsItem,
  Drawer as ADrawer,
  Empty as AEmpty,
  Form as AForm,
  FormItem as AFormItem,
  Input as AInput,
  Result as AResult,
  Select as ASelect,
  Space as ASpace,
  Spin as ASpin,
  Table as ATable,
} from 'ant-design-vue'
import { tr } from '../../../composables/translations'

import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { message } from 'ant-design-vue'
import AdminLayout from '../../../layouts/admin/index.vue'
import { usePermission } from '../../../composables/usePermission'
import { fetchLoginLogs, fetchLoginLog, type LoginLog, type LoginLogQuery } from '../../../api/login-log'

const { hasPermission } = usePermission()
const canPlatform = computed(() => hasPermission('loginLog:platform'))
const query = reactive<LoginLogQuery>({ pageNum: 1, pageSize: 20, scope: 'ORG', account: '', ipAddress: '' })
const startInput = ref('')
const endInput = ref('')
const rows = ref<LoginLog[]>([])
const total = ref(0)
const loading = ref(false)
const errorMessage = ref('')
const detail = ref<LoginLog>()
const detailOpen = ref(false)
const detailLoading = ref(false)
const detailError = ref('')
const detailId = ref('')
const events = computed(() => ([{ value: 'LOGIN', label: tr('ui.shell.sign.in') }, { value: 'LOGOUT', label: tr('ui.log.sign.out') }, { value: 'CAPTCHA', label: tr('ui.log.captcha.verification') }]))
const results = computed(() => ([{ value: 'SUCCESS', label: tr('ui.scheduler.success') }, { value: 'FAILED', label: tr('ui.scheduler.failed') }]))
const reasons = computed<Record<string, string>>(() => ({
  OK: tr('ui.scheduler.success'), REQUEST_REJECTED: tr('ui.log.request.validation.failed'), CAPTCHA_FAILED: tr('ui.shell.verification.failed'),
  LOGIN_CONFIRM_EXPIRED: tr('ui.login.replace.expired'),
  ACCOUNT_LOCKED: tr('ui.log.account.locked'), CREDENTIAL_DECRYPT_FAILED: tr('ui.log.credential.decryption.failed'), BAD_CREDENTIALS: tr('ui.log.incorrect.account.or.password'),
  NO_MEMBERSHIP: tr('ui.log.no.active.organization'), CONTEXT_UNAVAILABLE: tr('ui.log.organization.mismatch'),
  INTERNAL_ERROR: tr('ui.log.authentication.error'),
}))
const columns = computed(() => ([
  { title: tr('ui.shell.no'), key: 'rowNumber', width: 76, customRender: ({ index }: { index: number }) => (query.pageNum - 1) * query.pageSize + index + 1 },
  { title: tr('ui.log.time.alt'), dataIndex: 'occurredAt', width: 205 },
  { title: tr('ui.log.event'), dataIndex: 'eventType', width: 120 },
  { title: tr('ui.log.account'), dataIndex: 'account', width: 125 },
  { title: tr('ui.log.result'), dataIndex: 'result', width: 90 },
  { title: tr('ui.log.reason'), dataIndex: 'reasonCode', width: 220, ellipsis: true },
  { title: tr('ui.log.source.ip'), dataIndex: 'ipAddress', width: 160 },
  { title: tr('ui.log.browser.os'), dataIndex: 'browser', width: 180 },
  { title: tr('ui.log.duration'), dataIndex: 'durationMs', width: 100 },
  { title: tr('ui.shell.actions'), dataIndex: 'actions', width: 90, fixed: 'right' as const },
]))
let request: AbortController | undefined
let detailRequest: AbortController | undefined
let disposed = false
const errorText = (error: unknown) => error instanceof Error ? error.message : tr('ui.log.loading.failed.try.again')
const eventLabel = (value: string) => events.value.find(event => event.value === value)?.label ?? value
const reasonLabel = (value: string) => reasons.value[value] ?? (value || tr('ui.log.no.reason.recorded'))

async function load() {
  request?.abort()
  const current = new AbortController()
  request = current
  loading.value = true
  errorMessage.value = ''
  rows.value = []
  total.value = 0
  try {
    const page = await fetchLoginLogs({ ...query }, current.signal)
    if (disposed || current.signal.aborted) return
    rows.value = page.list ?? page.result ?? []
    total.value = page.total ?? page.topTotal ?? 0
  } catch (error: unknown) {
    if (!disposed && !current.signal.aborted) errorMessage.value = errorText(error)
  } finally { if (!disposed && request === current) loading.value = false }
}
function search() {
  if (startInput.value && endInput.value && startInput.value >= endInput.value) {
    message.warning(tr('ui.log.start.time.must.precede.end.time'))
    return
  }
  query.startTime = startInput.value ? startInput.value.replace('T', ' ') + ':00' : undefined
  query.endTime = endInput.value ? endInput.value.replace('T', ' ') + ':00' : undefined
  query.pageNum = 1
  void load()
}
function reset() {
  Object.assign(query, { pageNum: 1, pageSize: 20, scope: 'ORG', account: '', ipAddress: '', result: undefined, eventType: undefined, startTime: undefined, endTime: undefined })
  startInput.value = ''; endInput.value = ''
  void load()
}
function pageChange(page: { current?: number; pageSize?: number }) {
  query.pageNum = page.current ?? 1
  query.pageSize = page.pageSize ?? 20
  void load()
}
async function openDetail(id: string) {
  detailRequest?.abort()
  const current = new AbortController()
  detailRequest = current
  detailId.value = id
  detail.value = undefined
  detailError.value = ''
  detailOpen.value = true
  detailLoading.value = true
  try {
    const row = await fetchLoginLog(id, current.signal)
    if (!disposed && !current.signal.aborted) detail.value = row
  } catch (error: unknown) {
    if (!disposed && !current.signal.aborted) detailError.value = errorText(error)
  } finally { if (!disposed && detailRequest === current) detailLoading.value = false }
}
function closeDetail() { detailRequest?.abort(); detailOpen.value = false }
onMounted(load)
onBeforeUnmount(() => { disposed = true; request?.abort(); detailRequest?.abort() })
</script>

<template>
  <AdminLayout responsive>
    <a-card class="admin-page-card login-log-page">
      <template #title>
        <div class="page-heading"><div><h2>{{ tr('ui.shell.sign.in.logs') }}</h2><p>{{ tr('ui.log.review.sign.ins.failed.attempts.and.sign') }}</p></div><a-button :loading="loading" @click="load">{{ tr('ui.shell.refresh') }}</a-button></div>
      </template>
      <a-alert class="audit-note" type="info" show-icon :message="tr('ui.log.defaults.to.7.days.logs.are.retained')" />
      <a-form :model="query" layout="vertical" class="audit-filters" @finish="search">
        <a-form-item :label="tr('ui.log.scope')" name="scope"><a-select v-model:value="query.scope" :options="[{ value: 'ORG', label: tr('ui.shell.current.organization') }, ...(canPlatform ? [{ value: 'UNASSIGNED', label: tr('ui.log.unassigned.events.platform.audit') }] : [])]" /></a-form-item>
        <a-form-item :label="tr('ui.log.account')" name="account"><a-input v-model:value="query.account" :placeholder="tr('ui.log.full.account')" :maxlength="128" allow-clear /></a-form-item>
        <a-form-item :label="tr('ui.log.result')" name="result"><a-select v-model:value="query.result" :options="results" :placeholder="tr('ui.log.all.results')" allow-clear /></a-form-item>
        <a-form-item :label="tr('ui.log.event')" name="eventType"><a-select v-model:value="query.eventType" :options="events" :placeholder="tr('ui.log.all.events')" allow-clear /></a-form-item>
        <a-form-item :label="tr('ui.log.source.ip')" name="ipAddress" :rules="[{ pattern: /^[0-9a-fA-F:.]{1,45}$/, message: tr('ui.log.enter.a.valid.ip.address') }]"><a-input v-model:value="query.ipAddress" :placeholder="tr('ui.log.exact.ip.address')" :maxlength="45" allow-clear /></a-form-item>
        <a-form-item :label="tr('ui.log.start.time')"><a-input id="audit-start" v-model:value="startInput" type="datetime-local" :aria-label="tr('ui.log.start.time')" /></a-form-item>
        <a-form-item :label="tr('ui.log.end.time')"><a-input id="audit-end" v-model:value="endInput" type="datetime-local" :aria-label="tr('ui.log.end.time')" /></a-form-item>
        <a-form-item :label="tr('ui.log.filter')"><a-space><a-button html-type="submit" type="primary" :loading="loading">{{ tr('ui.shell.search') }}</a-button><a-button @click="reset">{{ tr('ui.shell.reset') }}</a-button></a-space></a-form-item>
      </a-form>
      <a-alert v-if="errorMessage" type="error" show-icon :message="errorMessage" class="audit-note"><template #action><a-button size="small" @click="load">{{ tr('ui.log.retry') }}</a-button></template></a-alert>
      <a-table :columns="columns" :data-source="rows" row-key="logId" :loading="loading" :scroll="{ x: 1366 }" :pagination="{ current: query.pageNum, pageSize: query.pageSize, total, showSizeChanger: true, pageSizeOptions: ['10', '20', '50', '100'] }" @change="pageChange">
        <template #emptyText><a-empty :description="errorMessage ? tr('ui.log.cannot.load.logs.try.again') : tr('ui.log.no.logs.adjust.the.dates.account.or')" /></template>
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'eventType'">{{ eventLabel(record.eventType) }}</template>
          <template v-else-if="column.dataIndex === 'result'"><StatusBadge :value="record.result">{{ record.result === 'SUCCESS' ? tr('ui.scheduler.success') : tr('ui.scheduler.failed') }}</StatusBadge></template>
          <template v-else-if="column.dataIndex === 'reasonCode'">{{ reasonLabel(record.reasonCode) }}</template>
          <template v-else-if="column.dataIndex === 'account'">{{ record.account || tr('ui.log.not.provided') }}</template>
          <template v-else-if="column.dataIndex === 'durationMs'">{{ record.durationMs }} ms</template>
          <a-button v-else-if="column.dataIndex === 'actions'" type="link" @click="openDetail(record.logId)">{{ tr('ui.log.details') }}</a-button>
        </template>
      </a-table>
    </a-card>
    <a-drawer :open="detailOpen" :title="tr('ui.log.sign.in.details')" width="min(560px, 100vw)" @close="closeDetail">
      <a-spin :spinning="detailLoading">
        <a-result v-if="detailError" status="warning" :title="tr('ui.log.could.not.load.details')" :sub-title="detailError"><template #extra><a-button @click="openDetail(detailId)">{{ tr('ui.log.retry') }}</a-button></template></a-result>
        <a-descriptions v-else-if="detail" :column="1" bordered size="small">
          <a-descriptions-item :label="tr('ui.log.event.time')">{{ detail.occurredAt }}</a-descriptions-item>
          <a-descriptions-item :label="tr('ui.log.event')">{{ eventLabel(detail.eventType) }}</a-descriptions-item>
          <a-descriptions-item :label="tr('ui.log.result')">{{ detail.result === 'SUCCESS' ? tr('ui.scheduler.success') : tr('ui.scheduler.failed') }}</a-descriptions-item>
          <a-descriptions-item :label="tr('ui.log.reason')">{{ reasonLabel(detail.reasonCode) }}</a-descriptions-item>
          <a-descriptions-item :label="tr('ui.log.account')">{{ detail.account || tr('ui.log.not.provided') }}</a-descriptions-item>
          <a-descriptions-item :label="tr('ui.log.user.id')">{{ detail.userId || tr('ui.log.unconfirmed') }}</a-descriptions-item>
                    <a-descriptions-item :label="tr('ui.log.organization.id')">{{ detail.orgId || tr('ui.log.unassigned') }}</a-descriptions-item>
          <a-descriptions-item :label="tr('ui.log.source.ip')">{{ detail.ipAddress }}</a-descriptions-item>
          <a-descriptions-item :label="tr('ui.log.browser.os')">{{ detail.browser }}</a-descriptions-item>
          <a-descriptions-item :label="tr('ui.log.duration')">{{ detail.durationMs }} ms</a-descriptions-item>
          <a-descriptions-item :label="tr('ui.log.trace.id')"><span class="trace-value">{{ detail.traceId }}</span></a-descriptions-item>
        </a-descriptions>
      </a-spin>
    </a-drawer>
  </AdminLayout>
</template>

<style scoped>
.audit-note { margin-bottom: 20px; }
.audit-filters { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 0 16px; }
.audit-filters :deep(.ant-form-item) { min-width: 0; }
.trace-value { overflow-wrap: anywhere; }
@media (max-width: 1100px) { .audit-filters { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
@media (max-width: 560px) { .audit-filters { grid-template-columns: minmax(0, 1fr); } }
</style>
