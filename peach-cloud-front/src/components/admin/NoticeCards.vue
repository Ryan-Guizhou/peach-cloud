<script setup lang="ts">
import StatusBadge from './StatusBadge.vue'
import {
  Alert as AAlert,
  Button as AButton,
  Card as ACard,
  Col as ACol,
  Drawer as ADrawer,
  Empty as AEmpty,
  Form as AForm,
  FormItem as AFormItem,
  Input as AInput,
  InputSearch as AInputSearch,
  Modal as AModal,
  Pagination as APagination,
  Popconfirm as APopconfirm,
  Progress as AProgress,
  Row as ARow,
  Select as ASelect,
  Space as ASpace,
  Spin as ASpin,
  Statistic as AStatistic,
  Table as ATable,
  Textarea as ATextarea,
} from 'ant-design-vue'
import { tr } from '../../composables/translations'

import { computed, onMounted, onBeforeUnmount, reactive, ref, watch } from 'vue'
import { message } from 'ant-design-vue'
import { useAuthStore } from '../../stores/auth'
import { usePermission } from '../../composables/usePermission'
import { useLocale } from '../../composables/useLocale'
import { useValueSet } from '../../composables/useValueSet'
import { settingGet, settingPost } from '../../api/setting'
import { deleteById } from '../../api/admin'
import type { NoticeDraft, NoticePublication, NoticeRecipient, SettingOption, SettingPage } from '../../api/setting'
const props = defineProps<{ manager?: boolean }>()
const emit = defineEmits<{ read: [] }>()
const { hasPermission } = usePermission()
const { t, locale } = useLocale()
const { options: noticeTypeOptions, loading: typeLoading, error: typeError } = useValueSet('NOTICE_TYPE_OPTIONS', Boolean(props.manager))
const { options: priorityOptions, loading: priorityLoading, error: priorityError } = useValueSet('NOTICE_PRIORITY', Boolean(props.manager))
const canEdit = computed(() => hasPermission('notice:update'))
const drafts = ref<NoticeDraft[]>([])
const publications = ref<NoticePublication[]>([])
const total = ref(0)
const page = ref(1)
const auth = useAuthStore()
const filters = reactive<{ noticeCode?: string; noticeType?: string; publishStatus?: string }>({})
const applied = ref<typeof filters>({})

function search(reset = false) {
  if (reset) Object.assign(filters, { noticeCode: undefined, noticeType: undefined, publishStatus: undefined })
  applied.value = { ...filters, noticeCode: filters.noticeCode?.trim() || undefined }
  page.value = 1
  void load()
}
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const editorOpen = ref(false)
const publishOpen = ref(false)
const detail = ref<NoticePublication>()
const selected = ref<NoticeDraft>()
const historyOpen = ref(false)
const history = ref<NoticePublication[]>([])
const recipientRows = ref<NoticeRecipient[]>([])
const recipientTotal = ref(0)
const recipientPage = ref(1)
const statisticsId = ref('')
const orgOptions = ref<SettingOption[]>([])
const roleOptions = ref<SettingOption[]>([])
const roleOrgId = ref('')
const rolePage = ref(1)
const roleTotal = ref(0)
const roleKeyword = ref('')
const rolesLoading = ref(false)
const rolesError = ref('')
const selectedRoles = ref<SettingOption[]>([])
const roleChoices = computed(() => [...new Map([...selectedRoles.value, ...roleOptions.value]
  .map(row => [row.value, row])).values()])
const audience = reactive({ targetType: 'ALL_ORGS', orgIds: [] as string[], roleCodes: [] as string[] })
const form = reactive({ id: '', noticeCode: '', titleZh: '', contentZh: '', titleEn: '', contentEn: '',
  noticeType: 'INFO', priority: 2, effectiveFrom: '', effectiveTo: '' })
let request: AbortController | undefined
let disposed = false
let statisticsRequest = 0
let rolesRequest = 0
let rolesAbort: AbortController | undefined
let cardsRequest = 0
let recipientsRequest = 0
let recipientPendingKey = ''
let poll: ReturnType<typeof setInterval> | undefined
let refreshingCards = false
async function refreshCards() {
  if (!props.manager || loading.value || refreshingCards || document.visibilityState !== 'visible') return
  refreshingCards = true
  const sequence = ++cardsRequest
  const currentPage = page.value
  try {
    const result = await settingPost<SettingPage<NoticeDraft>>('/setting/notice/pageList', { ...applied.value, pageNum: currentPage, pageSize: 12 })
    if (!Array.isArray(result?.result)) throw new Error(t('common.loadingError'))
    if (!disposed && sequence === cardsRequest && currentPage === page.value) { drafts.value = result.result; total.value = result.total }
  } catch (value: unknown) { if (!disposed && sequence === cardsRequest) error.value = failure(value) }
  finally { refreshingCards = false }
}
const recipientColumns = computed(() => [
  { title: t('notice.user'), dataIndex: 'userName' },
  {
    title: t('notice.org'), dataIndex: 'orgId',
    customRender: ({ text }: { text: string }) => auth.loginInfo?.userOrgList?.find(org => org.orgId === text)?.orgName
      || (auth.session?.orgId === text && auth.session?.orgName) || tr('ui.shell.organization.name.unavailable'),
  },
  { title: t('notice.readTime'), dataIndex: 'readTime' },
])
function failure(value: unknown) { return value instanceof Error ? value.message : t('common.loadingError') }
async function load() {
  cardsRequest++
  request?.abort()
  const current = new AbortController()
  request = current
  loading.value = true
  error.value = ''
  try {
    const query = { pageNum: page.value, pageSize: 12 }
    if (props.manager) {
      const result = await settingPost<SettingPage<NoticeDraft>>('/setting/notice/pageList', { ...query, ...applied.value }, current.signal)
      if (!Array.isArray(result?.result)) throw new Error(t('common.loadingError'))
      if (!disposed && request === current) { drafts.value = result.result; total.value = result.total }
    } else {
      const result = await settingPost<SettingPage<NoticePublication>>('/setting/notice/publication/inbox', query, current.signal)
      if (!Array.isArray(result?.result)) throw new Error(t('common.loadingError'))
      if (!disposed && request === current) { publications.value = result.result; total.value = result.total }
    }
  } catch (value: unknown) {
    if (!disposed && !current.signal.aborted && request === current) error.value = failure(value)
  } finally { if (!disposed && request === current) loading.value = false }
}
function create() {
  Object.assign(form, { id: '', noticeCode: 'NOTICE_' + Date.now(), titleZh: '', contentZh: '', titleEn: '',
    contentEn: '', noticeType: 'INFO', priority: 2, effectiveFrom: '', effectiveTo: '' })
  editorOpen.value = true
}
async function edit(row: NoticeDraft) {
  if (saving.value) return
  try {
    const value = await settingGet<NoticeDraft>('/setting/notice/selectById/' + encodeURIComponent(row.id))
    if (!disposed) {
      Object.assign(form, { titleZh: '', contentZh: '', titleEn: '', contentEn: '', effectiveFrom: '', effectiveTo: '', ...value })
      editorOpen.value = true
    }
  } catch (value: unknown) { message.error(failure(value)) }
}
async function save() {
  if (saving.value) return
  if (!form.noticeCode.trim() || !form.titleZh.trim() || !form.contentZh.trim()) {
    message.warning(t('notice.required')); return
  }
  saving.value = true
  try {
    await settingPost<void>(form.id ? '/setting/notice/update' : '/setting/notice/save', { ...form, inboxEnabled: 1, status: 1 })
    if (!disposed) { editorOpen.value = false; message.success(t('common.saved')); await load() }
  } catch (value: unknown) { if (!disposed) message.error(failure(value)) }
  finally { if (!disposed) saving.value = false }
}
async function preparePublish(row: NoticeDraft) {
  selected.value = row
  Object.assign(audience, { targetType: 'ALL_ORGS', orgIds: [], roleCodes: [] })
  try {
    const options = await settingGet<SettingOption[]>('/setting/notice/publication/audience')
    if (!disposed) { orgOptions.value = options; publishOpen.value = true }
  } catch (value: unknown) { message.error(failure(value)) }
}
async function loadRoles() {
  const sequence = ++rolesRequest
  rolesAbort?.abort()
  roleOptions.value = []
  roleTotal.value = 0
  rolesError.value = ''
  rolesLoading.value = false
  if (audience.targetType !== 'ROLES' || !audience.orgIds.includes(roleOrgId.value)) return
  const current = new AbortController()
  rolesAbort = current
  rolesLoading.value = true
  try {
    const result = await settingPost<SettingPage<SettingOption>>('/setting/notice/publication/optionPage',
      { kind: 'ROLE', orgId: roleOrgId.value, keyword: roleKeyword.value, pageNum: rolePage.value, pageSize: 20 }, current.signal)
    if (!disposed && sequence === rolesRequest) {
      roleOptions.value = result.result.map(row => ({ ...row, label: `${row.label} (${row.value})` }))
      roleTotal.value = result.total
    }
  } catch (value: unknown) {
    if (!disposed && !current.signal.aborted && sequence === rolesRequest) rolesError.value = failure(value)
  } finally { if (!disposed && sequence === rolesRequest) rolesLoading.value = false }
}
function searchRoles() { rolePage.value = 1; void loadRoles() }
function changeRecipientPage(value: { current?: number }) {
  recipientPage.value = value.current ?? 1
  void loadRecipients()
}
watch(() => [audience.targetType, audience.orgIds.join(',')], () => {
  audience.roleCodes = []; selectedRoles.value = []
  roleOrgId.value = audience.orgIds[0] ?? ''; roleKeyword.value = ''; rolePage.value = 1
  void loadRoles()
})
watch(() => audience.roleCodes.slice(), codes => {
  const choices = new Map(roleChoices.value.map(row => [row.value, row]))
  selectedRoles.value = codes.flatMap(code => { const row = choices.get(code); return row ? [row] : [] })
})
async function publish() {
  if (saving.value || !selected.value) return
  if (audience.targetType !== 'ALL_ORGS' && !audience.orgIds.length) {
    message.warning(t('notice.selectOrgs')); return
  }
  if (audience.targetType === 'ROLES' && !audience.roleCodes.length) {
    message.warning(t('notice.selectRoles')); return
  }
  saving.value = true
  try {
    await settingPost<void>('/setting/notice/publish', { id: selected.value.id, ...audience })
    if (!disposed) { publishOpen.value = false; await load() }
  } catch (value: unknown) { if (!disposed) message.error(failure(value)) }
  finally { if (!disposed) saving.value = false }
}
async function revoke(row: NoticeDraft) {
  if (saving.value) return
  saving.value = true
  try {
    await settingPost<void>('/setting/notice/revoke/' + encodeURIComponent(row.id), {})
    if (!disposed) await load()
  } catch (value: unknown) { if (!disposed) message.error(failure(value)) }
  finally { if (!disposed) saving.value = false }
}
async function remove(row: NoticeDraft) {
  if (saving.value || !hasPermission('notice:delete')) return
  saving.value = true
  try {
    await deleteById('/setting/notice/delete', 'id', row.id, 'body-list')
    if (!disposed) {
      if (drafts.value.length === 1 && page.value > 1) page.value--
      if (selected.value?.id === row.id) historyOpen.value = false
      message.success(t('common.deleteSuccess'))
      await load()
    }
  } catch (value: unknown) { if (!disposed) message.error(failure(value)) }
  finally { if (!disposed) saving.value = false }
}
async function openDetail(row: NoticePublication) {
  try {
    const value = await settingGet<NoticePublication>('/setting/notice/publication/detail', { id: row.id })
    if (disposed) return
    detail.value = value
    // 等详情渲染后上报，收到 WebSocket 提醒不视为已读。
    await new Promise<void>(resolve => requestAnimationFrame(() => resolve()))
    if (disposed || detail.value?.id !== row.id) return
    await settingPost<void>('/setting/notice/publication/read?id=' + encodeURIComponent(row.id), {})
    if (!disposed) {
      emit('read')
      await load()
    }
  } catch (value: unknown) { if (!disposed) { detail.value = undefined; message.error(failure(value)) } }
}
async function refreshStatistics() {
  if (!selected.value || !historyOpen.value) return
  const sequence = ++statisticsRequest
  try {
    const result = await settingPost<SettingPage<NoticePublication>>('/setting/notice/publication/history',
      { noticeId: selected.value.id, pageNum: 1, pageSize: 100 })
    if (!disposed && sequence === statisticsRequest && historyOpen.value) {
      history.value = result.result
      if (!statisticsId.value) statisticsId.value = result.result[0]?.id ?? ''
    }
  } catch (value: unknown) { if (!disposed && sequence === statisticsRequest) error.value = failure(value) }
}
async function showStatistics(row: NoticeDraft) {
  selected.value = row; statisticsId.value = ''; recipientRows.value = []; historyOpen.value = true
  await refreshStatistics()
}
async function loadRecipients() {
  if (!statisticsId.value || !historyOpen.value) return
  const id = statisticsId.value
  const currentPage = recipientPage.value
  const key = `${id}:${currentPage}`
  if (recipientPendingKey === key) return
  recipientPendingKey = key
  const sequence = ++recipientsRequest
  try {
    const result = await settingPost<SettingPage<NoticeRecipient>>('/setting/notice/publication/recipients',
      { publicationId: id, pageNum: currentPage, pageSize: 20 })
    if (!disposed && historyOpen.value && sequence === recipientsRequest && statisticsId.value === id
      && recipientPage.value === currentPage) { recipientRows.value = result.result; recipientTotal.value = result.total }
  } catch (value: unknown) { if (!disposed && sequence === recipientsRequest) message.error(failure(value)) }
  finally { if (sequence === recipientsRequest) recipientPendingKey = '' }
}
watch(statisticsId, () => { recipientPage.value = 1; void loadRecipients() })
function onNoticeChanged() {
  void load()
  void refreshStatistics()
  if (detail.value) {
    const id = detail.value.id
    void settingGet<NoticePublication>('/setting/notice/publication/detail', { id })
      .then(value => { if (!disposed && detail.value?.id === id) detail.value = value })
      .catch(() => { if (!disposed && detail.value?.id === id) detail.value = undefined })
  }
}
onMounted(() => {
  void load()
  window.addEventListener('peach:notice-changed', onNoticeChanged)
  window.addEventListener('peach:locale-changed', onNoticeChanged)
  poll = setInterval(() => {
    void refreshCards()
    if (historyOpen.value) { void refreshStatistics(); void loadRecipients() }
  }, 2000)
})
onBeforeUnmount(() => {
  disposed = true; request?.abort(); rolesAbort?.abort(); statisticsRequest++; rolesRequest++; cardsRequest++; recipientsRequest++
  if (poll) clearInterval(poll)
  window.removeEventListener('peach:notice-changed', onNoticeChanged)
  window.removeEventListener('peach:locale-changed', onNoticeChanged)
})
const statusText = (status: string) => t('notice.status.' + status, status)
</script>

<template>
  <section class="notice-board">
    <div class="notice-toolbar">
      <h2>{{ manager ? t('notice.manage') : t('ui.shell.announcements') }}</h2>
      <a-space>
        <a-button :loading="loading" @click="load">{{ t('ui.shell.refresh') }}</a-button>
        <a-button v-if="manager && hasPermission('notice:add')" type="primary" @click="create">{{ t('notice.create') }}</a-button>
      </a-space>
    </div>
    <a-form v-if="manager" :model="filters" layout="vertical" class="catalog-filters" @finish="search()">
      <a-form-item :label="tr('notice.code')"><a-input v-model:value="filters.noticeCode" allow-clear :aria-label="tr('notice.code')" /></a-form-item>
      <a-form-item :label="tr('notice.type')">
        <a-select v-model:value="filters.noticeType" :options="noticeTypeOptions" :loading="typeLoading"
          :aria-label="tr('notice.type')" :placeholder="tr('ui.shell.all')" allow-clear />
      </a-form-item>
      <a-form-item :label="tr('ui.shell.publication.status')">
        <a-select v-model:value="filters.publishStatus" :aria-label="tr('ui.shell.publication.status')" :placeholder="tr('ui.shell.all')" allow-clear
          :options="['DRAFT', 'PUBLISHED', 'REVOKED', 'OFFLINE'].map(value => ({ value, label: statusText(value) }))" />
      </a-form-item>
      <a-space>
        <a-button html-type="submit" type="primary" :loading="loading">{{ t('ui.shell.search') }}</a-button>
        <a-button @click="search(true)">{{ t('ui.shell.reset') }}</a-button>
      </a-space>
    </a-form>
    <a-alert v-if="manager && typeError" type="warning" :message="typeError" show-icon />
    <a-alert v-if="error" type="error" :message="error" show-icon />
    <a-spin :spinning="loading">
      <div v-if="manager ? drafts.length : publications.length" class="notice-grid">
        <template v-if="manager">
          <a-card v-for="row in drafts" :key="row.id" class="notice-card">
            <template #title>{{ locale.startsWith('en') ? row.titleEn || row.titleZh || row.noticeCode : row.titleZh || row.noticeCode }}</template>
            <template #extra><StatusBadge :value="row.publishStatus">{{ statusText(row.publishStatus) }}</StatusBadge></template>
            <p class="notice-summary">{{ locale.startsWith('en') ? row.contentEn || row.contentZh : row.contentZh }}</p>
            <p v-if="row.effectiveFrom || row.effectiveTo" class="notice-period">{{ row.effectiveFrom || '—' }} → {{ row.effectiveTo || '—' }}</p>
            <p v-if="row.recipientCount">{{ t('notice.readers') }} {{ row.readCount ?? 0 }} / {{ row.recipientCount }}</p>
            <p v-else>{{ t('notice.noSnapshot') }}</p>
            <a-progress v-if="row.recipientCount" :percent="Math.round((row.readCount ?? 0) * 100 / row.recipientCount)" size="small" />
            <a-space wrap>
              <a-button v-if="canEdit && row.publishStatus !== 'PUBLISHED'" size="small" @click="edit(row)">{{ t('common.edit') }}</a-button>
              <a-button v-if="canEdit && row.publishStatus !== 'PUBLISHED'" size="small" type="primary" :disabled="saving" @click="preparePublish(row)">{{ t('notice.publish') }}</a-button>
              <a-popconfirm v-if="canEdit && row.publishStatus === 'PUBLISHED'" :title="t('notice.revokeConfirm')" @confirm="revoke(row)">
                <a-button size="small" danger :disabled="saving">{{ t('notice.revoke') }}</a-button>
              </a-popconfirm>
              <a-button size="small" @click="showStatistics(row)">{{ t('notice.stats') }}</a-button>
              <a-popconfirm v-if="hasPermission('notice:delete') && row.publishStatus !== 'PUBLISHED' && !row.recipientCount"
                :title="t('common.deleteConfirm')" @confirm="remove(row)">
                <a-button size="small" danger :disabled="saving">{{ t('ui.shell.delete') }}</a-button>
              </a-popconfirm>
            </a-space>
          </a-card>
        </template>
        <template v-else>
          <a-card v-for="row in publications" :key="row.id" class="notice-card" :title="row.title">
            <template #extra><StatusBadge :value="row.readTime ? 'READ' : 'UNREAD'">{{ row.readTime ? t('notice.read') : t('notice.unread') }}</StatusBadge></template>
            <p>{{ t('notice.version') }} {{ row.version }}</p>
            <p class="notice-summary">{{ row.summary }}</p>
            <a-button type="primary" @click="openDetail(row)">{{ t('notice.detail') }}</a-button>
          </a-card>
        </template>
      </div>
      <a-empty v-else-if="!loading && !error" :description="t('notice.empty')" />
    </a-spin>
    <a-pagination v-model:current="page" :total="total" :page-size="12" @change="load" />
    <a-modal v-model:open="editorOpen" :title="t('notice.manage')" :confirm-loading="saving" :width="760" @ok="save">
      <a-alert v-if="typeError || priorityError" type="error" :message="typeError || priorityError" />
      <a-form layout="vertical">
        <a-form-item :label="t('notice.code')" required><a-input v-model:value="form.noticeCode" :disabled="Boolean(form.id)" :maxlength="64" /></a-form-item>
        <a-form-item :label="t('notice.titleZh')" required><a-input v-model:value="form.titleZh" :maxlength="200" /></a-form-item>
        <a-form-item :label="t('notice.contentZh')" required><a-textarea v-model:value="form.contentZh" :rows="6" :maxlength="20000" /></a-form-item>
        <a-form-item :label="t('notice.titleEn')"><a-input v-model:value="form.titleEn" :maxlength="200" /></a-form-item>
        <a-form-item :label="t('notice.contentEn')"><a-textarea v-model:value="form.contentEn" :rows="4" :maxlength="20000" /></a-form-item>
        <a-row :gutter="16">
          <a-col :span="12"><a-form-item :label="t('notice.type')"><a-select v-model:value="form.noticeType" :options="noticeTypeOptions" :loading="typeLoading" /></a-form-item></a-col>
          <a-col :span="12"><a-form-item :label="t('notice.priority')"><a-select v-model:value="form.priority" :options="priorityOptions.map(option => ({...option,value:Number(option.value)}))" :loading="priorityLoading" /></a-form-item></a-col>
        </a-row>
        <a-form-item :label="t('notice.from')"><a-input v-model:value="form.effectiveFrom" placeholder="yyyy-MM-dd HH:mm:ss" /></a-form-item>
        <a-form-item :label="t('notice.to')"><a-input v-model:value="form.effectiveTo" placeholder="yyyy-MM-dd HH:mm:ss" /></a-form-item>
      </a-form>
    </a-modal>
    <a-modal v-model:open="publishOpen" :title="t('notice.publishTitle')" :confirm-loading="saving" @ok="publish">
      <a-form layout="vertical">
        <a-form-item :label="t('notice.audience')">
          <a-select v-model:value="audience.targetType" :options="[
            {value:'ALL_ORGS',label:t('notice.allOrgs')},
            {value:'ORGS',label:t('notice.orgs')},
            {value:'ROLES',label:t('notice.roles')}]" />
        </a-form-item>
        <a-form-item v-if="audience.targetType !== 'ALL_ORGS'" :label="t('notice.organization')" required>
          <a-select v-model:value="audience.orgIds" mode="multiple" :options="orgOptions" option-filter-prop="label" />
        </a-form-item>
        <a-form-item v-if="audience.targetType === 'ROLES'" :label="t('notice.role')" required>
          <a-select v-model:value="roleOrgId" :options="orgOptions.filter(row => audience.orgIds.includes(row.value))"
            :placeholder="t('notice.browseRoleOrg')" @change="searchRoles" />
          <a-input-search v-model:value="roleKeyword" :maxlength="100" allow-clear
            :placeholder="t('notice.searchRoles')" @search="searchRoles" />
          <a-alert v-if="rolesError" type="error" :message="rolesError" />
          <a-select v-model:value="audience.roleCodes" mode="multiple" :options="roleChoices"
            :loading="rolesLoading" option-filter-prop="label" />
          <a-pagination v-model:current="rolePage" :total="roleTotal" :page-size="20" :show-size-changer="false"
            size="small" @change="loadRoles" />
          <p>{{ t('notice.roleHint') }}</p>
        </a-form-item>
      </a-form>
    </a-modal>
    <a-drawer :open="Boolean(detail)" :title="detail?.title" :width="640" @close="detail = undefined">
      <article class="notice-content">{{ detail?.content }}</article>
    </a-drawer>
    <a-drawer v-model:open="historyOpen" :title="t('notice.stats')" :width="850">
      <a-select v-model:value="statisticsId" style="width:100%" :options="history.map(row => ({value:row.id,label:t('notice.version') + ' ' + row.version + ' · ' + statusText(row.publishStatus)}))" />
      <template v-for="row in history.filter(item => item.id === statisticsId)" :key="row.id">
        <h3>{{ row.title }}</h3>
        <p class="notice-content">{{ row.content }}</p>
        <a-row :gutter="16" class="notice-metrics">
          <a-col :span="8"><a-statistic :title="t('notice.recipients')" :value="row.recipientCount" /></a-col>
          <a-col :span="8"><a-statistic :title="t('notice.readers')" :value="row.readCount" /></a-col>
          <a-col :span="8"><a-statistic :title="t('notice.rate')" :value="row.recipientCount ? row.readCount * 100 / row.recipientCount : 0" :precision="1" suffix="%" /></a-col>
        </a-row>
        <p>{{ t('notice.unique') }}：{{ row.uniqueReadCount }} / {{ row.uniqueRecipientCount }}</p>
      </template>
      <a-table :row-key="(row: NoticeRecipient) => row.orgId + ':' + row.userId" :columns="recipientColumns" :data-source="recipientRows"
        :pagination="{current:recipientPage,pageSize:20,total:recipientTotal}"
        @change="changeRecipientPage" />
    </a-drawer>
  </section>
</template>

<style scoped>
.notice-board { display: grid; grid-template-columns: minmax(0, 1fr); gap: 20px; }
.notice-board .catalog-filters {
  margin: 0;
  padding: 16px 20px;
  background: var(--color-bg-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--card-radius);
  box-shadow: var(--shadow-raised);
}
.notice-toolbar { display: flex; align-items: center; justify-content: space-between; gap: 16px; }
.notice-toolbar h2 { margin: 0; font: 650 22px/1.4 var(--display); }
.notice-card { display: flex; flex-direction: column; }
.notice-card :deep(.ant-card-body) { display: flex; flex-direction: column; flex: 1; }
.notice-card :deep(.ant-card-body > .ant-space:last-child) {
  margin-top: auto;
  padding-top: 14px;
  border-top: 1px solid var(--color-border);
}
.notice-card :deep(.ant-progress) { margin-bottom: 12px; }
.notice-card :deep(.ant-tag) { margin-inline-end: 0; }
.notice-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 340px), 1fr)); gap: 20px; }
.notice-summary { white-space: pre-wrap; display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; overflow-wrap: anywhere; line-height: 1.7; min-height: 3.4em; }
.notice-period { color: var(--color-text-muted); font-size: 12px; }
.notice-content { white-space: pre-wrap; overflow-wrap: anywhere; line-height: 1.8; }
.notice-metrics { margin: 24px 0; }
@media (max-width: 600px) { .notice-toolbar { flex-wrap: wrap; gap: 10px; } }
</style>
