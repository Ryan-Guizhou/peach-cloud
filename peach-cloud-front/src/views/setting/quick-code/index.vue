<script setup lang="ts">
import { TabPane as ATabPane, Tabs as ATabs } from 'ant-design-vue'
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import SettingCatalog from '../../../components/admin/SettingCatalog.vue'
import { t } from '../../../composables/translations'
import AdminLayout from '../../../layouts/admin/index.vue'
import { buildMenuItems, parameterTabs } from '../../../router/dynamic'
import { useAuthStore } from '../../../stores/auth'
import BrandSettings from '../brand-settings/index.vue'
import LoginSettings from '../login-settings/index.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const tabs = computed(() => parameterTabs(buildMenuItems(auth.loginInfo)))

function switchTab(path: string | number) {
  if (typeof path === 'string' && tabs.value.some(tab => tab.path === path)) void router.push(path)
}
</script>

<template>
  <AdminLayout>
    <a-tabs :active-key="route.path" @change="switchTab">
      <a-tab-pane v-for="tab in tabs" :key="tab.path" :tab="t('menu.' + tab.meta.menuCode, t(tab.meta.title))">
        <template v-if="route.path === tab.path">
          <SettingCatalog v-if="tab.path === '/quick-code'" kind="quickCode" />
          <LoginSettings v-else-if="tab.path === '/login-settings'" />
          <BrandSettings v-else-if="tab.path === '/brand-settings'" />
        </template>
      </a-tab-pane>
    </a-tabs>
  </AdminLayout>
</template>
