<script setup lang="ts">
import { onMounted, onBeforeUnmount, ref } from 'vue'
import enUS from 'ant-design-vue/es/locale/en_US'
import zhCN from 'ant-design-vue/es/locale/zh_CN'
import { useLocale } from './composables/useLocale'
const { locale, refresh, checkVersion } = useLocale()
const languageError = ref('')
let disposed = false
let versionTimer: ReturnType<typeof setInterval> | undefined
async function refreshLanguage() {
  try { await refresh(); if (!disposed) languageError.value = '' }
  catch (error: unknown) {
    if (!disposed) languageError.value = error instanceof Error ? error.message : '语言资源加载失败'
  }
}
async function checkLanguageVersion() {
  if (disposed || document.visibilityState !== 'visible') return
  try { await checkVersion(); if (!disposed) languageError.value = '' }
  catch (error: unknown) {
    if (!disposed) languageError.value = error instanceof Error ? error.message : '语言版本核对失败'
  }
}
onMounted(() => {
  void refreshLanguage()
  window.addEventListener('peach:settings-changed', refreshLanguage)
  window.addEventListener('online', refreshLanguage)
  document.addEventListener('visibilitychange', checkLanguageVersion)
  versionTimer = setInterval(() => { void checkLanguageVersion() }, 2000)
})
onBeforeUnmount(() => {
  disposed = true
  if (versionTimer) clearInterval(versionTimer)
  window.removeEventListener('peach:settings-changed', refreshLanguage)
  window.removeEventListener('online', refreshLanguage)
  document.removeEventListener('visibilitychange', checkLanguageVersion)
})
</script>
<template>
  <a-config-provider :locale="locale.startsWith('en') ? enUS : zhCN">
    <a-alert v-if="languageError" type="warning" :message="languageError" show-icon>
      <template #action><a-button size="small" @click="refreshLanguage">重试 / Retry</a-button></template>
    </a-alert>
    <RouterView />
  </a-config-provider>
</template>
