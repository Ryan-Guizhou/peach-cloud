<script setup lang="ts">
import { computed } from 'vue'
import { tr } from '../../../composables/translations'

import CrudPage from '../../../components/admin/CrudPage.vue'

const resourceTypes = computed(() => ([{ value: 'BUTTON', label: tr('ui.system.button') }, { value: 'API', label: tr('ui.system.api.endpoint') }]))
</script>

<template>
  <CrudPage
    :title="tr('ui.shell.resources')"
    :description="tr('ui.system.manage.buttons.and.apis.for.roles.frontend')"
    row-key="resourceId"
    permission-prefix="resource"
    :endpoint="{ pageList: '/auth/resource/pageList', add: '/auth/resource/add', update: '/auth/resource/update', delById: '/auth/resource/delById', idField: 'resourceId' }"
    numbered
    :filters="[
      { label: tr('ui.system.code.or.name'), name: 'keyword' },
      { label: tr('ui.system.feature.code'), name: 'funcCode' },
      { label: tr('ui.system.resource.type'), name: 'resourceType', type: 'select', options: resourceTypes },
    ]"
    :columns="[
      { title: tr('ui.system.feature.code'), dataIndex: 'funcCode' },
      { title: tr('ui.system.resource.type'), dataIndex: 'resourceType' },
      { title: tr('ui.system.resource.code'), dataIndex: 'resourceCode' },
      { title: tr('ui.system.resource.name'), dataIndex: 'resourceName' },
    ]"
    :fields="[
      { label: tr('ui.system.resource.id'), name: 'resourceId', maxLength: 32, generated: true },
      { label: tr('ui.system.feature.code'), name: 'funcCode', maxLength: 50, required: true },
      { label: tr('ui.system.resource.type'), name: 'resourceType', maxLength: 20, type: 'select', options: resourceTypes, required: true },
      { label: tr('ui.system.resource.code'), name: 'resourceCode', maxLength: 64, required: true },
      { label: tr('ui.system.resource.name'), name: 'resourceName', maxLength: 32, required: true },
    ]"
  />
</template>
