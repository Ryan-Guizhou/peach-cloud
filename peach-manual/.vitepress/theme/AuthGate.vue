<script setup lang="ts">
import { onMounted, onBeforeUnmount, ref } from 'vue'

import { useRouter, withBase } from 'vitepress'
import { verifyManualAccess } from './auth-gate'

const ready = ref(false)
const router = useRouter()
const blocked = ref(false)
const statusMessage = ref('正在验证登录状态…')

let channel: BroadcastChannel | undefined
let checking = false
let disposed = false

async function checkSession() {
  if (checking || disposed) return
  checking = true
  try {
    const result = await verifyManualAccess()
    if (disposed) return
    if (result.ok) {
      // 鉴权前静态页只有登录提示，首次访问需要加载含正文的完整页面模块。
      if (!ready.value && import.meta.env.PROD) await router.go(window.location.href)
      if (!disposed) ready.value = true
      return
    }
    ready.value = false
    if (result.redirectUrl) {
      window.location.replace(result.redirectUrl)
      return
    }
    blocked.value = true
    statusMessage.value = result.message ?? '当前无法访问用户手册'
  } catch {
    if (disposed) return
    ready.value = false
    blocked.value = true
    statusMessage.value = '手册加载失败，请刷新页面重试。'
  } finally {
    checking = false
  }
}

function onVisible() {
  if (!document.hidden) void checkSession()
}

onMounted(() => {
  if (typeof BroadcastChannel !== 'undefined') {
    channel = new BroadcastChannel('peach.session.invalidated')
    channel.onmessage = () => { void checkSession() }
  }
  document.addEventListener('visibilitychange', onVisible)
  void checkSession()
})

onBeforeUnmount(() => {
  disposed = true
  channel?.close()
  document.removeEventListener('visibilitychange', onVisible)
})
</script>

<template>
  <div v-if="!ready" class="manual-auth-gate">
    <div class="manual-auth-gate__panel">
      <div class="manual-auth-gate__brand">
        <img class="manual-auth-gate__mark" :src="withBase('/logo-mark.svg')" alt="" />
        <div>
          <strong>Peach Cloud</strong>
          <small>用户手册</small>
        </div>
      </div>
      <p>{{ statusMessage }}</p>
      <a v-if="blocked" class="manual-auth-gate__link" href="/login">前往登录</a>
    </div>
  </div>
  <slot v-else />
</template>
