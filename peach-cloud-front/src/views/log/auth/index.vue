<script setup lang="ts">
import { tr } from '../../../composables/translations'

import CrudPage from '../../../components/admin/CrudPage.vue'
</script>

<template>
  <CrudPage
    :title="tr('ui.shell.authorization.logs')"
    :description="tr('ui.log.review.changes.to.role.features.resources.and')"
    row-key="logId"
    permission-prefix="authLog"
    :endpoint="{ pageList: '/auth/authLog/pageList' }"
    numbered
    :filters="[
      { label: tr('ui.log.operator.account'), name: 'operatorCode' },
      { label: tr('ui.log.target.code'), name: 'userCode' },
    ]"
    :columns="[
      { title: tr('ui.log.time'), dataIndex: 'operatTime', width: 170 },
      { title: tr('ui.log.operator.account'), dataIndex: 'operatorCode', width: 140 },
      { title: tr('ui.log.operator.name'), dataIndex: 'operatorName', width: 140 },
      { title: tr('ui.log.grantee'), dataIndex: 'userCode', width: 140 },
      { title: tr('ui.log.target.name'), dataIndex: 'userName', width: 140 },
      { title: tr('ui.log.grant.details'), dataIndex: 'authDescribe', ellipsis: true },
    ]"
    :fields="[]"
  />
</template>
