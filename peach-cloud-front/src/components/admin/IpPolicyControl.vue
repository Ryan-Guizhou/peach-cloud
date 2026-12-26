<script setup lang="ts">
import { Alert as AAlert, Button as AButton, Popconfirm as APopconfirm, Space as ASpace } from 'ant-design-vue'
import { tr } from '../../composables/translations'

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
  catch (value: unknown) { if (!disposed) error.value = value instanceof Error ? value.message : tr('ui.shell.could.not.load.the.allowlist.policy') }
  finally { if (!disposed) loading.value = false }
}
async function toggle() {
  if (saving.value || loading.value || error.value) return
  saving.value = true
  try {
    await settingPost<void>('/setting/ipWhitelist/policy', { enabled: !enabled.value })
    if (!disposed) { enabled.value = !enabled.value; message.success(t('ip.applied')) }
  } catch (value: unknown) { if (!disposed) error.value = value instanceof Error ? value.message : tr('ui.shell.could.not.publish.the.policy.try.again') }
  finally { if (!disposed) saving.value = false }
}
onMounted(load)
onBeforeUnmount(() => { disposed = true })
</script>
<template>
  <a-alert :type="error ? 'error' : enabled ? 'warning' : 'info'" show-icon
    :message="error || (enabled ? t('ip.enabled') : t('ip.disabled'))">
    <template #action>
      <a-space>
        <a-button size="small" :loading="loading" @click="load">{{ t('ui.shell.refresh') }}</a-button>
        <a-popconfirm v-if="hasPermission('ipWhitelist:update')" :title="t('ip.confirm')" @confirm="toggle">
          <a-button size="small" :loading="saving" :disabled="loading || Boolean(error)">{{ enabled ? t('ip.disable') : t('ip.enable') }}</a-button>
        </a-popconfirm>
      </a-space>
    </template>
  </a-alert>
</template>
