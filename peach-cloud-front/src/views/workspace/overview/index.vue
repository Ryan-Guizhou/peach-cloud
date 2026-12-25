<script setup lang="ts">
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
        <h1>你好，{{ session?.userName || '欢迎回来' }}</h1>
        <div class="identity">
          <span>{{ session?.orgName || '未选择机构' }}</span>
          <span v-for="role in roles" :key="role.roleCode" class="role">{{ role.roleName || role.roleCode }}</span>
        </div>
      </div>
      <svg viewBox="0 0 320 110" aria-hidden="true">
        <g fill="none" stroke="#699cf0" stroke-width="1.3">
          <path v-for="i in 9" :key="i" :transform="'translate(0 ' + (i * 5) + ')'"
            d="M0 90 Q45 0 115 47 T230 32 T344 18" :opacity="i / 14" />
        </g>
        <g fill="#fff" stroke="#568de5" stroke-width="2">
          <circle cx="115" cy="72" r="4" /><circle cx="230" cy="57" r="5" />
        </g>
      </svg>
    </header>
    <ActivityPanel />
    <section class="shortcuts" aria-label="可用功能">
      <h2>快捷访问</h2>
      <template v-if="activeGroup">
        <div class="categories">
          <button v-for="group in groups" :key="group.title" type="button"
            :aria-pressed="activeGroup.title === group.title" @click="selected = group.title">
            {{ group.title }}
          </button>
        </div>
        <div class="links">
          <button v-for="item in activeGroup.items" :key="item.path" type="button" @click="router.push(item.path)">
            {{ item.meta.title }}<span aria-hidden="true">↗</span>
          </button>
        </div>
      </template>
      <a-empty v-else description="当前角色暂无可用功能，请联系管理员授权。" />
    </section>
  </AdminLayout>
</template>

<style scoped>
.welcome { position: relative; overflow: hidden; display: flex; align-items: center; padding: 22px 26px; border: 1px solid #d7e5fd; border-radius: 16px; background: linear-gradient(112deg, #fff, #eaf3ff 70%, #dcecff); }
.welcome > div { position: relative; z-index: 1; overflow-wrap: anywhere; }
.welcome svg { position: absolute; width: min(40%, 370px); right: 0; bottom: 0; }
h1 { margin: 0 0 10px; font-size: 23px; font-weight: 700; }
h2 { margin: 0; font-size: 16px; }
.identity, .categories { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; }
.identity { color: #526783; font-size: 13px; }
.role { background: #e3efff; padding: 2px 9px; border-radius: 5px; color: #1854ad; font-size: 12px; }
.shortcuts { margin-top: 20px; padding: 20px; background: #fff; border-radius: 16px; border: 1px solid var(--color-border); }
.categories { margin: 14px 0 16px; gap: 6px; }
button { color: #465976; background: transparent; border: 0; border-radius: 8px; font-size: 13px; cursor: pointer; }
.categories button { padding: 7px 12px; }
.categories button[aria-pressed="true"], button:hover { color: #1558c1; background: #ebf3ff; }
.links { display: grid; gap: 10px; grid-template-columns: repeat(auto-fill, minmax(min(100%, 170px), 1fr)); }
.links button { padding: 12px 14px; display: flex; justify-content: space-between; align-items: center; border: 1px solid var(--color-border); }
.links span { color: #5780c3; font-size: 16px; }
@media (max-width: 640px) { .welcome { padding: 16px; } .welcome svg { opacity: .4; } }
</style>
