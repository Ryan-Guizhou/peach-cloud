<script setup lang="ts">
import CrudPage from '../../../components/admin/CrudPage.vue'
import { useValueSet } from '../../../composables/useValueSet'

const { options: statuses, error: statusError } = useValueSet('AUTH_STATUS_OPTIONS')
</script>

<template>
  <CrudPage
    title="机构管理"
    description="维护机构数据，支撑多机构上下文切换。"
    row-key="orgId"
    permission-prefix="organization"
    :endpoint="{ pageList: '/auth/organization/pageList', add: '/auth/organization/add', update: '/auth/organization/update', delById: '/auth/organization/delById', idField: 'orgId' }"
    :columns="[
      { title: '机构ID', dataIndex: 'orgId', width: 180 },
      { title: '机构编码', dataIndex: 'orgCode' },
      { title: '机构名称', dataIndex: 'orgName' },
      { title: '状态', dataIndex: 'status' },
      { title: '排序', dataIndex: 'sortNum' },
    ]"
    :fields="[
      { label: '机构ID', name: 'orgId', generated: true },
      { label: '机构编码', name: 'orgCode', required: true, createOnly: true },
      { label: '机构名称', name: 'orgName', required: true },
      { label: '状态', name: 'status', type: 'select', options: statuses, optionError: statusError, aliases: { '1': 'ENABLE', '0': 'DISABLE' } },
      { label: '排序', name: 'sortNum', type: 'number' },
    ]"
  />
</template>
