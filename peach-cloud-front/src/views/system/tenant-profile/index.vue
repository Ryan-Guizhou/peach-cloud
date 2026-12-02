<script setup lang="ts">
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { message } from 'ant-design-vue'
import AdminLayout from '../../../layouts/admin/index.vue'
import { usePermission } from '../../../composables/usePermission'
import { fetchTenantProfile, updateTenantProfile, changeOrganizationMode } from '../../../api/tenant-profile'
import type { OrganizationMode, Tenant } from '../../../api/tenant'

const { hasPermission } = usePermission()
const profile = ref<Tenant>()
const form = reactive({ tenantName: '', description: '' })
const mode = ref<OrganizationMode>('NONE')
const loading = ref(false)
const saving = ref(false)
const error = ref('')
let disposed = false

async function load() {
  if (loading.value) return
  loading.value = true
  error.value = ''
  try {
    const value = await fetchTenantProfile()
    if (disposed) return
    profile.value = value
    form.tenantName = value.tenantName
    form.description = value.description ?? ''
    mode.value = value.orgMode ?? 'NONE'
  } catch (cause: unknown) {
    if (!disposed) error.value = cause instanceof Error ? cause.message : '加载企业资料失败'
  } finally {
    if (!disposed) loading.value = false
  }
}

async function save() {
  if (!profile.value || saving.value || !hasPermission('tenantProfile:update')) return
  saving.value = true
  try {
    await updateTenantProfile({ version: profile.value.version, ...form })
    if (!disposed) message.success('企业资料已更新，请重新登录以加载最新信息')
  } catch (cause: unknown) {
    if (!disposed) error.value = cause instanceof Error ? cause.message : '更新失败'
  } finally {
    if (!disposed) saving.value = false
  }
}

async function migrate() {
  if (!profile.value || saving.value || !hasPermission('organization:update')) return
  saving.value = true
  try {
    await changeOrganizationMode(profile.value.version, mode.value)
    if (!disposed) message.success('机构模式已迁移，请重新登录')
  } catch (cause: unknown) {
    if (!disposed) error.value = cause instanceof Error ? cause.message : '迁移失败'
  } finally {
    if (!disposed) saving.value = false
  }
}

onMounted(() => { void load() })
onBeforeUnmount(() => { disposed = true })
</script>

<template>
  <AdminLayout>
    <a-card title="企业资料" :loading="loading">
      <template #extra><a-button :loading="loading" :disabled="saving" @click="load">刷新</a-button></template>
      <a-alert v-if="error" :message="error" type="error" show-icon closable @close="error = ''" />
      <template v-if="profile">
        <a-descriptions :column="1" bordered>
          <a-descriptions-item label="企业编码">{{ profile.tenantCode }}</a-descriptions-item>
          <a-descriptions-item label="开通状态">{{ profile.status }}</a-descriptions-item>
          <a-descriptions-item label="当前机构模式">{{ profile.orgMode }}</a-descriptions-item>
        </a-descriptions>
        <a-form :model="form" layout="vertical" class="profile-form" @finish="save">
          <a-form-item label="企业名称" name="tenantName" :rules="[{ required: true, whitespace: true, max: 128 }]">
            <a-input v-model:value="form.tenantName" :maxlength="128" :disabled="!hasPermission('tenantProfile:update') || saving" />
          </a-form-item>
          <a-form-item label="说明" name="description"><a-textarea v-model:value="form.description" :maxlength="500" :disabled="!hasPermission('tenantProfile:update') || saving" /></a-form-item>
          <a-button v-if="hasPermission('tenantProfile:update')" type="primary" html-type="submit" :loading="saving">保存企业资料</a-button>
        </a-form>
        <a-divider />
        <a-form layout="vertical">
          <a-form-item label="迁移机构模式">
            <a-select v-model:value="mode" :disabled="saving || !hasPermission('organization:update')" :options="[{ value: 'NONE', label: '无业务机构' }, { value: 'FLAT', label: '平级机构' }, { value: 'TREE', label: '树形机构' }]" />
          </a-form-item>
          <a-alert type="info" show-icon message="迁移不会搬迁业务记录或扩大角色范围。变为无机构前须处理所有业务机构、机构归属和机构角色分配；变为平级前须处理多级节点。成功后本企业旧会话失效。" />
          <a-popconfirm v-if="hasPermission('organization:update')" title="确认迁移并使旧权限会话失效？" @confirm="migrate">
            <a-button :disabled="saving || mode === profile.orgMode" :loading="saving" class="migration-button">确认迁移</a-button>
          </a-popconfirm>
        </a-form>
      </template>
      <a-empty v-else-if="!loading && !error" description="暂无可用企业资料" />
    </a-card>
  </AdminLayout>
</template>

<style scoped>
.profile-form { margin-top: 24px; max-width: 640px; }
.migration-button { margin-top: 16px; }
</style>
