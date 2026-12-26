<script setup lang="ts">
import { tr } from '../../../composables/translations'

import CrudPage from '../../../components/admin/CrudPage.vue'
import { useValueSet } from '../../../composables/useValueSet'

const { options: statuses, error: statusError } = useValueSet('AUTH_STATUS_OPTIONS')
</script>

<template>
  <CrudPage
    :title="tr('ui.shell.organizations')"
    :description="tr('ui.system.manage.organizations.available.for.switching')"
    row-key="orgId"
    permission-prefix="organization"
    :endpoint="{ pageList: '/auth/organization/pageList', add: '/auth/organization/add', update: '/auth/organization/update', delById: '/auth/organization/delById', idField: 'orgId' }"
    numbered
    :filters="[
      { label: tr('ui.system.organization.code'), name: 'orgCode' },
      { label: tr('ui.system.organization.name'), name: 'orgName' },
      { label: tr('ui.shell.status'), name: 'status', type: 'select', options: statuses },
    ]"
    :columns="[
      { title: tr('ui.system.organization.code'), dataIndex: 'orgCode' },
      { title: tr('ui.system.organization.name'), dataIndex: 'orgName' },
      { title: tr('ui.shell.status'), dataIndex: 'status' },
      { title: tr('ui.shell.order'), dataIndex: 'sortNum' },
    ]"
    :fields="[
      { label: tr('ui.log.organization.id'), name: 'orgId', generated: true },
      { label: tr('ui.system.organization.code'), name: 'orgCode', maxLength: 64, required: true, createOnly: true },
      { label: tr('ui.system.organization.name'), name: 'orgName', maxLength: 128, required: true },
      { label: tr('ui.shell.status'), name: 'status', maxLength: 16, type: 'select', options: statuses, optionError: statusError, aliases: { '1': 'ENABLE', '0': 'DISABLE' } },
      { label: tr('ui.shell.order'), name: 'sortNum', type: 'number', format: 'integer' },
    ]"
  />
</template>
