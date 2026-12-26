<script setup lang="ts">
import { Empty as AEmpty } from 'ant-design-vue'
import { t, tr } from '../../../composables/translations'

import { computed, ref } from 'vue'
import ActivityPanel from './ActivityPanel.vue'
import { useRouter } from 'vue-router'
import AdminLayout from '../../../layouts/admin/index.vue'
import { buildMenuGroups } from '../../../router/dynamic'
import { useAuthStore } from '../../../stores/auth'

const selected = ref('')
const router = useRouter()
const authStore = useAuthStore()
const session = computed(() => authStore.session)
const groups = computed(() => buildMenuGroups(authStore.loginInfo)
  .map(group => ({ ...group, items: group.items.filter(item => item.path !== '/workspace') }))
  .filter(group => group.items.length > 0))
const activeGroup = computed(() => groups.value.find(group => group.title === selected.value) ?? groups.value[0])
const roles = computed(() => authStore.loginInfo?.roleList ?? [])
</script>

<template>
  <AdminLayout responsive>
    <header class="welcome">
      <div>
        <h1>{{ tr('ui.workspace.hello') }}{{ session?.userName || tr('ui.workspace.welcome.back') }}</h1>
        <div class="identity">
          <span>{{ session?.orgName || tr('ui.workspace.no.organization.selected') }}</span>
          <span v-for="role in roles" :key="role.roleCode" class="role">{{ role.roleName || role.roleCode }}</span>
        </div>
      </div>
      <svg viewBox="0 0 320 110" aria-hidden="true">
        <g fill="none" stroke="var(--color-border-strong)" stroke-width="1.3">
          <path v-for="i in 9" :key="i" :transform="'translate(0 ' + (i * 5) + ')'"
            d="M0 90 Q45 0 115 47 T230 32 T344 18" :opacity="i / 14" />
        </g>
        <g fill="#fff" stroke="var(--color-accent)" stroke-width="2">
          <circle cx="115" cy="72" r="4" /><circle cx="230" cy="57" r="5" />
        </g>
      </svg>
    </header>
    <ActivityPanel />
    <section class="shortcuts" :aria-label="tr('ui.workspace.available.features')">
      <h2>{{ tr('ui.workspace.quick.access') }}</h2>
      <template v-if="activeGroup">
        <div class="categories">
          <button v-for="group in groups" :key="group.title" type="button"
            :aria-pressed="activeGroup.title === group.title" @click="selected = group.title">
            {{ t(group.title) }}
          </button>
        </div>
        <div class="links">
          <button v-for="item in activeGroup.items" :key="item.path" type="button" @click="router.push(item.path)">
            {{ t('menu.' + item.meta.menuCode, t(item.meta.title)) }}<span aria-hidden="true">↗</span>
          </button>
        </div>
      </template>
      <a-empty v-else :description="tr('ui.workspace.this.role.has.no.available.features.contact')" />
    </section>
  </AdminLayout>
</template>

<style scoped>
.welcome { position: relative; overflow: hidden; display: flex; align-items: center; padding: 22px 26px; border: 1px solid var(--color-border); border-radius: var(--card-radius); box-shadow: var(--shadow-raised); background: linear-gradient(112deg, #fff, var(--color-bg-soft)); }
.welcome > div { position: relative; z-index: 1; overflow-wrap: anywhere; }
.welcome svg { position: absolute; width: min(40%, 370px); right: 0; bottom: 0; }
h1 { margin: 0 0 10px; font-size: 23px; font-weight: 700; }
h2 { margin: 0; font-size: 16px; }
.identity, .categories { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; }
.identity { color: var(--color-text-secondary); font-size: 13px; }
.role { background: var(--color-bg-soft); padding: 2px 9px; border-radius: 5px; color: var(--color-accent); font-size: 12px; }
.shortcuts { margin-top: 20px; padding: 20px; background: #fff; border-radius: var(--card-radius); box-shadow: var(--shadow-raised); border: 1px solid var(--color-border); }
.categories { margin: 14px 0 16px; gap: 6px; }
button { color: var(--color-text-secondary); background: transparent; border: 0; border-radius: 8px; font-size: 13px; cursor: pointer; }
.categories button { padding: 7px 12px; }
.categories button[aria-pressed="true"], button:hover { color: var(--color-accent); background: var(--color-bg-soft); }
.links { display: grid; gap: 10px; grid-template-columns: repeat(auto-fill, minmax(min(100%, 170px), 1fr)); }
.links button { padding: 12px 14px; display: flex; justify-content: space-between; align-items: center; border: 1px solid var(--color-border); }
.links span { color: var(--color-accent); font-size: 16px; }
@media (max-width: 640px) { .welcome { padding: 16px; } .welcome svg { opacity: .4; } }
</style>
