<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, withBase } from 'vitepress'
import { manualLink } from './manual-link'
import { useData } from 'vitepress'
import VPNavBarSearch from 'vitepress/dist/client/theme-default/components/VPNavBarSearch.vue'

import ManualThemeSwitch from './ManualThemeSwitch.vue'

const props = defineProps<{
  isHome: boolean
  pageTitle: string
}>()

defineEmits<{
  'toggle-menu': []
}>()

const { theme } = useData()
const route = useRoute()

const navItems = computed(() => theme.value.nav ?? [])

function navIsActive(activeMatch: string | undefined, link: string): boolean {
  if (activeMatch) {
    return new RegExp(activeMatch).test(route.path)
  }
  return route.path === withBase(link) || route.path.startsWith(`${withBase(link)}`)
}
</script>

<template>
  <header class="manual-topbar">
    <div class="manual-topbar__left">
      <button
        v-if="!isHome"
        type="button"
        class="manual-menu-btn"
        aria-label="打开目录"
        @click="$emit('toggle-menu')"
      >
        <svg width="18" height="18" viewBox="0 0 24 24" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
          <path d="M3 5h18M3 12h18M3 19h18" />
        </svg>
      </button>

      <a v-if="isHome" class="manual-brand" :href="withBase('/')">
        <img class="manual-brand__mark" :src="withBase('/logo-mark.svg')" alt="" />
        <div class="manual-brand__meta">
          <strong>Peach Cloud</strong>
          <small>用户手册</small>
        </div>
      </a>

      <div v-else class="manual-crumbs">
        <span>Peach Cloud</span>
        <span class="manual-crumbs__sep">/</span>
        <strong>{{ pageTitle }}</strong>
      </div>
    </div>

    <div class="manual-topbar__actions">
      <VPNavBarSearch class="manual-search" />

      <nav class="manual-topnav" aria-label="手册分区">
        <a
          v-for="item in navItems"
          :key="item.link"
          class="manual-topnav__item"
          :class="{ 'is-active': navIsActive(item.activeMatch, item.link) }"
          :href="manualLink(item.link)"
        >
          {{ item.text }}
        </a>
      </nav>

      <ManualThemeSwitch />
    </div>
  </header>
</template>
