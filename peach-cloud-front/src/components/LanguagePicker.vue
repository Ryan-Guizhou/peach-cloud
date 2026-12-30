<script setup lang="ts">
import { computed } from 'vue'
import { languages, locale, setLocale, t } from '../composables/translations'

const selected = computed({ get: () => locale.value, set: setLocale })
function languageName(code: string) {
  if (code === 'zh_CN') return '简体中文'
  if (code === 'en_US') return 'English'
  return t('language.' + code, code)
}
</script>

<template>
  <label v-if="languages.length > 1" class="language-picker">
    <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" aria-hidden="true">
      <circle cx="12" cy="12" r="9" /><ellipse cx="12" cy="12" rx="4" ry="9" /><path d="M3 12h18" />
    </svg>
    <select v-model="selected" :aria-label="t('ui.shell.language', 'Language')">
      <option v-for="code in languages" :key="code" :value="code" :lang="code.replace('_', '-')">{{ languageName(code) }}</option>
    </select>
  </label>
</template>

<style scoped>
.language-picker { display:inline-flex; align-items:center; gap:6px; border-radius:8px; padding:6px 8px; color:var(--color-text-secondary); }
.language-picker:hover,.language-picker:focus-within { background:var(--color-bg-soft); color:var(--color-accent); }
select { max-width:120px; color:inherit; background:transparent; border:none; font:inherit; font-size:13px; cursor:pointer; }
option { color:var(--color-text-primary); background:var(--color-bg-base, white); }
@media(max-width:640px) { .language-picker { position:relative; padding:8px; } select { position:absolute; inset:0; width:100%; opacity:0; } }
</style>
