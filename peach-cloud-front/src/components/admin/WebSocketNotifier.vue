<script setup lang="ts">
import { onMounted, watch } from 'vue'
import { useLocale } from '../../composables/useLocale'

import { useAuthStore } from '../../stores/auth'
import { useWebSocketStore } from '../../stores/websocket'

const authStore = useAuthStore()
const { t } = useLocale()
const webSocketStore = useWebSocketStore()

onMounted(() => {
  webSocketStore.connect(authStore.session)
})

watch(
  () => [authStore.session?.token, authStore.session?.orgId],
  () => {
    webSocketStore.disconnect()
    webSocketStore.connect(authStore.session)
  },
)
</script>

<template>
  <span class="ws-status" :class="{ 'ws-status--connected': webSocketStore.connected }">
    {{ t(webSocketStore.connected ? '实时通知已连接' : '实时通知未连接') }}
    <a-badge :count="webSocketStore.unreadCount" />
  </span>
</template>
