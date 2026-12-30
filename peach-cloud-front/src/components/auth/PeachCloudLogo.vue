<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { tr } from '../../composables/translations'
import { appearance } from '../../composables/useAppearance'

const props = defineProps<{
  compact?: boolean
  logoUrl?: string
  logoDarkUrl?: string
  brandName?: string
}>()

/**
 * pine 风格的侧栏是深色底，需要浅色标识才可见；
 * 其余风格使用浅色底，取常规标识。深色标识留空时回退到常规标识。
 */
const resolvedLogo = computed(() => {
  const dark = props.logoDarkUrl
  return appearance.value.rail === '#112e32' && dark ? dark : props.logoUrl
})

/** 图片加载失败时回退到内置 SVG，避免出现空白品牌区。 */
const failed = ref(false)
watch(resolvedLogo, () => { failed.value = false })
const showImage = computed(() => Boolean(resolvedLogo.value) && !failed.value)
</script>

<template>
  <div :class="`brand${compact ? ' brand--compact' : ''}`">
    <img
      v-if="showImage"
      :src="resolvedLogo"
      class="brand__image"
      :alt="brandName || 'Peach Cloud'"
      @error="failed = true"
    />
    <svg
      v-else
      class="brand__icon"
      viewBox="0 0 48 48"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-hidden="true"
    >
      <rect width="48" height="48" rx="15" fill="var(--color-accent)" />
      <path d="M14 15.5H34" stroke="#6DD3FF" stroke-width="2.8" stroke-linecap="round" opacity="0.9" />
      <path d="M14 24H34" stroke="#FFFFFF" stroke-width="2.8" stroke-linecap="round" opacity="0.75" />
      <path d="M14 32.5H34" stroke="#FFB14A" stroke-width="2.8" stroke-linecap="round" opacity="0.9" />
      <circle cx="14" cy="15.5" r="4.2" fill="#FF8A4C" />
      <circle cx="24" cy="24" r="4.2" fill="#6DD3FF" />
      <circle cx="34" cy="32.5" r="4.2" fill="#FFD84D" />
    </svg>
    <div class="brand__text">
      <strong>{{ brandName || 'Peach Cloud' }}</strong>
      <span>{{ tr('shell.controlPanel') }}</span>
    </div>
  </div>
</template>

<style scoped>
.brand__image { display: block; max-height: 48px; max-width: 160px; object-fit: contain; }
.brand--compact .brand__image { max-height: 32px; max-width: 120px; }
</style>
