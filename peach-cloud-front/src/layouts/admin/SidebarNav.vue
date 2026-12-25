<script lang="ts">
import { reactive } from 'vue'

// Layout instances change on navigation. Only keep presentation preferences for this tab.
const expanded = reactive(new Set<string>())
</script>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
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
const icons: Record<string, string> = {
  快捷入口: 'M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z',
  系统监控: 'M3 4h18v13H3z M8 21h8 M12 17v4 M5 11h4l2-4 3 7 2-3h3',
  系统设置: 'M4 6h4m4 0h8M4 12h10m4 0h2M4 18h2m4 0h10 M12 6a2 2 0 1 1-4 0 2 2 0 1 1 4 0 M18 12a2 2 0 1 1-4 0 2 2 0 1 1 4 0 M10 18a2 2 0 1 1-4 0 2 2 0 1 1 4 0',
  日志审计: 'M5 3h10l4 4v14H5z M14 3v5h5 M9 12h6 M9 16h4',
  文件与存储: 'M3 6a2 2 0 0 1 2-2h5l2 3h7a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z M3 10h18',
  任务调度: 'M21 12a9 9 0 1 1-18 0 9 9 0 1 1 18 0 M12 7v5l4 2',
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
onMounted(() => {
  groupList.value?.querySelector('[aria-current="page"]')?.scrollIntoView({ block: 'nearest' })
})
</script>

<template>
  <nav class="navigation" :aria-label="t('主导航')">
    <button type="button" class="mobile" :aria-expanded="mobileOpen" @click="mobileOpen = !mobileOpen">
      {{ t('功能导航') }} <span>{{ mobileOpen ? t('收起') : t('展开') }}</span>
    </button>
    <div class="panel" :class="{ opened: mobileOpen }">
      <label class="search">
        <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="10" cy="10" r="7" /><path d="m15 15 6 6" /></svg>
        <input v-model="search" type="search" :placeholder="t('搜索菜单')" :aria-label="t('搜索菜单')" @keydown.esc="search = ''" />
      </label>
      <div class="toolbar">
        <span>{{ term ? t('搜索结果') : t('功能导航') }}</span>
        <button v-if="visible.length" type="button" @click="toggleAll">{{ anyOpen ? t('全部收起') : t('全部展开') }}</button>
      </div>
      <div ref="groupList" class="groups">
        <section v-for="group in visible" :key="group.title">
          <button type="button" class="heading" :class="{ current: group.title === current }"
            :aria-expanded="isOpen(group.title)" @click="toggle(group.title)">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="icons[group.title] || icons['快捷入口']" /></svg>
            <span>{{ t(group.title) }}</span>
            <small>{{ group.items.length }}</small>
            <svg class="arrow" viewBox="0 0 24 24" aria-hidden="true"><path d="m9 5 7 7-7 7" /></svg>
          </button>
          <div v-if="isOpen(group.title)" class="children">
            <button v-for="item in group.items" :key="item.path" type="button"
              :aria-current="activePath === item.path ? 'page' : undefined" @click="navigate(item.path)">
              {{ item.label }}
            </button>
          </div>
        </section>
        <p v-if="!visible.length">{{ t('没有匹配的菜单') }}</p>
      </div>
    </div>
  </nav>
</template>

<style scoped>
.navigation, .panel { display: flex; flex-direction: column; flex: 1; min-height: 0; }
.panel { padding: 16px 12px 0; }
button { border: 0; background: transparent; cursor: pointer; color: inherit; }
button:focus-visible { outline-offset: -2px; }
.mobile { display: none; }
svg { width: 18px; height: 18px; fill: none; stroke: currentColor; stroke-width: 1.75; stroke-linecap: round; stroke-linejoin: round; flex: none; }
.search { display: flex; align-items: center; gap: 8px; padding: 0 10px; min-height: 36px; background: #f5f7fb; border: 1px solid #e7ecf4; border-radius: 9px; color: #697b95; }
.search:focus-within { border-color: var(--color-accent); }
input { width: 100%; min-width: 0; border: 0; outline: 0; color: var(--color-text-primary); background: transparent; font-size: 13px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; padding: 14px 6px 8px; color: #66758c; font-size: 12px; }
.toolbar button { color: #245dc4; padding: 4px; }
.groups { overflow-y: auto; min-height: 0; padding: 0 3px 14px 0; scrollbar-width: thin; }
section + section { margin-top: 5px; }
.heading { display: flex; align-items: center; gap: 10px; width: 100%; min-height: 44px; padding: 8px 10px; font-size: 14px; font-weight: 650; color: #32445f; border-radius: 9px; text-align: left; }
.heading span { flex: 1; }
.heading small { font-size: 11px; padding: 1px 6px; color: #60728c; background: #eff3f8; border-radius: 6px; }
.heading.current { color: #1558c1; }
.heading:hover, .children button:hover { background: #f3f7fc; }
.arrow { width: 16px; transition: transform .16s; stroke-width: 2.3; }
[aria-expanded="true"] .arrow { transform: rotate(90deg); }
.children { margin: 3px 0 9px 18px; border-left: 1px solid #dfe6f0; padding-left: 10px; }
.children button { display: block; width: 100%; min-height: 36px; padding: 7px 12px; border-radius: 7px; color: #50617b; font-size: 13px; text-align: left; }
.children [aria-current="page"] { position: relative; background: #eaf2ff; color: #165bc7; font-weight: 650; }
.children [aria-current="page"]::before { content: ''; position: absolute; left: -12px; top: 8px; bottom: 8px; width: 3px; border-radius: 3px; background: var(--color-accent); }
p { padding: 16px 0; color: #66758c; text-align: center; }
@media (max-width: 640px) {
  .mobile { display: flex; justify-content: space-between; padding: 12px 16px; font-weight: 600; }
  .panel { display: none; padding-top: 0; }
  .panel.opened { display: flex; flex: auto; max-height: 50vh; }
}
</style>
