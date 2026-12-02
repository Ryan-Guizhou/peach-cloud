<script setup lang="ts">
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { Modal, message } from 'ant-design-vue'
import AdminLayout from '../../../layouts/admin/index.vue'
import { changeMember, fetchMembers, revealMember, type Member } from '../../../api/member'
import { fetchPage, type DataRecord } from '../../../api/admin'
import { usePermission } from '../../../composables/usePermission'

const { hasPermission } = usePermission()
const query = reactive({ pageNum: 1, pageSize: 20, keyword: '' })
const rows = ref<Member[]>([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const mode = ref<'invite' | 'update' | 'organizations' | ''>('')
const selected = ref<Member | null>(null)
const form = reactive({ userCode: '', invitationEmail: '', mobilePhone: '', workEmail: '', orgIds: [] as string[], defaultOrgId: undefined as string | undefined })
const orgOptions = ref<Array<{ value: string; label: string }>>([])
const clearMobile = ref(false)
const clearEmail = ref(false)
const revealTarget = ref<Member | null>(null)
const revealFields = ref<string[]>([])
const revealReason = ref('BUSINESS_CONTACT')
const disclosed = ref<Record<string, string | null>>({})
const revealing = ref(false)
let active = true
let generation = 0

async function load() {
  const request = ++generation
  loading.value = true; error.value = ''
  try {
    const result = await fetchMembers(query)
    if (active && request === generation) { rows.value = result.list; total.value = result.total }
  } catch (failure) { if (active) error.value = failure instanceof Error ? failure.message : '加载失败' }
  finally { if (active && request === generation) loading.value = false }
}

async function open(action: 'invite' | 'update' | 'organizations', row?: Member) {
  selected.value = row ?? null
  clearMobile.value = false
  clearEmail.value = false
  Object.assign(form, { userCode: '', invitationEmail: '', mobilePhone: '', workEmail: '', orgIds: row?.orgIds ?? [], defaultOrgId: undefined })
  mode.value = action
  if (action === 'organizations') {
    try {
      const result = await fetchPage<DataRecord>('/auth/organization/pageList', { pageNum: 1, pageSize: 100 })
      orgOptions.value = (result.list ?? []).filter(org => typeof org.orgId === 'string' && org.orgType !== 'ROOT')
        .map(org => ({ value: String(org.orgId), label: `${String(org.orgName || org.orgId)}` }))
    } catch (failure) { error.value = failure instanceof Error ? failure.message : '机构加载失败'; mode.value = '' }
  }
}

async function save() {
  if (!mode.value || saving.value) return
  saving.value = true; error.value = ''
  try {
    const action = mode.value
    if (action === 'invite') {
      await changeMember(action, { userCode: form.userCode.trim(), invitationEmail: form.invitationEmail.trim() || undefined })
      message.success('邀请已登记，通知将可靠投递至账号邮箱。新账号先激活，已有账号登录后确认加入。')
    } else if (selected.value) {
      const target = { memberId: selected.value.memberId, version: selected.value.version }
      if (action === 'update') {
        await changeMember(action, { ...target, mobilePhone: clearMobile.value ? '' : form.mobilePhone || undefined,
          workEmail: clearEmail.value ? '' : form.workEmail || undefined })
      } else {
        await changeMember(action, { ...target, orgIds: form.orgIds, defaultOrgId: form.defaultOrgId })
      }
      message.success('成员已更新，受影响旧会话需要重新登录')
    }
    mode.value = ''
    await load()
  } catch (failure) { error.value = failure instanceof Error ? failure.message : '保存失败' }
  finally { saving.value = false }
}

async function resend(row: Member) {
  try {
    await changeMember('resend', { memberId: row.memberId, version: row.version })
    message.success('邀请通知已重新排队，原选择票据失效')
    await load()
  } catch (failure) { error.value = failure instanceof Error ? failure.message : '重发失败' }
}

function closeReveal() {
  revealTarget.value = null
  revealFields.value = []
  disclosed.value = {}
}

async function reveal() {
  const target = revealTarget.value
  if (!target || revealing.value || revealFields.value.length === 0) return
  revealing.value = true
  disclosed.value = {}
  try {
    const result = await revealMember({ memberId: target.memberId, fieldCodes: revealFields.value,
      reasonCode: revealReason.value })
    if (active && revealTarget.value?.memberId === target.memberId) disclosed.value = result
  } catch (failure) { error.value = failure instanceof Error ? failure.message : '查看失败' }
  finally { revealing.value = false }
}

function toggle(row: Member) {
  Modal.confirm({ title: row.status === 'ENABLE' ? '停用企业成员？' : '重新启用企业成员？',
    content: '操作影响该成员在本企业的访问，不修改其全局账号；最后一个有效管理员不能停用。',
    async onOk() {
      try { await changeMember('status', { memberId: row.memberId, version: row.version, status: row.status === 'ENABLE' ? 'DISABLE' : 'ENABLE' }); await load() }
      catch (failure) { error.value = failure instanceof Error ? failure.message : '状态变更失败' }
    },
  })
}

function appoint(row: Member) {
  Modal.confirm({ title: row.administrator ? '撤销租户管理员？' : '任命租户管理员？',
    content: '管理员可管理本企业成员和普通权限。任免将记录审计并使本企业旧会话失效，最后一位有效管理员不能撤销。',
    async onOk() {
      try {
        await changeMember('administrator', { memberId: row.memberId, version: row.version,
          status: row.administrator ? 'DISABLE' : 'ENABLE' })
        await load()
      } catch (failure) { error.value = failure instanceof Error ? failure.message : '管理员任免失败' }
    },
  })
}

onMounted(load)
onBeforeUnmount(() => { active = false; generation += 1; closeReveal() })
</script>

<template>
  <AdminLayout title="企业成员" subtitle="账号由本人管理，企业维护成员关系、工作联系方式及机构归属。">
    <a-alert v-if="error" type="error" show-icon :message="error" role="alert" />
    <a-space wrap>
      <a-input v-model:value="query.keyword" placeholder="账号或姓名" :maxlength="50" @press-enter="query.pageNum = 1; load()" />
      <a-button :loading="loading" @click="query.pageNum = 1; load()">查询</a-button>
      <a-button v-if="hasPermission('member:invite')" type="primary" @click="open('invite')">邀请成员</a-button>
    </a-space>
    <a-table :data-source="rows" row-key="memberId" :loading="loading" :pagination="false" :scroll="{ x: 1000 }">
      <a-table-column title="账号" data-index="userCode" /><a-table-column title="姓名" data-index="userName" />
      <a-table-column title="状态" data-index="status" /><a-table-column title="类型" data-index="memberType" />
      <a-table-column title="邀请通知" data-index="invitationDeliveryState" />
      <a-table-column title="工作手机号" data-index="mobilePhone" /><a-table-column title="工作邮箱" data-index="workEmail" />
      <a-table-column title="操作" key="action"><template #default="{ record }">
        <a-space wrap>
          <a-button v-if="hasPermission('member:invite') && record.status === 'PENDING'" type="link" @click="resend(record)">重发邀请</a-button>
          <a-button v-if="hasPermission('member:reveal') && record.status === 'ENABLE'" type="link" @click="revealTarget = record; disclosed = {}">审计查看</a-button>
          <a-button v-if="hasPermission('member:update') && record.status === 'ENABLE'" type="link" @click="open('update', record)">工作联系方式</a-button>
          <a-button v-if="hasPermission('member:organizations')" type="link" @click="open('organizations', record)">机构归属</a-button>
          <a-button v-if="hasPermission('member:administrator') && record.status === 'ENABLE'" type="link" @click="appoint(record)">{{ record.administrator ? '撤销管理员' : '任命管理员' }}</a-button>
          <a-button v-if="hasPermission('member:status') && record.status !== 'PENDING'" type="link" @click="toggle(record)">{{ record.status === 'ENABLE' ? '停用' : '启用' }}</a-button>
        </a-space>
      </template></a-table-column>
    </a-table>
    <a-pagination v-model:current="query.pageNum" :page-size="query.pageSize" :total="total" @change="load" />
    <a-modal :open="Boolean(mode)" :title="mode === 'invite' ? '邀请成员' : mode === 'organizations' ? '机构归属' : '工作联系方式'" :confirm-loading="saving" @ok="save" @cancel="mode = ''">
      <a-alert v-if="error" type="error" :message="error" />
      <a-form layout="vertical" :model="form">
        <template v-if="mode === 'invite'">
          <a-form-item label="全局账号"><a-input v-model:value="form.userCode" :maxlength="32" /></a-form-item>
          <a-form-item label="新账号激活邮箱（已有账号不覆盖）"><a-input v-model:value="form.invitationEmail" :maxlength="254" /></a-form-item>
          <a-alert type="info" message="邀请不自动授予角色。成员本人接受后，由角色工作区显式分配权限。" />
        </template>
        <template v-else-if="mode === 'update'">
          <a-alert type="info" message="只填写需要修改的新值；留空保持不变。后端独立校验字段编辑许可，不会把掩码写回。" />
          <a-form-item label="新工作手机号"><a-input v-model:value="form.mobilePhone" :maxlength="20" :disabled="clearMobile" /><a-checkbox v-model:checked="clearMobile">清空工作手机号</a-checkbox></a-form-item>
          <a-form-item label="新工作邮箱"><a-input v-model:value="form.workEmail" :maxlength="254" :disabled="clearEmail" /><a-checkbox v-model:checked="clearEmail">清空工作邮箱</a-checkbox></a-form-item>
        </template>
        <template v-else>
          <a-alert type="info" message="完整替换需要租户级管理范围；无机构模式应保持为空。机构归属不会自动赋权。" />
          <a-form-item label="所属机构"><a-select v-model:value="form.orgIds" mode="multiple" :options="orgOptions" /></a-form-item>
          <a-form-item label="默认工作机构"><a-select v-model:value="form.defaultOrgId" allow-clear :options="orgOptions.filter(org => form.orgIds.includes(org.value))" /></a-form-item>
        </template>
      </a-form>
    </a-modal>
    <a-modal :open="Boolean(revealTarget)" title="审计查看工作联系方式" :confirm-loading="revealing" :ok-button-props="{ disabled: revealFields.length === 0 }" @ok="reveal" @cancel="closeReveal">
      <a-alert type="warning" show-icon message="每次查看都需独立许可并持久审计。关闭窗口后清除本次明文，不支持批量明文导出。" />
      <a-form layout="vertical">
        <a-form-item label="业务理由"><a-select v-model:value="revealReason" :options="[{ value: 'BUSINESS_CONTACT', label: '必要业务联系' }, { value: 'SUPPORT_CASE', label: '处理本人负责的服务事项' }]" /></a-form-item>
        <a-form-item label="字段"><a-checkbox-group v-model:value="revealFields" :options="[{ value: 'WORK_MOBILE_PHONE', label: '工作手机号' }, { value: 'WORK_EMAIL', label: '工作邮箱' }]" /></a-form-item>
      </a-form>
      <dl aria-live="polite"><template v-for="(value, field) in disclosed" :key="field"><dt>{{ field === 'WORK_EMAIL' ? '工作邮箱' : '工作手机号' }}</dt><dd>{{ value || '未设置' }}</dd></template></dl>
    </a-modal>
  </AdminLayout>
</template>
