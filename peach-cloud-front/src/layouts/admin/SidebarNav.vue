<script lang="ts">
import { reactive } from 'vue'

// Layout instances change on navigation. Only keep presentation preferences for this tab.
const expanded = reactive(new Set<string>())
let savedScroll = 0
</script>

<script setup lang="ts">

import {
  ApartmentOutlined, AppstoreOutlined, AuditOutlined, BellOutlined, BookOutlined, BranchesOutlined,
  ClockCircleOutlined, CloudServerOutlined, CodeOutlined, ControlOutlined, DashboardOutlined,
  DatabaseOutlined, DeploymentUnitOutlined, FileSearchOutlined, FileTextOutlined, FolderOpenOutlined,
  GlobalOutlined, HistoryOutlined, HddOutlined, InboxOutlined, KeyOutlined, LockOutlined, MenuOutlined,
  NotificationOutlined, OrderedListOutlined, PartitionOutlined, ProfileOutlined, ReadOutlined,
  SafetyCertificateOutlined, ScheduleOutlined, SettingOutlined, SolutionOutlined, TeamOutlined,
  ThunderboltOutlined, UserOutlined, UserSwitchOutlined, WifiOutlined,
} from '@ant-design/icons-vue'
import type { Component } from 'vue'
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useLocale } from '../../composables/useLocale'
import type { AdminMenuGroup } from '../../router/dynamic'

const props = defineProps<{ groups: AdminMenuGroup[]; activePath: string }>()
const emit = defineEmits<{ navigate: [path: string] }>()
const { t } = useLocale()
const search = ref('')
const groupList = ref<HTMLElement | null>(null)
const mobileOpen = ref(false)
const term = computed(() => search.value.trim().toLocaleLowerCase())
const current = computed(() => props.groups.find(group => group.items.some(item => item.path === props.activePath))?.title)
const visible = computed(() => props.groups.map(group => {
  const matchGroup = t(group.title).toLocaleLowerCase().includes(term.value)
  const items = group.items.map(item => ({
    path: item.path, label: t('menu.' + item.meta.menuCode, t(item.meta.title)),
  })).filter(item => matchGroup || item.label.toLocaleLowerCase().includes(term.value))
  return { title: group.title, items }
}).filter(group => group.items.length))
const filteredClosed = reactive(new Set<string>())
const groupIcons: Record<string, Component> = {
  快捷入口: AppstoreOutlined, 系统监控: DashboardOutlined, 系统设置: SettingOutlined,
  日志审计: AuditOutlined, 文件与存储: FolderOpenOutlined, 任务调度: ScheduleOutlined,
}
const pageIcons: Record<string, Component> = {
  '/workspace': DashboardOutlined, '/profile': UserOutlined, '/message-center': BellOutlined,
  '/notice': NotificationOutlined, '/dict': BookOutlined, '/value-set': OrderedListOutlined,
  '/multi-message': GlobalOutlined, '/ip-whitelist': SafetyCertificateOutlined, '/quick-code': ControlOutlined,
  '/brand-settings': ControlOutlined, '/login-settings': LockOutlined, '/user': UserOutlined,
  '/role': TeamOutlined, '/menu': MenuOutlined, '/function': PartitionOutlined, '/router': BranchesOutlined,
  '/organization': ApartmentOutlined, '/resource': ProfileOutlined, '/authorization': KeyOutlined,
  '/runtime-monitor': CloudServerOutlined, '/runtime-monitor/redis': ThunderboltOutlined,
  '/runtime-monitor/database': DatabaseOutlined, '/runtime-monitor/rocketmq': InboxOutlined,
  '/runtime-monitor/jvm': CodeOutlined, '/runtime-monitor/nacos': DeploymentUnitOutlined,
  '/login-log': UserSwitchOutlined, '/auth-log': SolutionOutlined, '/operation-log': FileSearchOutlined,
  '/file-record': FileTextOutlined, '/storage-instance': HddOutlined, '/object-browser': FolderOpenOutlined,
  '/scheduler/jobs': ClockCircleOutlined, '/scheduler/executions': HistoryOutlined, '/scheduler/handlers': WifiOutlined,
}
function isOpen(title: string) {
  return term.value ? !filteredClosed.has(title) : expanded.has(title)
}
const anyOpen = computed(() => visible.value.some(group => isOpen(group.title)))
function toggle(title: string) {
  const target = term.value ? filteredClosed : expanded
  if (!target.delete(title)) target.add(title)
}
function toggleAll() {
  const close = anyOpen.value
  for (const group of visible.value) {
    if (isOpen(group.title) === close) toggle(group.title)
  }
}
function navigate(path: string) {
  savedScroll = term.value ? 0 : groupList.value?.scrollTop ?? 0
  search.value = ''
  mobileOpen.value = false
  emit('navigate', path)
}
watch(term, () => {
  filteredClosed.clear()
  if (groupList.value) groupList.value.scrollTop = 0
})
watch([current, () => props.activePath], ([title]) => {
  if (title) expanded.add(title)
}, { immediate: true })
function restorePosition() {
  const list = groupList.value
  if (!list || !list.clientHeight || term.value) return
  list.scrollTop = savedScroll
  const active = list.querySelector<HTMLElement>('[aria-current="page"]')
  if (!active) return
  const bounds = list.getBoundingClientRect()
  const item = active.getBoundingClientRect()
  if (item.bottom > bounds.bottom) list.scrollTop += item.bottom - bounds.bottom
  else if (item.top < bounds.top) list.scrollTop -= bounds.top - item.top
}
onBeforeUnmount(() => {
  if (groupList.value?.clientHeight && !term.value) savedScroll = groupList.value.scrollTop
})
onMounted(restorePosition)
watch([current, mobileOpen], () => nextTick(restorePosition))
</script>

<template>
  <nav class="navigation" :aria-label="t('ui.shell.main.navigation')">
    <button type="button" class="mobile" :aria-label="t('ui.shell.navigation')" :aria-expanded="mobileOpen" @click="mobileOpen = !mobileOpen">
      <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 6h16M4 12h16M4 18h16" /></svg>
      <span>{{ mobileOpen ? t('ui.shell.collapse') : t('ui.shell.expand') }}</span>
    </button>
    <div class="panel" :class="{ opened: mobileOpen }">
      <label class="search">
        <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="10" cy="10" r="7" /><path d="m15 15 6 6" /></svg>
        <input v-model="search" type="search" :placeholder="t('ui.shell.search.menus')" :aria-label="t('ui.shell.search.menus')" @keydown.esc="search = ''" />
      </label>
      <div class="toolbar">
        <span>{{ term ? t('ui.shell.search.results') : t('ui.shell.navigation') }}</span>
        <button v-if="visible.length" type="button" @click="toggleAll">{{ anyOpen ? t('ui.shell.collapse.all') : t('ui.shell.expand.all') }}</button>
      </div>
      <div ref="groupList" class="groups">
        <section v-for="group in visible" :key="group.title">
          <button type="button" class="heading" :class="{ current: group.title === current }"
            :aria-expanded="isOpen(group.title)" @click="toggle(group.title)">
            <component :is="groupIcons[group.title] ?? AppstoreOutlined" class="group-icon" aria-hidden="true" />
            <span>{{ t(group.title) }}</span>
            <svg class="arrow" viewBox="0 0 24 24" aria-hidden="true"><path d="m9 5 7 7-7 7" /></svg>
          </button>
          <div v-if="isOpen(group.title)" class="children">
            <button v-for="item in group.items" :key="item.path" type="button"
              :aria-current="activePath === item.path ? 'page' : undefined" @click="navigate(item.path)">
              <component :is="pageIcons[item.path] ?? ReadOutlined" class="page-icon" aria-hidden="true" />
              <span>{{ item.label }}</span>
            </button>
          </div>
        </section>
        <p v-if="!visible.length">{{ t('ui.shell.no.matching.menus') }}</p>
      </div>
    </div>
  </nav>
</template>

<style scoped>
.navigation, .panel { display: flex; flex-direction: column; flex: 1; min-height: 0; }
.panel { padding: 16px 12px 0; }
button { border: 0; background: transparent; cursor: pointer; color: inherit; }
button:focus-visible { outline: 2px solid var(--rail-active); outline-offset: -2px; }
input::placeholder { color: var(--rail-muted); }
button { transition: background-color .16s, color .16s; overflow-wrap: anywhere; }
.mobile { display: none; }
svg { width: 18px; height: 18px; fill: none; stroke: currentColor; stroke-width: 1.75; stroke-linecap: round; stroke-linejoin: round; flex: none; }
.search { display: flex; align-items: center; gap: 8px; padding: 0 10px; min-height: 38px; background: var(--rail-hover); border: 1px solid var(--rail-line); border-radius: var(--control-radius); color: var(--rail-muted); }
.search:focus-within { border-color: var(--rail-active); }
input { width: 100%; min-width: 0; border: 0; outline: 0; color: var(--rail-ink); background: transparent; font-size: 13px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; padding: 14px 6px 8px; color: var(--rail-muted); font-size: 12px; }
.toolbar button { color: var(--rail-active); padding: 4px; }
.groups { overflow-anchor: none; overscroll-behavior: contain; overflow-y: auto; min-height: 0; padding: 0 3px 14px 0; scrollbar-width: thin; }
section + section { margin-top: 5px; }
.heading { display: flex; align-items: center; gap: 10px; width: 100%; min-height: 44px; padding: 8px 10px; font-size: 14px; font-weight: 650; color: var(--rail-ink); border-radius: var(--control-radius); text-align: left; }
.heading > span:not(.group-icon) { flex: 1; }
.group-icon, .page-icon { flex: none; }
.group-icon { font-size: 18px; color: var(--rail-active); }
.page-icon { font-size: 16px; }
.heading:focus-visible, .children button:focus-visible { background: var(--rail-selected); }
.heading.current { color: var(--rail-active); }
.heading:hover, .children button:hover { background: var(--rail-hover); }
.arrow { width: 16px; transition: transform .16s; stroke-width: 2.3; }
[aria-expanded="true"] .arrow { transform: rotate(90deg); }
.children { display: grid; gap: 2px; margin: 2px 0 8px; }
.children button { display: flex; align-items: center; gap: 11px; width: 100%; min-height: 38px; padding: 8px 10px 8px 28px; border-radius: var(--control-radius); color: var(--rail-muted); font-size: 14px; text-align: left; }
.children [aria-current="page"] { position: relative; background: var(--rail-selected); color: var(--rail-active); font-weight: 650; }
.children [aria-current="page"]::before { content: ''; position: absolute; left: 0; top: 9px; bottom: 9px; width: 3px; border-radius: 0 3px 3px 0; background: var(--rail-active); }
p { padding: 16px 0; color: var(--rail-muted); text-align: center; }
@media (max-width: 640px) {
  .mobile { position: absolute; top: 10px; right: 12px; display: flex; align-items: center; gap: 6px; padding: 0 10px; min-height: 44px; border-radius: var(--control-radius); background: var(--rail-hover); color: var(--rail-active); font-size: 13px; font-weight: 600; }
  .mobile span { max-width: 76px; overflow-wrap: anywhere; }
  .panel { display: none; padding-top: 10px; }
  .panel.opened { display: flex; flex: auto; max-height: 50vh; }
}
</style>
