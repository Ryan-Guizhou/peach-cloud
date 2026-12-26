<script setup lang="ts">
import { Alert as AAlert, Button as AButton } from 'ant-design-vue'
import { tr } from '../../../composables/translations'

import { onMounted, ref } from 'vue'
import CrudPage from '../../../components/admin/CrudPage.vue'
import { fetchFunctions } from '../../../api/function'

const functionOptions = ref<Array<{ value: string; label: string }>>([])
const functionError = ref('')
async function loadFunctions() {
  functionError.value = ''
  try {
    functionOptions.value = (await fetchFunctions()).map(row => ({ value: row.funcCode, label: `${row.funcCode} ${row.funcName}` }))
  } catch (error: unknown) {
    functionError.value = error instanceof Error ? error.message : tr('ui.system.could.not.load.features')
  }
}
onMounted(loadFunctions)
</script>

<template>
  <CrudPage
    :title="tr('ui.shell.menus')"
    :description="tr('ui.system.manage.the.menus.used.to.build.navigation')"
    row-key="menuId"
    permission-prefix="menu"
    :endpoint="{ pageList: '/auth/menu/pageList', add: '/auth/menu/add', update: '/auth/menu/update', delById: '/auth/menu/delById', idField: 'menuId' }"
    numbered
    :filters="[
      { label: tr('ui.system.menu.code'), name: 'menuCode' },
      { label: tr('ui.system.menu.name'), name: 'menuName' },
    ]"
    :columns="[
      { title: tr('ui.system.menu.code'), dataIndex: 'menuCode' },
      { title: tr('ui.system.menu.name'), dataIndex: 'menuName' },
      { title: tr('ui.system.menu.path'), dataIndex: 'menuUrl' },
      { title: tr('ui.system.feature.code'), dataIndex: 'funcCode' },
    ]"
    :fields="[
      { label: tr('ui.system.menu.code'), name: 'menuCode', maxLength: 50, generated: true },
      { label: tr('ui.system.menu.name'), name: 'menuName', maxLength: 100, required: true },
      { label: tr('ui.system.menu.path'), name: 'menuUrl', maxLength: 255, required: true },
      { label: tr('ui.system.feature'), name: 'funcCode', maxLength: 50, required: true, type: 'select', options: functionOptions },
      { label: tr('ui.system.parent.menu.id'), name: 'parentMenuId', maxLength: 50 },
      { label: tr('ui.shell.order'), name: 'sortNo', type: 'number', format: 'integer' },
    ]"
  >
    <template #editor-before><a-alert v-if="functionError" :message="functionError" type="error" show-icon><template #action><a-button @click="loadFunctions">{{ tr('ui.log.retry') }}</a-button></template></a-alert></template>
  </CrudPage>
</template>
