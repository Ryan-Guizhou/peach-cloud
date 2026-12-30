<script setup lang="ts">
import { useData, withBase } from 'vitepress'
import { useSidebar } from 'vitepress/dist/client/theme-default/composables/sidebar'
import { manualLink } from './manual-link'
import ManualNavItems from './ManualNavItems.vue'

defineProps<{
  open: boolean
}>()

const { sidebarGroups } = useSidebar()
const { theme } = useData()
const integrated = import.meta.env.VITE_MANUAL_AUTH_ENABLED !== 'false'
</script>

<template>
  <aside class="manual-sidebar" :class="{ 'is-open': open }">
    <div class="manual-sidebar__head">
      <a class="manual-brand" :href="withBase('/')">
        <img class="manual-brand__mark" :src="withBase('/logo-mark.svg')" alt="" />
        <div class="manual-brand__meta">
          <strong>Peach Cloud</strong>
          <small>用户手册</small>
        </div>
      </a>
    </div>

    <nav class="manual-sidebar__nav" aria-label="手册目录">
      <div class="manual-sections">
        <a v-for="item in theme.nav" :key="item.link" class="manual-nav__item" :href="manualLink(item.link)">
          {{ item.text }}
        </a>
      </div>
      <section
        v-for="(group, index) in sidebarGroups"
        :key="`${group.text ?? 'group'}-${index}`"
        class="manual-nav__section"
      >
        <div v-if="group.text" class="manual-nav__title">{{ group.text }}</div>
        <ManualNavItems :items="group.items" />
      </section>
    </nav>

    <div v-if="integrated" class="manual-sidebar__foot">
      <a class="manual-nav__item" href="/" target="_self">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
          <path d="M20 12H4m7-7-7 7 7 7" />
        </svg>
        返回控制台
      </a>
    </div>
  </aside>
</template>
