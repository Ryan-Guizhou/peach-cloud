<script setup lang="ts">
import { tr } from '../../../composables/translations'

import CrudPage from '../../../components/admin/CrudPage.vue'
import { useValueSet } from '../../../composables/useValueSet'
import { useAuthStore } from '../../../stores/auth'

const auth = useAuthStore()
function organizationName(id: unknown) {
  if (!id) return tr('ui.system.unset')
  const name = auth.loginInfo?.userOrgList?.find(org => org.orgId === id)?.orgName
  return name || (id === auth.session?.orgId && auth.session?.orgName) || tr('ui.system.hidden.or.disabled')
}
const { options: statuses, error: statusError } = useValueSet('AUTH_STATUS_OPTIONS')
</script>

<template>
  <CrudPage
    :title="tr('ui.shell.users')"
    :description="tr('ui.system.manage.users.in.this.organization.assign.roles')"
    row-key="userId"
    permission-prefix="user"
    :endpoint="{ pageList: '/auth/user/pageList', selectById: '/auth/user/selectById', add: '/auth/user/add', update: '/auth/user/update', delById: '/auth/user/delById', idField: 'userId' }"
    numbered
    :filters="[
      { label: tr('ui.shell.account'), name: 'userCode' },
      { label: tr('ui.system.user.name'), name: 'username' },
    ]"
    :columns="[
      { title: tr('ui.shell.account'), dataIndex: 'userCode' },
      { title: tr('ui.system.user.name'), dataIndex: 'userName' },
      { title: tr('ui.system.phone'), dataIndex: 'mobilePhone' },
      { title: tr('ui.system.email'), dataIndex: 'email' },
      { title: tr('ui.shell.status'), dataIndex: 'status' },
      { title: tr('ui.system.default.organization'), dataIndex: 'defaultOrgId', format: organizationName },
    ]"
    :fields="[
      { label: tr('ui.log.user.id'), name: 'userId', generated: true },
      { label: tr('ui.system.sign.in.account'), name: 'userCode', minLength: 4, maxLength: 32, required: true, createOnly: true },
      { label: tr('ui.system.initial.password'), name: 'password', minLength: 6, maxLength: 64, type: 'password', required: true, createOnly: true },
      { label: tr('ui.system.user.name'), name: 'userName', minLength: 1, maxLength: 50, required: true },
      { label: tr('ui.system.phone'), name: 'mobilePhone', maxLength: 20 },
      { label: tr('ui.system.email'), name: 'email', format: 'email', maxLength: 100 },
      { label: tr('ui.shell.status'), name: 'status', maxLength: 20, type: 'select', options: statuses, optionError: statusError, aliases: { '1': 'ENABLE', '0': 'DISABLE' } },
    ]"
  />
</template>
