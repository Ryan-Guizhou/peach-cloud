<script setup lang="ts">
import { Badge as ABadge } from 'ant-design-vue'
import { computed } from 'vue'
import { tr } from '../../composables/translations'

import { ref, onMounted, watch } from 'vue'
import { useLocale } from '../../composables/useLocale'

import { useRouter } from 'vue-router'
import TopbarMenu from './TopbarMenu.vue'
import { fetchCategoryCounts } from '../../api/message'
import { useAuthStore } from '../../stores/auth'
import { useWebSocketStore } from '../../stores/websocket'

const authStore = useAuthStore()
const { t } = useLocale()
const webSocketStore = useWebSocketStore()

const router = useRouter()
const open = ref(false)
const categories = computed(() => ([
  { key: 'message', label: tr('ui.shell.notifications') },
  { key: 'announcement', label: tr('ui.shell.announcements') },
  { key: 'todo', label: tr('ui.shell.to.do') },
] as const))
const counts = ref<Awaited<ReturnType<typeof fetchCategoryCounts>>>()
const failed = ref(false)

watch([open, () => webSocketStore.unreadCount], async ([visible], _, onCleanup) => {
  let active = true
  onCleanup(() => { active = false })
  counts.value = undefined
  failed.value = false
  if (!visible) return
  try {
    const result = await fetchCategoryCounts()
    if (active) counts.value = result
  } catch {
    if (active) failed.value = true
  }
})

onMounted(() => {
  webSocketStore.connect(authStore.session)
})

watch(
  () => [authStore.session?.token, authStore.session?.orgId],
  () => {
    open.value = false
    webSocketStore.disconnect()
    webSocketStore.connect(authStore.session)
  },
)
</script>

<template>
  <TopbarMenu v-if="authStore.loginInfo?.permissionList?.includes('messageCenter:view') && router.hasRoute('message-center')"
    v-model:open="open" :label="t('message.center.title') + ' · ' + t('notice.unread') + ' ' + webSocketStore.unreadCount">
    <template #trigger>
      <a-badge :count="webSocketStore.unreadCount" size="small">
        <svg class="bell" width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="currentColor"
          stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <path d="M18.5 10a6.5 6.5 0 0 0-13 0c0 4-2 5-2 7h17c0-2-2-3-2-7ZM10 20a2.5 2.5 0 0 0 4 0M12 2v1.5" />
        </svg>
      </a-badge>
    </template>
    <template #default="{ close }">
      <strong>{{ t('message.center.title') }}</strong>
      <small>{{ tr(webSocketStore.connected ? 'ui.workspace.notifications.connected' : 'ui.workspace.notifications.disconnected') }}</small>
      <router-link v-for="item in categories" :key="item.key" class="console-menu-item"
        :to="{ name: 'message-center', query: { category: item.key } }" @click="close()">
        {{ t(item.label) }}
        <span v-if="counts" :class="{ unread: counts[item.key] > 0 }">{{ counts[item.key] }}</span>
        <span v-else>{{ failed ? '—' : '…' }}</span>
      </router-link>
      <small v-if="failed" role="alert">{{ t('ui.shell.unable.to.refresh.unread.counts') }}</small>
    </template>
  </TopbarMenu>
</template>

<style scoped>
.bell { display: block; color: var(--color-text-secondary); }
strong, small { display: block; margin: 4px 10px; }
small { color: var(--color-text-muted); font-size: 12px; margin-bottom: 8px; }
.unread { background: var(--color-bg-soft); color: var(--color-accent); padding: 1px 7px; border-radius: 12px; }
</style>
