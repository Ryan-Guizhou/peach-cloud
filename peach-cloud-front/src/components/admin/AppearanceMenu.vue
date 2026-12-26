<script setup lang="ts">
import { appearance, appearances, selectAppearance } from '../../composables/useAppearance'
import { tr } from '../../composables/translations'
import TopbarMenu from './TopbarMenu.vue'
</script>

<template>
  <TopbarMenu :label="tr('theme.title')">
    <template #trigger>
      <svg viewBox="0 0 24 24" width="21" height="21" fill="none" stroke="currentColor" stroke-width="1.7" aria-hidden="true">
        <path d="M12 3a9 9 0 1 0 0 18c2 0 2.5-1.6 1.7-3.2S13.5 15 15.4 15H18c5.7 0 3.6-12-6-12Z"/>
        <g fill="currentColor" stroke="none">
          <circle cx="7" cy="12" r="1.35"/><circle cx="10" cy="8" r="1.35"/><circle cx="15" cy="8.5" r="1.35"/>
        </g>
      </svg>
    </template>
    <template #default="{ close }">
      <strong>{{ tr('theme.title') }}</strong>
      <button v-for="item in appearances" :key="item.id" type="button"
        :aria-pressed="appearance.id === item.id" @click="selectAppearance(item); close()">
        <span class="sample" aria-hidden="true"
          :style="{ '--paper': item.canvas, '--side': item.rail, '--ink': item.accent, borderRadius: item.radius / 2 + 'px' }" />
        {{ tr('theme.' + item.id) }}
        <svg v-if="appearance.id === item.id" width="16" height="16" viewBox="0 0 16 16" aria-hidden="true">
          <path d="m2 8 4 4 8-8" fill="none" stroke="currentColor" stroke-width="2" />
        </svg>
      </button>
    </template>
  </TopbarMenu>
</template>

<style scoped>
strong { display: block; padding: 8px 10px 12px; font-size: 14px; }
button {
  display: grid;
  grid-template-columns: 50px 1fr 16px;
  align-items: center;
  gap: 12px;
  width: 100%;
  padding: 10px;
  border-radius: var(--control-radius);
  color: var(--color-text-secondary);
  background: transparent;
  text-align: left;
  font-size: 14px;
}
button:hover { background: var(--color-bg-canvas); }
button[aria-pressed="true"] { color: var(--color-accent); background: var(--color-bg-soft); font-weight: 600; }
.sample {
  height: 34px;
  border: 1px solid #121e3424;
  background:
    linear-gradient(var(--ink) 0 0) 3px 6px / 7px 3px,
    linear-gradient(var(--ink) 0 0) right 4px top 5px / 10px 4px,
    linear-gradient(white 0 0) right 4px bottom 4px / 27px 14px,
    linear-gradient(90deg, var(--side) 13px, var(--paper) 13px);
  background-repeat: no-repeat;
}
</style>
