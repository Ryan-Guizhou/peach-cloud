<script setup lang="ts">
import { Button as AButton, Select as ASelect } from 'ant-design-vue'
import { tr } from '../../composables/translations'

import { useLocale } from '../../composables/useLocale'
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'

import { switchContext } from '../../api/admin'
import { submitLogout } from '../../api/auth'
import AppearanceMenu from '../../components/admin/AppearanceMenu.vue'
import PeachCloudLogo from '../../components/auth/PeachCloudLogo.vue'
import TopbarMenu from '../../components/admin/TopbarMenu.vue'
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
  label: `${item.orgName ?? item.orgCode ?? tr('notice.org')}`,
  value: item.orgId ?? '',
  orgId: item.orgId ?? '',
})))

const title = computed(() => String(route.meta.title ?? 'Peach Cloud'))
const activePath = computed(() => route.path)
const roleLabel = computed(() => authStore.loginInfo?.roleList?.[0]?.roleName ?? tr('ui.shell.console.user'))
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
    message.success(tr('ui.shell.organization.switched'))
    await router.replace('/workspace')
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : tr('ui.shell.could.not.switch.organizations'))
    selectedOrgKey.value = authStore.session.orgId
  } finally {
    isSwitching.value = false
  }
}

// 老会话保留了迁移前的单页菜单，进入监控时向认证服务重新获取授权目录。
onMounted(() => {
  if (route.path !== '/profile') void authStore.loadAvatar()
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
    message.success(tr('ui.shell.permissions.and.organizations.refreshed'))
    await router.replace('/workspace')
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : tr('ui.shell.could.not.refresh.permissions'))
  } finally {
    isSwitching.value = false
  }
}

async function logout() {
  if (isLoggingOut.value) return
  isLoggingOut.value = true
  const outgoing = authStore.session?.token
  try { await submitLogout() }
  catch (error: unknown) {
    message.error(error instanceof Error ? error.message : tr('ui.shell.sign.out.failed.try.again'))
    isLoggingOut.value = false
    return
  }
  if (authStore.session?.token !== outgoing) {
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
        <PeachCloudLogo />
      </div>

      <SidebarNav :groups="menuGroups" :active-path="activePath" @navigate="handleMenuClick" />

      <div class="console-sidebar__foot">
        <div class="org-switcher">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" aria-hidden="true">
            <path d="M3 21V4h11v17m0-12h7v12M1 21h22M6 8h5m-5 4h5m-5 4h5m6-3h2m-2 4h2" />
          </svg>
          <label for="context-org">{{ t('ui.shell.current.organization') }}</label>
          <a-select id="context-org" v-model:value="selectedOrgKey" :bordered="false" class="context-select"
            :loading="isSwitching" :disabled="isSwitching || userOrgOptions.length < 2"
            :options="userOrgOptions" :placeholder="t('ui.org')"
            placement="topLeft" @change="handleSwitchContext" />
        </div>
      </div>
    </aside>

    <header class="console-topbar">
      <div class="console-crumbs">
        <span>Peach Cloud</span>
        <span class="console-crumbs__sep">/</span>
        <strong>{{ t('menu.' + String(route.meta.menuCode ?? ''), t(title)) }}</strong>
      </div>
      <div class="console-topbar__actions">
        <a-button type="text" class="console-tool" :loading="isSwitching" :title="t('ui.shell.refresh.permissions')"
          :aria-label="t('ui.shell.refresh.permissions')" @click="refreshPermissions()">
          <template #icon>
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
              <path d="M20 10a8 8 0 1 0-1 6M20 4v6h-6" />
            </svg>
          </template>
          <span class="tool-label">{{ t('ui.shell.refresh.permissions') }}</span>
        </a-button>
        <button
          v-if="manualEnabled"
          type="button"
          class="console-tool"
          :aria-label="t('ui.shell.user.guide')"
          :title="t('ui.manualHint')"
          @click="handleOpenManual"
        >
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" aria-hidden="true">
            <path d="M12 6Q8 3 2 5v14q6-2 10 1 4-3 10-1V5q-6-2-10 1v14" />
          </svg>
          <span class="tool-label">{{ t('ui.shell.user.guide') }}</span>
        </button>
        <AppearanceMenu />
        <WebSocketNotifier />
        <TopbarMenu hover :label="t('ui.shell.profile')">
          <template #trigger>
            <img v-if="authStore.avatarUrl" class="console-user__avatar" :src="authStore.avatarUrl"
              alt="" referrerpolicy="no-referrer" @error="authStore.resetAvatar()" />
            <span v-else class="console-user__avatar">{{ avatarText }}</span>
          </template>
          <template #default="{ close }">
            <button type="button" class="console-menu-item" @click="close(); router.push('/profile')">
              <span class="console-user__meta">
                <strong>{{ authStore.session?.userName }}</strong>
                <span>{{ roleLabel }}</span>
              </span>
              {{ t('ui.shell.profile') }}
            </button>
            <fieldset class="console-languages">
              <legend>{{ t('ui.ui.language') }}</legend>
              <label v-for="value in languages" :key="value">
                <input type="radio" name="console-language" :value="value" :checked="value === locale" @change="setLocale(value)" />
                {{ t('language.' + value, value) }}
              </label>
            </fieldset>
            <button type="button" class="console-menu-item console-logout" :disabled="isLoggingOut" @click="logout">
              {{ t('ui.shell.sign.out') }}
            </button>
          </template>
        </TopbarMenu>
      </div>
    </header>

    <main class="console-main">
      <div class="console-page">
        <slot />
      </div>
    </main>
  </div>
</template>
