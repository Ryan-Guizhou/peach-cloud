<script setup lang="ts">
import { useRoute, withBase } from 'vitepress'
import { manualLink } from './manual-link'

interface SidebarItem {
  text?: string
  link?: string
  items?: SidebarItem[]
}

defineProps<{
  items: SidebarItem[]
}>()

const route = useRoute()

function linkIsActive(link: string): boolean {
  const normalize = (path: string) => path.replace(/(?:\/index)?\.html$/, '').replace(/\/$/, '')
  return normalize(route.path) === normalize(withBase(link))
}
</script>

<template>
  <template v-for="(item, index) in items" :key="`${item.text ?? 'item'}-${index}`">
    <a
      v-if="item.link"
      class="manual-nav__item"
      :aria-current="linkIsActive(item.link) ? 'page' : undefined"
      :href="manualLink(item.link)"
    >
      <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"
        stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <path d="M5 3h10l4 4v14H5z M14 3v6h5 M9 13h6 M9 17h4" />
      </svg>
      {{ item.text }}
    </a>
    <ManualNavItems v-else-if="item.items" :items="item.items" />
  </template>
</template>
