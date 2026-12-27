<script setup lang="ts">
import { Alert as AAlert, Button as AButton, ConfigProvider as AConfigProvider } from 'ant-design-vue'
import { useAppearance } from './composables/useAppearance'
import { ready, t, tr } from './composables/translations'

import { onMounted, onBeforeUnmount, ref, watchEffect } from 'vue'
import { useRoute } from 'vue-router'
import enUS from 'ant-design-vue/es/locale/en_US'
import zhCN from 'ant-design-vue/es/locale/zh_CN'
import { useLocale } from './composables/useLocale'
const theme = useAppearance()
const { locale, refresh, checkVersion } = useLocale()
const route = useRoute()
watchEffect(() => {
  const authTitles: Record<string, string> = {
    login: 'ui.shell.sign.in', register: 'ui.shell.register', 'forgot-password': 'ui.shell.recover.password',
  }
  const title = route.meta.title
    ? t('menu.' + String(route.meta.menuCode ?? ''), t(String(route.meta.title)))
    : t(authTitles[String(route.name)] ?? '', '')
  document.title = ready.value && title ? title + ' · Peach Cloud' : 'Peach Cloud'
})
const languageError = ref('')
let disposed = false
let versionTimer: ReturnType<typeof setInterval> | undefined
async function refreshLanguage() {
  try { await refresh(); if (!disposed) languageError.value = '' }
  catch {
    if (!disposed) languageError.value = 'ui.shell.unable.to.load.translations'
  }
}
async function checkLanguageVersion(event?: Event) {
  if (disposed || document.visibilityState !== 'visible') return
  if (!ready.value) return
  try { await checkVersion(event?.type === 'peach:settings-changed'); if (!disposed) languageError.value = '' }
  catch {
    if (!disposed) languageError.value = 'ui.shell.language.version.check.failed'
  }
}
function syncSettings(event: Event) {
  if (ready.value) void checkLanguageVersion(event)
  else void refreshLanguage()
}
onMounted(() => {
  void refreshLanguage()
  window.addEventListener('peach:settings-changed', syncSettings)
  window.addEventListener('online', syncSettings)
  document.addEventListener('visibilitychange', checkLanguageVersion)
  versionTimer = setInterval(() => { void checkLanguageVersion() }, 2000)
})
onBeforeUnmount(() => {
  disposed = true
  if (versionTimer) clearInterval(versionTimer)
  window.removeEventListener('peach:settings-changed', syncSettings)
  window.removeEventListener('online', syncSettings)
  document.removeEventListener('visibilitychange', checkLanguageVersion)
})
</script>
<template>
  <a-config-provider :theme="theme" :locale="locale.startsWith('en') ? enUS : zhCN">
    <a-alert v-if="!ready && languageError" type="warning" :message="locale.startsWith('en') ? 'Unable to load translations' : '语言资源加载失败'" show-icon>
      <template #action><a-button @click="refreshLanguage">{{ locale.startsWith('en') ? 'Retry' : '重试' }}</a-button></template>
    </a-alert>
    <a-alert v-else-if="languageError" type="warning" :message="tr(languageError)" show-icon>
      <template #action><a-button size="small" @click="refreshLanguage">{{ tr('shell.retry') }}</a-button></template>
    </a-alert>
    <RouterView v-if="ready" />
  </a-config-provider>
</template>
