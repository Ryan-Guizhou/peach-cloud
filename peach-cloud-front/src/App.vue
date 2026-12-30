<script setup lang="ts">
import { Alert as AAlert, Button as AButton, ConfigProvider as AConfigProvider } from 'ant-design-vue'
import { useAppearance } from './composables/useAppearance'
import { brandConfig, loadBrandConfig } from './composables/useBrandConfig'
import { ready, t, tr } from './composables/translations'

import { onMounted, onBeforeUnmount, ref, watchEffect } from 'vue'
import { useRoute } from 'vue-router'
import enUS from 'ant-design-vue/es/locale/en_US'
import zhCN from 'ant-design-vue/es/locale/zh_CN'
import { useLocale } from './composables/useLocale'
const theme = useAppearance()
const { locale, refresh, checkVersion } = useLocale()
const route = useRoute()
// 语言包未就绪时没有已发布资源，只按当前界面语言给出内置兜底。
const shellFallback = (key: string) => {
  const english = locale.value.startsWith('en')
  if (key === 'ui.shell.unable.to.load.translations') return english ? 'Unable to load translations' : '语言资源加载失败'
  return english ? 'Retry' : '重试'
}
watchEffect(() => {
  const authTitles: Record<string, string> = {
    login: 'ui.shell.sign.in', 'forgot-password': 'ui.shell.recover.password',
  }
  const title = route.meta.title
    ? t('menu.' + String(route.meta.menuCode ?? ''), t(String(route.meta.title)))
    : t(authTitles[String(route.name)] ?? '', '')
  document.title = ready.value && title ? title + ' · Peach Cloud' : 'Peach Cloud'
})

// 品牌配置决定页签图标；未配置时保留主题生成的图标。
watchEffect(() => {
  const favicon = brandConfig.value?.faviconUrl
  if (!favicon) return
  let link = document.querySelector<HTMLLinkElement>('link[rel="icon"]')
  if (!link) {
    link = document.createElement('link')
    link.rel = 'icon'
    document.head.appendChild(link)
  }
  link.href = favicon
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
  void loadBrandConfig()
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
    <!-- 语言包尚未加载时只能使用页面内置兜底，加载后优先使用已发布文案。 -->
    <a-alert v-if="!ready && languageError" type="warning"
      :message="t('ui.shell.unable.to.load.translations', shellFallback('ui.shell.unable.to.load.translations'))" show-icon>
      <template #action>
        <a-button @click="refreshLanguage">{{ t('shell.retry', shellFallback('shell.retry')) }}</a-button>
      </template>
    </a-alert>
    <a-alert v-else-if="languageError" type="warning" :message="tr(languageError)" show-icon>
      <template #action><a-button size="small" @click="refreshLanguage">{{ tr('shell.retry') }}</a-button></template>
    </a-alert>
    <RouterView v-if="ready" />
  </a-config-provider>
</template>
