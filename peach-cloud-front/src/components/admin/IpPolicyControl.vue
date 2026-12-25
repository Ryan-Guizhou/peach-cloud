<script setup lang="ts">
import { onMounted, onBeforeUnmount, ref } from 'vue'
import { message } from 'ant-design-vue'
import { settingGet, settingPost } from '../../api/setting'
import { usePermission } from '../../composables/usePermission'
import { useLocale } from '../../composables/useLocale'
const { hasPermission } = usePermission()
const { t } = useLocale()
const enabled = ref(false)
const loading = ref(true)
const saving = ref(false)
const error = ref('')
let disposed = false
async function load() {
  loading.value = true
  try { const value = await settingGet<boolean>('/setting/ipWhitelist/policy'); if (!disposed) { enabled.value = value; error.value = '' } }
  catch (value: unknown) { if (!disposed) error.value = value instanceof Error ? value.message : '无法加载白名单策略' }
  finally { if (!disposed) loading.value = false }
}
async function toggle() {
  if (saving.value || loading.value || error.value) return
  saving.value = true
  try {
    await settingPost<void>('/setting/ipWhitelist/policy', { enabled: !enabled.value })
    if (!disposed) { enabled.value = !enabled.value; message.success(t('common.saved', '已生效')) }
  } catch (value: unknown) { if (!disposed) error.value = value instanceof Error ? value.message : '策略发布失败，请重试' }
  finally { if (!disposed) saving.value = false }
}
onMounted(load)
onBeforeUnmount(() => { disposed = true })
</script>
<template>
  <a-alert :type="error ? 'error' : enabled ? 'warning' : 'info'" show-icon
    :message="error || (enabled ? t('ip.enabled','IP白名单已启用，空规则会拒绝访问') : t('ip.disabled','IP白名单未启用'))">
    <template #action>
      <a-space>
        <a-button size="small" :loading="loading" @click="load">{{ t('刷新') }}</a-button>
        <a-popconfirm v-if="hasPermission('ipWhitelist:update')" :title="t('ip.confirm','立即切换白名单策略？请确保当前出口地址在允许范围内。')" @confirm="toggle">
          <a-button size="small" :loading="saving" :disabled="loading || Boolean(error)">{{ enabled ? t('ip.disable','停用') : t('ip.enable','启用') }}</a-button>
        </a-popconfirm>
      </a-space>
    </template>
  </a-alert>
</template>
