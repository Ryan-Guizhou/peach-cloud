<script setup lang="ts">
import { useLocale } from '../../composables/useLocale'
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'

import { switchContext } from '../../api/admin'
import { submitLogout } from '../../api/auth'
import WebSocketNotifier from '../../components/admin/WebSocketNotifier.vue'
import SidebarNav from './SidebarNav.vue'
import { buildMenuGroups } from '../../router/dynamic'
import { clearDynamicRoutes, syncDynamicRoutes } from '../../router'
import { useAuthStore } from '../../stores/auth'
import { useWebSocketStore } from '../../stores/websocket'
import { isManualFeatureEnabled, openPeachManual } from '../../utils/manual'

const { locale, languages, t, setLocale } = useLocale()
withDefaults(defineProps<{ responsive?: boolean }>(), { responsive: true })
const isLoggingOut = ref(false)
const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const webSocketStore = useWebSocketStore()
const isSwitching = ref(false)
const selectedOrgKey = ref(authStore.session?.orgId ?? '')

const menuGroups = computed(() => buildMenuGroups(authStore.loginInfo))
const userOrgOptions = computed(() => (authStore.loginInfo?.userOrgList ?? []).map(item => ({
  label: `${item.orgName ?? item.orgCode ?? '机构'}`,
  value: item.orgId ?? '',
  orgId: item.orgId ?? '',
})))

const title = computed(() => String(route.meta.title ?? 'Peach Cloud'))
const activePath = computed(() => route.path)
const roleLabel = computed(() => authStore.loginInfo?.roleList?.[0]?.roleName ?? '控制台用户')
const manualEnabled = isManualFeatureEnabled()
const avatarText = computed(() => {
  const name = authStore.session?.userName ?? 'U'
  return name.slice(0, 2).toUpperCase()
})

async function handleMenuClick(path: string) {
  await router.push(path)
}

async function handleSwitchContext(value: unknown) {
  if (isSwitching.value) return
  const orgKey = String(value ?? '')
  const option = userOrgOptions.value.find(item => item.value === orgKey)
  if (!option || !authStore.session) {
    return
  }
  isSwitching.value = true
  try {
    const loginInfo = await switchContext({
      orgId: option.orgId,
    })
    authStore.replaceLoginInfo(loginInfo)
    syncDynamicRoutes()
    message.success('已切换当前机构上下文')
    await router.replace('/workspace')
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : '切换机构失败')
    selectedOrgKey.value = authStore.session.orgId
  } finally {
    isSwitching.value = false
  }
}

// 老会话保留了迁移前的单页菜单，进入监控时向认证服务重新获取授权目录。
onMounted(() => {
  if (route.path === '/runtime-monitor' && authStore.loginInfo?.menuList?.some(
    menu => menu.menuCode === 'M0021' && menu.menuUrl === route.path && menu.isLeaf !== 0,
  )) void refreshPermissions(true)
})

async function refreshPermissions(restoreMonitor = false) {
  if (isSwitching.value || !authStore.session) return
  isSwitching.value = true
  try {
    const { token, orgId } = authStore.session
    const loginInfo = await switchContext({ orgId })
    if (authStore.session?.token !== token || authStore.session.orgId !== orgId) return
    authStore.replaceLoginInfo(loginInfo)
    selectedOrgKey.value = loginInfo.orgId
    syncDynamicRoutes()
    if (restoreMonitor) {
      if (route.path !== '/runtime-monitor') return
      if (loginInfo.routerList?.some(item => item.routerUrl === '/runtime-monitor')
        && loginInfo.permissionList?.includes('runtimeMonitor:view')) {
        if (loginInfo.routerList.some(item => item.routerUrl === '/runtime-monitor/redis')) {
          await router.replace({ path: route.path, force: true })
        }
        return
      }
    }
    message.success('权限与机构列表已刷新')
    await router.replace('/workspace')
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : '刷新权限失败')
  } finally {
    isSwitching.value = false
  }
}

async function logout() {
  if (isLoggingOut.value) return
  isLoggingOut.value = true
  try { await submitLogout() }
  catch (error: unknown) {
    message.error(error instanceof Error ? error.message : '退出失败，请重试')
    isLoggingOut.value = false
    return
  }
  webSocketStore.disconnect()
  authStore.clearSession()
  clearDynamicRoutes()
  await router.replace('/login')
}

function handleOpenManual() {
  openPeachManual('/')
}
</script>

<template>
  <div class="console-shell" :class="{ 'console-shell--responsive': responsive }">
    <aside class="console-sidebar">
      <div class="console-sidebar__head">
        <div class="console-brand">
          <span class="console-brand__mark">P</span>
          <div class="console-brand__meta">
            <strong>Peach Cloud</strong>
            <small>CONTROL PLANE</small>
          </div>
        </div>
      </div>

      <SidebarNav :groups="menuGroups" :active-path="activePath" @navigate="handleMenuClick" />

      <div class="console-sidebar__foot">
        <label for="context-org">{{ t('当前机构') }}</label>
        <a-select id="context-org" v-model:value="selectedOrgKey" class="context-select"
          :loading="isSwitching" :disabled="isSwitching || userOrgOptions.length < 2"
          :options="userOrgOptions" :placeholder="t('ui.org', '选择机构上下文')"
          placement="topLeft" @change="handleSwitchContext" />
      </div>
    </aside>

    <header class="console-topbar">
      <div class="console-crumbs">
        <span>Peach Cloud</span>
        <span class="console-crumbs__sep">/</span>
        <strong>{{ t(title) }}</strong>
      </div>
      <div class="console-topbar__actions">
        <a-select :value="locale" aria-label="Language" style="min-width: 110px"
          :options="languages.map(value => ({ value, label: value === 'zh_CN' ? '简体中文' : value === 'en_US' ? 'English' : value }))"
          @change="setLocale" />
        <WebSocketNotifier />
        <a-button :loading="isSwitching" @click="refreshPermissions()">{{ t('刷新权限') }}</a-button>
        <button
          v-if="manualEnabled"
          type="button"
          class="console-manual"
          :title="t('ui.manualHint', '在新标签页打开用户手册')"
          @click="handleOpenManual"
        >
          {{ t('用户手册') }}
        </button>
        <button type="button" class="console-user" @click="router.push('/profile')">
          <span class="console-user__avatar">{{ avatarText }}</span>
          <span class="console-user__meta">
            <strong>{{ authStore.session?.userName }}</strong>
            <span>{{ roleLabel }}</span>
          </span>
        </button>
        <button type="button" class="console-logout" :disabled="isLoggingOut" @click="logout">{{ t('退出') }}</button>
      </div>
    </header>

    <main class="console-main">
      <div class="console-page">
        <slot />
      </div>
    </main>
  </div>
</template>
