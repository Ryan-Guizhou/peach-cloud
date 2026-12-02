<script setup lang="ts">
import PlatformRoles from './PlatformRoles.vue'
import SensitiveAppointments from './SensitiveAppointments.vue'
import { onMounted, onBeforeUnmount, reactive, ref } from 'vue'
import { message } from 'ant-design-vue'
import AdminLayout from '../../../layouts/admin/index.vue'
import { useAuthStore } from '../../../stores/auth'
import { usePermission } from '../../../composables/usePermission'
import { fetchPlatformMembers, appointPlatformSuperAdmin, changePlatformMemberStatus, type PlatformMember } from '../../../api/platform-member'

const authStore = useAuthStore()
const { hasPermission } = usePermission()
const query = reactive({ pageNum: 1, pageSize: 20, keyword: '' })
const rows = ref<PlatformMember[]>([])
const total = ref(0)
const loading = ref(false)
const mutating = ref(false)
const appointmentOpen = ref(false)
const username = ref('')
const error = ref('')
let generation = 0

const columns = [
  { title: '账号', dataIndex: 'userCode' },
  { title: '名称', dataIndex: 'userName' },
  { title: '状态', dataIndex: 'status', width: 120 },
  { title: '加入时间', dataIndex: 'joinTime', width: 190 },
  { title: '操作', dataIndex: 'actions', width: 140 },
]

async function load() {
  if (!hasPermission('platformMember:view')) return
  const current = ++generation
  loading.value = true
  error.value = ''
  try {
    const page = await fetchPlatformMembers({ ...query })
    if (current !== generation) return
    rows.value = page.list
    total.value = page.total
  } catch (cause: unknown) {
    if (current === generation) {
      rows.value = []
      total.value = 0
      error.value = cause instanceof Error ? cause.message : '加载平台成员失败'
    }
  } finally {
    if (current === generation) loading.value = false
  }
}

async function appoint() {
  if (!hasPermission('platformMember:appoint') || mutating.value || !username.value.trim()) return
  mutating.value = true
  try {
    await appointPlatformSuperAdmin(username.value.trim())
    appointmentOpen.value = false
    username.value = ''
    message.success('已任命平台超级管理员')
    await load()
  } catch (cause: unknown) {
    message.error(cause instanceof Error ? cause.message : '任命失败')
  } finally {
    mutating.value = false
  }
}

async function changeStatus(member: PlatformMember) {
  if (!hasPermission('platformMember:status') || mutating.value || member.userId === authStore.session?.userId) return
  mutating.value = true
  try {
    await changePlatformMemberStatus(member, member.status !== 'ENABLE')
    message.success('平台身份状态已更新')
    await load()
  } catch (cause: unknown) {
    message.error(cause instanceof Error ? cause.message : '状态更新失败')
  } finally {
    mutating.value = false
  }
}

function paginate(page: { current?: number; pageSize?: number }) {
  query.pageNum = page.current ?? 1
  query.pageSize = page.pageSize ?? 20
  void load()
}

function search() {
  query.pageNum = 1
  void load()
}

onMounted(() => { void load() })
onBeforeUnmount(() => { generation++ })
</script>

<template>
  <AdminLayout>
    <a-card class="admin-page-card">
      <template #title>
        <div class="page-heading">
          <div><h2>平台成员</h2><p>平台身份独立于租户成员，只管理平台治理权限。</p></div>
          <a-space>
            <a-button :loading="loading" @click="load">刷新</a-button>
            <a-button v-if="hasPermission('platformMember:appoint')" type="primary" @click="appointmentOpen = true">任命超管</a-button>
          </a-space>
        </div>
      </template>
      <a-form layout="inline" @finish="search">
        <a-form-item label="关键词"><a-input v-model:value="query.keyword" :maxlength="128" allow-clear placeholder="账号或名称" /></a-form-item>
        <a-form-item><a-button type="primary" html-type="submit">查询</a-button></a-form-item>
      </a-form>
      <a-alert v-if="error" type="error" :message="error" show-icon />
      <a-table class="admin-data-table" :columns="columns" :data-source="rows" row-key="id" :loading="loading"
        :pagination="{ current: query.pageNum, pageSize: query.pageSize, total, showSizeChanger: true }" @change="paginate">
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'status'"><a-tag :color="record.status === 'ENABLE' ? 'green' : 'default'">{{ record.status === 'ENABLE' ? '已启用' : '已停用' }}</a-tag></template>
          <template v-else-if="column.dataIndex === 'actions'">
            <a-popconfirm v-if="hasPermission('platformMember:status') && record.userId !== authStore.session?.userId"
              :title="record.status === 'ENABLE' ? '停用该账号的平台身份？其租户成员身份不受影响。' : '恢复该账号的平台身份？'"
              ok-text="确认" cancel-text="取消" @confirm="changeStatus(record as PlatformMember)">
              <a-button type="link" :danger="record.status === 'ENABLE'" :disabled="mutating">{{ record.status === 'ENABLE' ? '停用' : '启用' }}</a-button>
            </a-popconfirm>
            <span v-else-if="record.userId === authStore.session?.userId">当前账号</span>
          </template>
        </template>
      </a-table>
    </a-card>
    <a-modal v-model:open="appointmentOpen" title="任命平台超级管理员" ok-text="确认任命" cancel-text="取消"
      :confirm-loading="mutating" :ok-button-props="{ disabled: !username.trim() }" :mask-closable="!mutating" @ok="appoint">
      <a-alert type="warning" show-icon message="该操作授予平台最高治理权限，不授予客户业务数据权限。仅任命已核验归属的现有账号。" />
      <a-form layout="vertical">
        <a-form-item label="全局登录账号" required><a-input v-model:value="username" :maxlength="32" :disabled="mutating" /></a-form-item>
      </a-form>
    </a-modal>
    <PlatformRoles />
    <SensitiveAppointments />
  </AdminLayout>
</template>
