<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'
import {
  Alert as AAlert, Button as AButton, Card as ACard, Input as AInput,
  Space as ASpace, message,
} from 'ant-design-vue'
import { fetchBrandPolicy, saveBrandPolicy } from '../../../api/brand'
import type { BrandPolicy } from '../../../types/brand'
import { tr } from '../../../composables/translations'
import { usePermission } from '../../../composables/usePermission'

const { hasPermission } = usePermission()
const policy = ref<BrandPolicy>()
const busy = ref(false)
const error = ref('')
let disposed = false
onUnmounted(() => { disposed = true })

/** 记录加载失败的字段，切换地址后自动清除对应标记。 */
const previewBroken = ref<Record<string, boolean>>({})

function onPreviewError(field: string) {
  previewBroken.value = { ...previewBroken.value, [field]: true }
}

function onPreviewLoad(field: string) {
  if (!previewBroken.value[field]) return
  const next = { ...previewBroken.value }
  delete next[field]
  previewBroken.value = next
}

/** 地址变化时清除该字段的失败标记，使新地址可以重新尝试加载。 */
function onAddressChange(field: string) {
  if (!previewBroken.value[field]) return
  const next = { ...previewBroken.value }
  delete next[field]
  previewBroken.value = next
}

async function run(action: 'load' | 'save') {
  if (busy.value) return
  busy.value = true
  error.value = ''
  try {
    if (action === 'load') {
      policy.value = await fetchBrandPolicy()
      previewBroken.value = {}
    } else if (policy.value && hasPermission('brandSettings:update')) {
      await saveBrandPolicy(policy.value)
      if (!disposed) message.success(tr('ui.brand.saved'))
    }
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : tr('ui.http.request.failed')
  } finally {
    busy.value = false
  }
}

onMounted(() => run('load'))
</script>

<template>
  <a-card :title="tr('menu.M0040')" :loading="busy && !policy">
    <a-alert v-if="error" class="brand-error" type="error" :message="error" show-icon />
    <a-space v-if="policy" direction="vertical" size="large" class="brand-form">
      <span class="brand-hint">{{ tr('ui.brand.hint') }}</span>
      <div class="brand-field">
        <label>{{ tr('ui.brand.logo') }}</label>
        <a-input v-model:value="policy.logoUrl" @change="onAddressChange('logoUrl')" :disabled="busy || !hasPermission('brandSettings:update')"
                 placeholder="https://example.com/logo.svg" allow-clear />
        <img v-if="policy.logoUrl && !previewBroken.logoUrl" :src="policy.logoUrl" class="brand-preview"
             :alt="tr('ui.brand.logo')" @error="onPreviewError('logoUrl')" @load="onPreviewLoad('logoUrl')" />
      </div>

      <div class="brand-field">
        <label>{{ tr('ui.brand.logoDark') }}</label>
        <a-input v-model:value="policy.logoDarkUrl" @change="onAddressChange('logoDarkUrl')" :disabled="busy || !hasPermission('brandSettings:update')"
                 placeholder="https://example.com/logo-dark.svg" allow-clear />
        <img v-if="policy.logoDarkUrl && !previewBroken.logoDarkUrl" :src="policy.logoDarkUrl" class="brand-preview brand-preview--dark"
             :alt="tr('ui.brand.logoDark')" @error="onPreviewError('logoDarkUrl')" @load="onPreviewLoad('logoDarkUrl')" />
      </div>

      <div class="brand-field">
        <label>{{ tr('ui.brand.favicon') }}</label>
        <a-input v-model:value="policy.faviconUrl" @change="onAddressChange('faviconUrl')" :disabled="busy || !hasPermission('brandSettings:update')"
                 placeholder="/favicon.ico" allow-clear />
        <img v-if="policy.faviconUrl && !previewBroken.faviconUrl" :src="policy.faviconUrl" class="brand-preview brand-preview--icon"
             :alt="tr('ui.brand.favicon')" @error="onPreviewError('faviconUrl')" @load="onPreviewLoad('faviconUrl')" />
      </div>

      <div class="brand-field">
        <label>{{ tr('ui.brand.copyright') }}</label>
        <a-input v-model:value="policy.copyrightText" :disabled="busy || !hasPermission('brandSettings:update')"
                 :maxlength="256" allow-clear />
      </div>

      <div class="brand-field">
        <label>{{ tr('ui.brand.icp') }}</label>
        <a-input v-model:value="policy.icpLicense" :disabled="busy || !hasPermission('brandSettings:update')"
                 :maxlength="128" allow-clear />
      </div>

      <a-space>
        <a-button :disabled="busy" @click="run('load')">{{ tr('ui.brand.reset') }}</a-button>
        <a-button v-if="hasPermission('brandSettings:update')" type="primary" :loading="busy" @click="run('save')">
          {{ tr('ui.brand.save') }}
        </a-button>
      </a-space>
    </a-space>
    <a-button v-else @click="run('load')">{{ tr('ui.brand.retry') }}</a-button>
  </a-card>
</template>

<style scoped>
.brand-form { width: 100%; max-width: 640px; }
.brand-field { display: flex; flex-direction: column; gap: 8px; }
.brand-field label { color: var(--color-text-secondary); font-size: 13px; font-weight: 700; }
.brand-hint { color: var(--color-text-muted); font-size: 12px; }
.brand-preview { display: block; max-width: 100%; width: 200px; padding: 8px; border: 1px solid var(--color-border); border-radius: 8px; background: var(--color-bg-surface); }
.brand-preview--dark { background: #1f2937; }
.brand-preview--icon { width: 48px; height: 48px; object-fit: contain; }
.brand-error { margin-bottom: 16px; }
</style>
